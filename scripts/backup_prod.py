#!/usr/bin/env python3
# /// script
# requires-python = ">=3.10"
# dependencies = ["paramiko"]
# ///
"""导入抓取商品前，备份生产 MySQL 全库与 uploads 图片目录。

安全约束：
  - SSH 密码只从环境变量 C2C_SSH_PASSWORD 读取，不在命令行/脚本/仓库中出现明文；
  - 数据库密码从服务器 application-pro.yml 读取，写入临时 .cnf 后立即删除；
  - 备份保存在服务器 /softservice/c2c/backups/pre-scrape-<时间戳>/，权限 700/600。

运行示例：
  uv run scripts/backup_prod.py
  uv run scripts/backup_prod.py --host 1.2.3.4 --port 22 --user root
"""
from __future__ import annotations

import argparse
import io
import os
import re
import sys
from datetime import datetime

import paramiko

for _stream in (sys.stdout, sys.stderr):
    if isinstance(_stream, io.TextIOWrapper):
        _stream.reconfigure(encoding="utf-8", errors="replace")

REMOTE_BASE = "/softservice/c2c"
REMOTE_UPLOADS = f"{REMOTE_BASE}/uploads"
REMOTE_CONFIG = f"{REMOTE_BASE}/config/application-pro.yml"
DEFAULT_HOST = "81.71.118.128"
DEFAULT_PORT = 22
DEFAULT_USER = "root"


def die(msg: str) -> None:
    print(f"[backup][ERROR] {msg}", file=sys.stderr, flush=True)
    raise SystemExit(1)


def log(msg: str) -> None:
    print(f"[backup] {msg}", flush=True)


def connect(args: argparse.Namespace) -> paramiko.SSHClient:
    password = os.environ.get("C2C_SSH_PASSWORD")
    if not password:
        die("缺少环境变量 C2C_SSH_PASSWORD（当前会话临时设置，不要写入文件）")
    client = paramiko.SSHClient()
    client.set_missing_host_key_policy(paramiko.AutoAddPolicy())
    try:
        client.connect(args.host, args.port, args.user, password, timeout=20)
    except Exception as e:
        die(f"SSH 连接失败：{e}")
    return client


def run(client: paramiko.SSHClient, cmd: str, timeout: int = 600) -> str:
    _, out, err = client.exec_command(cmd, timeout=timeout)
    code = out.channel.recv_exit_status()
    stdout = out.read().decode("utf-8", "replace")
    stderr = err.read().decode("utf-8", "replace")
    if code != 0:
        raise RuntimeError(f"命令失败（exit={code}）：{cmd}\n{stderr.strip()}")
    return stdout


def resolve_placeholder(raw: str) -> str:
    val = raw.strip().strip('"').strip("'")
    m = re.fullmatch(r"\$\{([A-Za-z0-9_]+)(?::([^}]*))?\}", val)
    if not m:
        return val
    return m.group(2) if m.group(2) is not None else os.environ.get(m.group(1), "")


def read_remote_db_password(sftp) -> str:
    raw = sftp.open(REMOTE_CONFIG).read().decode("utf-8", "replace")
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
    die(f"无法从 {REMOTE_CONFIG} 解析数据库密码")


def main() -> None:
    parser = argparse.ArgumentParser(description="备份生产 MySQL 全库与 uploads 图片目录")
    parser.add_argument("--host", default=os.environ.get("C2C_SSH_HOST", DEFAULT_HOST))
    parser.add_argument("--port", type=int, default=int(os.environ.get("C2C_SSH_PORT", DEFAULT_PORT)))
    parser.add_argument("--user", default=os.environ.get("C2C_SSH_USER", DEFAULT_USER))
    args = parser.parse_args()

    ts = datetime.now().strftime("%Y%m%d-%H%M%S")
    backup_dir = f"{REMOTE_BASE}/backups/pre-scrape-{ts}"
    temp_cnf = f"/tmp/c2c-backup-{ts}.cnf"
    client = connect(args)
    sftp = client.open_sftp()
    try:
        db_password = read_remote_db_password(sftp)
        if not db_password:
            die("数据库密码为空")
        esc = db_password.replace("\\", "\\\\").replace('"', '\\"')
        cnf = (
            "[client]\n"
            "user=root\n"
            f'password="{esc}"\n'
            "host=127.0.0.1\n"
            "port=3306\n"
            "default-character-set=utf8mb4\n"
        )
        with sftp.open(temp_cnf, "w") as fh:
            fh.write(cnf)
        sftp.chmod(temp_cnf, 0o600)

        run(client, f"mkdir -p {backup_dir} && chmod 700 {backup_dir}")
        log(f"备份目录：{backup_dir}")

        # 1) 全库逻辑备份（一致性快照，gzip 压缩）
        log("开始备份 MySQL 全库 c2c ...")
        run(
            client,
            "bash -lc 'set -o pipefail; "
            f"mysqldump --defaults-extra-file={temp_cnf} --single-transaction --quick "
            "--routines --triggers --hex-blob --default-character-set=utf8mb4 c2c "
            f"| gzip -1 > {backup_dir}/c2c-db.sql.gz' && chmod 600 {backup_dir}/c2c-db.sql.gz",
            timeout=900,
        )

        # 2) uploads 图片目录归档
        log("开始备份 uploads 图片目录 ...")
        run(
            client,
            f"tar -czf {backup_dir}/uploads.tar.gz -C {REMOTE_BASE} uploads "
            f"&& chmod 600 {backup_dir}/uploads.tar.gz",
            timeout=600,
        )

        # 3) 校验备份文件
        dump_sha = run(client, f"sha256sum {backup_dir}/c2c-db.sql.gz").split()[0]
        uploads_sha = run(client, f"sha256sum {backup_dir}/uploads.tar.gz").split()[0]
        sizes = run(client, f"ls -lh {backup_dir}").strip()
        manifest = (
            f"backup_time={ts}\n"
            f"host={args.host}\n"
            f"database=c2c\n"
            f"db_dump=c2c-db.sql.gz\n"
            f"db_dump_sha256={dump_sha}\n"
            f"uploads=uploads.tar.gz\n"
            f"uploads_sha256={uploads_sha}\n"
        )
        with sftp.open(f"{backup_dir}/manifest.txt", "w") as fh:
            fh.write(manifest)
        sftp.chmod(f"{backup_dir}/manifest.txt", 0o600)

        log("备份完成：")
        for line in sizes.splitlines():
            log("  " + line)
        log(f"DB SHA256={dump_sha}")
        log(f"uploads SHA256={uploads_sha}")
        log("回滚提示：解压 uploads.tar.gz 到 /softservice/c2c/，恢复 DB："
            f"gunzip < {backup_dir}/c2c-db.sql.gz | mysql -uroot -p c2c")
    except Exception as e:
        die(f"备份失败：{e}")
    finally:
        try:
            sftp.remove(temp_cnf)
        except Exception:
            pass
        sftp.close()
        client.close()


if __name__ == "__main__":
    main()
