#!/usr/bin/env python3
"""C2C 生产环境统一部署脚本（backend / frontend / admin / sql / verify）。

安全约束：
  - 服务器密码只从环境变量 C2C_SSH_PASSWORD 读取，本文件及仓库内不得出现明文密码。
  - 仅允许用于本项目已授权的生产服务器（默认 81.71.118.128:22）。
  - 详细说明与回滚步骤见同目录 README.md。

依赖：Python 3.9+、paramiko。
运行示例：uv run --with paramiko python deploy-tools/deploy.py verify
"""

from __future__ import annotations

import argparse
import hashlib
import os
import re
import stat
import sys
import time
from datetime import datetime
from pathlib import Path, PurePosixPath

import paramiko

# Windows 控制台默认可能是 GBK，统一按 UTF-8 输出避免中文日志乱码
if hasattr(sys.stdout, "reconfigure"):
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")
if hasattr(sys.stderr, "reconfigure"):
    sys.stderr.reconfigure(encoding="utf-8", errors="replace")

# ---------------------------------------------------------------------------
# 环境常量（服务器地址/端口/用户可通过环境变量覆盖，密码禁止写入代码）
# ---------------------------------------------------------------------------
DEFAULT_HOST = "81.71.118.128"
DEFAULT_PORT = 22
DEFAULT_USER = "root"

REMOTE_BASE = "/softservice/c2c"
REMOTE_JAR = f"{REMOTE_BASE}/c2c.jar"
REMOTE_JAR_NEW = f"{REMOTE_BASE}/c2c.jar.new"
REMOTE_FRONTEND = f"{REMOTE_BASE}/frontend"
REMOTE_ADMIN = f"{REMOTE_BASE}/admin-frontend"
REMOTE_ADMIN_NEW = f"{REMOTE_BASE}/admin-frontend.new"
REMOTE_APP_CONFIG = f"{REMOTE_BASE}/config/application-pro.yml"
SERVICE_NAME = "c2c"
HEALTH_URL = "http://127.0.0.1:8080/api/v1/actuator/health"
OWNER = "www:www"

REPO_ROOT = Path(__file__).resolve().parent.parent
LOCAL_JAR = REPO_ROOT / "target" / "c2c-monolith.jar"
LOCAL_FRONTEND_DIST = REPO_ROOT / "frontend" / "dist"
LOCAL_ADMIN_DIST = REPO_ROOT / "admin-frontend" / "dist"

TS = datetime.now().strftime("%Y%m%d-%H%M%S")


class DeployError(RuntimeError):
    pass


def log(msg: str) -> None:
    print(f"[deploy] {msg}", flush=True)


def die(msg: str) -> "None":
    print(f"[deploy][ERROR] {msg}", file=sys.stderr, flush=True)
    raise SystemExit(1)


# ---------------------------------------------------------------------------
# SSH / SFTP 基础工具
# ---------------------------------------------------------------------------
def connect() -> paramiko.SSHClient:
    host = os.environ.get("C2C_SSH_HOST", DEFAULT_HOST)
    port = int(os.environ.get("C2C_SSH_PORT", str(DEFAULT_PORT)))
    user = os.environ.get("C2C_SSH_USER", DEFAULT_USER)
    password = os.environ.get("C2C_SSH_PASSWORD")
    if not password:
        die(
            "缺少环境变量 C2C_SSH_PASSWORD。请先在当前会话中设置服务器 SSH 密码"
            "（不要写入文件或提交到 Git），例如 PowerShell："
            '$env:C2C_SSH_PASSWORD = Read-Host "服务器 root 密码"'
        )
    client = paramiko.SSHClient()
    client.load_system_host_keys()
    # 首次连接自动记录主机密钥；生产环境建议后续固定 known_hosts / 改用密钥登录
    client.set_missing_host_key_policy(paramiko.AutoAddPolicy())
    try:
        client.connect(
            host,
            port=port,
            username=user,
            password=password,
            timeout=20,
            banner_timeout=20,
            auth_timeout=20,
        )
    except Exception as exc:  # noqa: BLE001 - 统一转为可读错误
        die(f"SSH 连接失败（{host}:{port}，用户 {user}）：{exc}")
    log(f"已连接 {user}@{host}:{port}")
    return client


def run(
    client: paramiko.SSHClient,
    cmd: str,
    *,
    check: bool = True,
    quiet: bool = False,
    timeout: int = 120,
) -> tuple[int, str, str]:
    stdin, stdout, stderr = client.exec_command(cmd, timeout=timeout)
    stdin.close()
    out = stdout.read().decode("utf-8", "replace")
    err = stderr.read().decode("utf-8", "replace")
    rc = stdout.channel.recv_exit_status()
    if not quiet:
        if out.strip():
            print(out.rstrip())
        if err.strip():
            print(err.rstrip(), file=sys.stderr)
    if check and rc != 0:
        raise DeployError(f"远程命令失败（exit={rc}）：{cmd}")
    return rc, out, err


def sftp_mkdir_p(sftp: paramiko.SFTPClient, remote_dir: str) -> None:
    parts = PurePosixPath(remote_dir).parts
    cur = ""
    for part in parts:
        if part == "/":
            cur = "/"
            continue
        cur = f"{cur.rstrip('/')}/{part}"
        try:
            sftp.stat(cur)
        except FileNotFoundError:
            sftp.mkdir(cur)


def upload_dir(sftp: paramiko.SFTPClient, local_dir: Path, remote_dir: str) -> int:
    """递归上传目录内所有文件（保留子目录结构），返回上传文件数。"""
    count = 0
    sftp_mkdir_p(sftp, remote_dir)
    for path in sorted(local_dir.rglob("*")):
        rel = path.relative_to(local_dir).as_posix()
        target = f"{remote_dir}/{rel}"
        if path.is_dir():
            sftp_mkdir_p(sftp, target)
        elif path.is_file():
            sftp_mkdir_p(sftp, str(PurePosixPath(target).parent))
            sftp.put(str(path), target)
            count += 1
    return count


def sha256_local(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as fh:
        for chunk in iter(lambda: fh.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


# ---------------------------------------------------------------------------
# backend
# ---------------------------------------------------------------------------
def find_stray_port_owners(client: paramiko.SSHClient, main_pid: str) -> list[int]:
    """返回占用 8080 且不是 systemd 主进程的 PID 列表。"""
    _, out, _ = run(client, "ss -ltnp 2>/dev/null | grep ':8080 ' || true", quiet=True)
    pids = {int(m) for m in re.findall(r"pid=(\d+)", out)}
    stale: list[int] = []
    for pid in sorted(pids):
        if main_pid and str(pid) == main_pid:
            continue
        _, cmdline, _ = run(client, f"tr '\\0' ' ' < /proc/{pid}/cmdline 2>/dev/null || true", quiet=True)
        if REMOTE_JAR in cmdline:
            stale.append(pid)
        else:
            raise DeployError(
                f"端口 8080 被非 c2c 进程占用（PID {pid}：{cmdline.strip() or '未知'}），请人工确认后再发布"
            )
    return stale


def get_main_pid(client: paramiko.SSHClient) -> str:
    _, out, _ = run(client, f"systemctl show -p MainPID --value {SERVICE_NAME}", quiet=True, check=False)
    return out.strip()


def backend(client: paramiko.SSHClient, jar: Path) -> None:
    if not jar.is_file():
        die(f"未找到后端构建产物：{jar}，请先在项目根目录用 JDK 17 执行 mvn package")
    log(f"后端发布：{jar} -> {REMOTE_JAR}")

    # 1) 清理历史遗留的游离 c2c.jar 进程（曾出现旧手动启动进程占住 8080，导致新进程反复启动失败）
    main_pid = get_main_pid(client)
    stale = find_stray_port_owners(client, main_pid)
    for pid in stale:
        log(f"发现游离的旧 c2c 进程 PID {pid} 占用 8080，先停止它")
        run(client, f"kill {pid} 2>/dev/null || true", quiet=True, check=False)
        for _ in range(10):
            time.sleep(1)
            _, out, _ = run(client, f"kill -0 {pid} 2>/dev/null && echo alive || true", quiet=True)
            if "alive" not in out:
                break
        else:
            log(f"PID {pid} 未响应 SIGTERM，执行 kill -9")
            run(client, f"kill -9 {pid} 2>/dev/null || true", quiet=True, check=False)

    # 2) 备份旧 jar
    backup = f"{REMOTE_JAR}.bak.{TS}"
    run(client, f"cp -a {REMOTE_JAR} {backup} && ls -l {backup}")

    # 3) 上传到临时文件并校验 SHA-256，避免半截包替换线上
    expected = sha256_local(jar)
    sftp = client.open_sftp()
    try:
        sftp.put(str(jar), REMOTE_JAR_NEW)
        sftp.chmod(REMOTE_JAR_NEW, 0o644)
    finally:
        sftp.close()
    _, remote_hash, _ = run(client, f"sha256sum {REMOTE_JAR_NEW}", quiet=True)
    if expected not in remote_hash:
        run(client, f"rm -f {REMOTE_JAR_NEW}", quiet=True, check=False)
        raise DeployError("上传后的 jar SHA-256 与本地不一致，已中止发布")
    log("jar 上传校验通过（SHA-256 一致）")

    # 4) 替换并重启
    run(client, f"mv {REMOTE_JAR_NEW} {REMOTE_JAR}")
    run(client, f"systemctl restart {SERVICE_NAME}")
    log("已重启 systemd 服务，等待健康检查与端口归属确认（最多 90 秒）…")

    healthy = False
    for i in range(30):
        time.sleep(3)
        rc_h, code, _ = run(client, f"curl -s -o /dev/null -w '%{{http_code}}' {HEALTH_URL}", quiet=True, check=False)
        main_pid = get_main_pid(client)
        _, listeners, _ = run(client, "ss -ltnp 2>/dev/null | grep ':8080 ' || true", quiet=True)
        rc_a, active, _ = run(client, f"systemctl is-active {SERVICE_NAME}", quiet=True, check=False)
        port_ok = bool(main_pid) and f"pid={main_pid}" in listeners
        if rc_h == 0 and code.strip() == "200" and active.strip() == "active" and port_ok:
            healthy = True
            log(f"健康检查通过：HTTP 200，PID {main_pid} 持有 8080（约 {(i + 1) * 3}s）")
            break

    if not healthy:
        print("----- journalctl -u c2c（最后 40 行）-----", file=sys.stderr)
        run(client, f"journalctl -u {SERVICE_NAME} -n 40 --no-pager", quiet=True, check=False)
        print("----- /softservice/c2c/logs/app.log（最后 40 行）-----", file=sys.stderr)
        run(client, f"tail -n 40 {REMOTE_BASE}/logs/app.log", quiet=True, check=False)
        raise DeployError(
            f"后端启动/健康检查失败。回滚命令：cp -a {backup} {REMOTE_JAR} && systemctl restart {SERVICE_NAME}"
        )
    log(f"后端发布完成，备份：{backup}")


# ---------------------------------------------------------------------------
# frontend（用户端静态文件，Nginx 直读，无需重启）
# ---------------------------------------------------------------------------
def check_dist(dist: Path) -> None:
    if not dist.is_dir() or not (dist / "index.html").is_file():
        die(f"未找到前端构建产物：{dist}，请先执行 npm run build")


def frontend(client: paramiko.SSHClient, dist: Path) -> None:
    check_dist(dist)
    log(f"用户端发布：{dist} -> {REMOTE_FRONTEND}")

    backup = f"{REMOTE_BASE}/frontend-backup-{TS}"
    run(client, f"cp -a {REMOTE_FRONTEND} {backup} && du -sh {backup}")

    sftp = client.open_sftp()
    try:
        count = upload_dir(sftp, dist, REMOTE_FRONTEND)
    finally:
        sftp.close()
    log(f"已上传 {count} 个文件")

    # 目录内含宝塔 .user.ini，chown 可能对其报 Operation not permitted，属正常现象
    rc, _, _ = run(client, f"chown -R {OWNER} {REMOTE_FRONTEND}", quiet=True, check=False)
    if rc != 0:
        log("chown 部分文件失败（通常是 .user.ini 只读保护），已忽略；如页面 403 请人工检查权限")

    for url in ("https://icatfish.site/", "https://icatfish.site/product"):
        rc_c, code, _ = run(client, f"curl -s -o /dev/null -w '%{{http_code}}' {url}", quiet=True, check=False)
        if rc_c != 0 or code.strip() != "200":
            raise DeployError(f"用户端可访问性检查失败：{url} -> {code.strip() or '无响应'}")
        log(f"{url} -> {code.strip()}")
    log(f"用户端发布完成，备份：{backup}")


# ---------------------------------------------------------------------------
# admin（管理后台静态文件，先传临时目录再切换）
# ---------------------------------------------------------------------------
def admin(client: paramiko.SSHClient, dist: Path) -> None:
    check_dist(dist)
    log(f"管理端发布：{dist} -> {REMOTE_ADMIN}")

    run(client, f"rm -rf {REMOTE_ADMIN_NEW}")
    sftp = client.open_sftp()
    try:
        count = upload_dir(sftp, dist, REMOTE_ADMIN_NEW)
    finally:
        sftp.close()
    log(f"已上传 {count} 个文件到临时目录")
    run(client, f"chown -R {OWNER} {REMOTE_ADMIN_NEW}")

    backup = f"{REMOTE_BASE}/admin-frontend-backup-{TS}"
    swap_cmd = (
        f"set -e; "
        f"if [ -d {REMOTE_ADMIN} ]; then mv {REMOTE_ADMIN} {backup}; fi; "
        f"mv {REMOTE_ADMIN_NEW} {REMOTE_ADMIN}"
    )
    rc, _, _ = run(client, swap_cmd, check=False)
    if rc != 0:
        # 切换失败时尽量恢复旧目录
        run(
            client,
            f"if [ ! -d {REMOTE_ADMIN} ] && [ -d {backup} ]; then mv {backup} {REMOTE_ADMIN}; fi",
            quiet=True,
            check=False,
        )
        run(client, f"rm -rf {REMOTE_ADMIN_NEW}", quiet=True, check=False)
        raise DeployError("管理端目录切换失败，已尝试恢复旧版本")

    for url in ("http://81.71.118.128/admin/", "https://icatfish.site/admin/"):
        rc_c, code, _ = run(client, f"curl -s -o /dev/null -w '%{{http_code}}' {url}", quiet=True, check=False)
        if rc_c != 0 or code.strip() != "200":
            raise DeployError(f"管理端可访问性检查失败：{url} -> {code.strip() or '无响应'}")
        log(f"{url} -> {code.strip()}")
    log(f"管理端发布完成，备份：{backup}")


# ---------------------------------------------------------------------------
# sql（在线上库执行已人工审核过的增量 SQL）
# ---------------------------------------------------------------------------
def resolve_placeholder(raw: str) -> str:
    val = raw.strip().strip('"').strip("'")
    m = re.fullmatch(r"\$\{([A-Za-z0-9_]+)(?::([^}]*))?\}", val)
    if not m:
        return val
    # 服务器端 Spring 占位符：优先使用默认值（即线上实际密码），避免被本机同名环境变量干扰
    return m.group(2) if m.group(2) is not None else os.environ.get(m.group(1), "")


def read_remote_db_password(sftp: paramiko.SFTPClient) -> str:
    raw = sftp.open(REMOTE_APP_CONFIG).read().decode("utf-8", "replace")
    lines = raw.splitlines()
    for i, line in enumerate(lines):
        if re.match(r"^\s*datasource:\s*$", line):
            base_indent = len(line) - len(line.lstrip())
            for sub in lines[i + 1:]:
                if sub.strip() and (len(sub) - len(sub.lstrip())) <= base_indent:
                    break
                m = re.match(r"^\s*password:\s*(.+)$", sub)
                if m:
                    return resolve_placeholder(m.group(1))
    raise DeployError(f"无法从 {REMOTE_APP_CONFIG} 解析数据库密码，请设置 C2C_MYSQL_PASSWORD 环境变量")


def sql(client: paramiko.SSHClient, sql_file: Path, confirmed: bool) -> None:
    if not confirmed:
        die("执行 SQL 可能修改/删除线上数据，请确认已审核并备份后追加 --yes 参数")
    if not sql_file.is_file() or sql_file.suffix.lower() != ".sql":
        die(f"请传入存在的 .sql 文件：{sql_file}")
    db_password = os.environ.get("C2C_MYSQL_PASSWORD")
    sftp = client.open_sftp()
    remote_sql = f"/tmp/c2c-deploy-{TS}.sql"
    remote_cnf = "/root/.c2c-deploy-mysql.cnf"
    try:
        if not db_password:
            db_password = read_remote_db_password(sftp)
        if not db_password:
            raise DeployError("数据库密码为空，无法执行 SQL")
        sftp.put(str(sql_file), remote_sql)
        sftp.chmod(remote_sql, 0o600)
        esc = db_password.replace("\\", "\\\\").replace('"', '\\"')
        cnf = (
            "[client]\n"
            "user=root\n"
            f'password="{esc}"\n'
            "host=127.0.0.1\n"
            "port=3306\n"
            "default-character-set=utf8mb4\n"
        )
        with sftp.open(remote_cnf, "w") as fh:
            fh.write(cnf)
        sftp.chmod(remote_cnf, 0o600)
        log(f"在线上库 c2c 执行：{sql_file.name}")
        run(client, f"mysql --defaults-extra-file={remote_cnf} c2c < {remote_sql}", timeout=300)
        log("SQL 执行完成（如涉及 sys_config，服务端读穿缓存会在下次读取时自动刷新；已有缓存键可重启或改配置刷新）")
    finally:
        try:
            sftp.remove(remote_sql)
        except Exception:
            pass
        try:
            sftp.remove(remote_cnf)
        except Exception:
            pass
        sftp.close()


# ---------------------------------------------------------------------------
# verify（只读检查）
# ---------------------------------------------------------------------------
def verify(client: paramiko.SSHClient) -> None:
    failed = False

    def check(name: str, ok: bool, detail: str) -> None:
        nonlocal failed
        mark = "OK  " if ok else "FAIL"
        print(f"[{mark}] {name}: {detail}")
        if not ok:
            failed = True

    main_pid = get_main_pid(client)
    rc_a, active, _ = run(client, f"systemctl is-active {SERVICE_NAME}", quiet=True, check=False)
    check("systemd c2c", active.strip() == "active", active.strip() or "unknown")

    rc_h, code, _ = run(client, f"curl -s -o /dev/null -w '%{{http_code}}' {HEALTH_URL}", quiet=True, check=False)
    check("后端健康接口", rc_h == 0 and code.strip() == "200", code.strip() or "无响应")

    _, listeners, _ = run(client, "ss -ltnp 2>/dev/null | grep ':8080 ' || true", quiet=True)
    check(
        "8080 归属 systemd 主进程",
        bool(main_pid) and f"pid={main_pid}" in listeners,
        f"MainPID={main_pid}，监听：{listeners.strip() or '无'}",
    )

    for url in (
        "https://icatfish.site/",
        "https://icatfish.site/product",
        "http://81.71.118.128/admin/",
    ):
        rc_c, c, _ = run(client, f"curl -s -o /dev/null -w '%{{http_code}}' {url}", quiet=True, check=False)
        check(f"HTTP {url}", rc_c == 0 and c.strip() == "200", c.strip() or "无响应")

    if failed:
        raise DeployError("线上验证存在失败项")


# ---------------------------------------------------------------------------
# CLI
# ---------------------------------------------------------------------------
def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        description="C2C 生产环境部署脚本（密码只能通过环境变量 C2C_SSH_PASSWORD 传入）"
    )
    parser.add_argument("--jar", type=Path, default=LOCAL_JAR, help=f"后端 jar 路径（默认 {LOCAL_JAR}）")
    sub = parser.add_subparsers(dest="command", required=True)

    sub.add_parser("backend", help="发布后端 jar、重启 systemd 服务并做健康检查")
    p_front = sub.add_parser("frontend", help="发布用户端静态文件（不重启服务）")
    p_front.add_argument("--dist", type=Path, default=LOCAL_FRONTEND_DIST, help="用户端 dist 目录")
    p_admin = sub.add_parser("admin", help="发布管理后台静态文件（先传临时目录再切换）")
    p_admin.add_argument("--dist", type=Path, default=LOCAL_ADMIN_DIST, help="管理端 dist 目录")

    p_sql = sub.add_parser("sql", help="在线上 c2c 库执行本地增量 SQL（需 --yes）")
    p_sql.add_argument("file", type=Path, help="本地 .sql 文件路径")
    p_sql.add_argument("--yes", action="store_true", help="确认已审核并备份，允许执行")

    sub.add_parser("verify", help="只读验证线上服务与页面状态")
    sub.add_parser("all", help="依次发布 backend、frontend、admin")
    return parser


def main() -> None:
    args = build_parser().parse_args()
    client = connect()
    try:
        if args.command == "backend":
            backend(client, args.jar)
        elif args.command == "frontend":
            frontend(client, args.dist or LOCAL_FRONTEND_DIST)
        elif args.command == "admin":
            admin(client, args.dist or LOCAL_ADMIN_DIST)
        elif args.command == "sql":
            sql(client, args.file, args.yes)
        elif args.command == "verify":
            verify(client)
        elif args.command == "all":
            backend(client, args.jar)
            frontend(client, LOCAL_FRONTEND_DIST)
            admin(client, LOCAL_ADMIN_DIST)
            verify(client)
    except DeployError as exc:
        die(str(exc))
    finally:
        client.close()


if __name__ == "__main__":
    try:
        main()
    except KeyboardInterrupt:
        die("用户中断")
