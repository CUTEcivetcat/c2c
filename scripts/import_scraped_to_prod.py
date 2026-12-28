#!/usr/bin/env python3
# /// script
# requires-python = ">=3.10"
# dependencies = ["pymysql", "paramiko"]
# ///
"""将 scripts/scrape_dummyjson.py 生成的商品清单与图片导入生产环境（默认追加幂等，可选替换旧商品）。

安全约束：
  - SSH 密码只从 C2C_SSH_PASSWORD 读取；MySQL 密码只从 C2C_MYSQL_PASSWORD 读取；
  - 默认按 (seller_id, title) 判重追加，不修改/删除旧商品；
  - 加 --replace-products 时在同一事务中清空旧商品及其依赖记录（订单保留，不重置自增 ID），请先完成备份；
  - 导入成功后清理 Redis 中 product:* 商品缓存；
  - 先上传图片并校验，再在单个数据库事务中写入商品与图片记录；
  - 支持 --dry-run 只校验清单和文件，不连接任何服务。

运行示例：
  export C2C_SSH_PASSWORD=... C2C_MYSQL_PASSWORD=...
  export C2C_MYSQL_HOST=127.0.0.1 C2C_MYSQL_PORT=3306 C2C_MYSQL_USER=root C2C_MYSQL_DB=c2c
  uv run scripts/import_scraped_to_prod.py --manifest data/scraped/<batch>/products.json --replace-products
"""
from __future__ import annotations

import argparse
import io
import json
import os
import re
import sys
from datetime import datetime, timedelta
from decimal import Decimal
from pathlib import Path

import paramiko
import pymysql

for _stream in (sys.stdout, sys.stderr):
    if isinstance(_stream, io.TextIOWrapper):
        _stream.reconfigure(encoding="utf-8", errors="replace")

REMOTE_BASE = "/softservice/c2c"
REMOTE_UPLOADS = f"{REMOTE_BASE}/uploads"
DEFAULT_SSH_HOST = "81.71.118.128"
DEFAULT_SSH_PORT = 22
DEFAULT_SSH_USER = "root"


def die(msg: str) -> None:
    print(f"[import][ERROR] {msg}", file=sys.stderr, flush=True)
    raise SystemExit(1)


def log(msg: str) -> None:
    print(f"[import] {msg}", flush=True)


def find_latest_manifest() -> Path:
    root = Path("data/scraped")
    candidates = sorted(root.glob("*/products.json"), key=lambda p: p.stat().st_mtime, reverse=True)
    if not candidates:
        die("未找到 data/scraped/*/products.json，请先运行 scripts/scrape_dummyjson.py")
    return candidates[0]


def ssh_connect(args: argparse.Namespace) -> paramiko.SSHClient:
    password = os.environ.get("C2C_SSH_PASSWORD")
    if not password:
        die("缺少环境变量 C2C_SSH_PASSWORD")
    client = paramiko.SSHClient()
    client.set_missing_host_key_policy(paramiko.AutoAddPolicy())
    try:
        client.connect(args.ssh_host, args.ssh_port, args.ssh_user, password, timeout=20)
    except Exception as e:
        die(f"SSH 连接失败：{e}")
    return client


def run_ssh(client: paramiko.SSHClient, cmd: str, timeout: int = 120) -> str:
    _, out, err = client.exec_command(cmd, timeout=timeout)
    code = out.channel.recv_exit_status()
    stdout = out.read().decode("utf-8", "replace")
    stderr = err.read().decode("utf-8", "replace")
    if code != 0:
        raise RuntimeError(f"命令失败（exit={code}）：{cmd}\n{stderr.strip()}")
    return stdout


def upload_images(manifest: dict, manifest_dir: Path, args: argparse.Namespace) -> str:
    batch = manifest["batch"]
    remote_dir = f"{REMOTE_UPLOADS}/scraped/{batch}"
    files: list[tuple[Path, str]] = []
    for p in manifest["products"]:
        for img in p.get("images") or []:
            for key in ("file", "thumb_file"):
                local = manifest_dir / img[key]
                if not local.is_file() or local.stat().st_size == 0:
                    die(f"图片文件缺失或为空：{local}")
                files.append((local, remote_dir + "/" + local.name))
    # 去重
    unique: dict[str, Path] = {}
    for local, remote in files:
        unique[remote] = local

    log(f"待上传图片 {len(unique)} 个 -> {remote_dir}")
    client = ssh_connect(args)
    sftp = client.open_sftp()
    try:
        run_ssh(client, f"mkdir -p {remote_dir} && chmod 755 {remote_dir}")
        for i, (remote, local) in enumerate(unique.items(), start=1):
            tmp = remote + ".tmp"
            sftp.put(str(local), tmp)
            sftp.chmod(tmp, 0o644)
            sftp.rename(tmp, remote)
            if i % 40 == 0 or i == len(unique):
                log(f"已上传 {i}/{len(unique)}")
        run_ssh(client, f"chown -R www:www {REMOTE_UPLOADS}/scraped 2>/dev/null || true")
    finally:
        sftp.close()
        client.close()
    return remote_dir


def resolve_placeholder(raw: str) -> str:
    val = raw.strip().strip('"').strip("'")
    m = re.fullmatch(r"\$\{([A-Za-z0-9_]+)(?::([^}]*))?\}", val)
    if not m:
        return val
    return m.group(2) if m.group(2) is not None else os.environ.get(m.group(1), "")


def clear_redis_product_cache(args: argparse.Namespace) -> None:
    """清理生产 Redis 中 product:* 缓存；失败只告警，不影响已提交的数据。"""
    client = ssh_connect(args)
    try:
        remote_script = r"""
import os, re, shutil, subprocess, sys
cfg = "/softservice/c2c/config/application-pro.yml"
def placeholder(raw):
    val = raw.strip().strip('"').strip("'")
    m = re.fullmatch(r"\$\{([A-Za-z0-9_]+)(?::([^}]*))?\}", val)
    if not m:
        return val
    return m.group(2) if m.group(2) is not None else os.environ.get(m.group(1), "")
pwd = ""
lines = open(cfg, encoding="utf-8").read().splitlines()
for i, line in enumerate(lines):
    if re.match(r"^\s*redis:\s*$", line):
        base = len(line) - len(line.lstrip())
        for sub in lines[i + 1:]:
            if sub.strip() and (len(sub) - len(sub.lstrip())) <= base:
                break
            m = re.match(r"^\s*password:\s*(.+)$", sub)
            if m:
                pwd = placeholder(m.group(1))
                break
        if pwd:
            break
if not shutil.which("redis-cli"):
    sys.exit(0)
env = os.environ.copy()
if pwd:
    env["REDISCLI_AUTH"] = pwd
scan = subprocess.run(["redis-cli", "--scan", "--pattern", "product:*"], env=env, capture_output=True, text=True)
keys = [k for k in scan.stdout.splitlines() if k]
if keys:
    for i in range(0, len(keys), 200):
        subprocess.run(["redis-cli", "del", *keys[i:i + 200]], env=env, capture_output=True)
subprocess.run(["redis-cli", "del", "product:hot"], env=env, capture_output=True)
print(f"cleared={len(keys)}")
"""
        cmd = "python3 - <<'PYEOF'\n" + remote_script + "\nPYEOF"
        _, out, err = client.exec_command(cmd, timeout=60)
        code = out.channel.recv_exit_status()
        stdout = out.read().decode("utf-8", "replace").strip()
        stderr = err.read().decode("utf-8", "replace").strip()
        if code == 0:
            log(f"已清理 Redis 商品缓存（{stdout or 'ok'}）")
        else:
            log(f"[WARN] 清理 Redis 商品缓存失败（不影响数据导入）：{stderr[:300]}")
    except Exception as e:
        log(f"[WARN] 清理 Redis 商品缓存异常（不影响数据导入）：{e}")
    finally:
        client.close()


def db_connect(args: argparse.Namespace):
    password = os.environ.get("C2C_MYSQL_PASSWORD")
    if not password:
        die("缺少环境变量 C2C_MYSQL_PASSWORD")
    try:
        return pymysql.connect(
            host=args.mysql_host,
            port=args.mysql_port,
            user=args.mysql_user,
            password=password,
            database=args.mysql_db,
            charset="utf8mb4",
            autocommit=False,
            connect_timeout=15,
        )
    except Exception as e:
        die(f"MySQL 连接失败：{e}")


def main() -> None:
    parser = argparse.ArgumentParser(description="导入抓取商品与图片到生产环境（默认追加，可替换旧商品）")
    parser.add_argument("--manifest", type=Path, default=None, help="products.json 路径（默认取最新批次）")
    parser.add_argument("--dry-run", action="store_true", help="仅校验清单和图片，不连接服务器/数据库")
    parser.add_argument("--replace-products", action="store_true",
                        help="清空旧商品、商品图片及关联收藏/意向/评论/举报/申诉后导入本批次（需先备份；订单保留）")
    parser.add_argument("--ssh-host", default=os.environ.get("C2C_SSH_HOST", DEFAULT_SSH_HOST))
    parser.add_argument("--ssh-port", type=int, default=int(os.environ.get("C2C_SSH_PORT", DEFAULT_SSH_PORT)))
    parser.add_argument("--ssh-user", default=os.environ.get("C2C_SSH_USER", DEFAULT_SSH_USER))
    parser.add_argument("--mysql-host", default=os.environ.get("C2C_MYSQL_HOST", "127.0.0.1"))
    parser.add_argument("--mysql-port", type=int, default=int(os.environ.get("C2C_MYSQL_PORT", "3306")))
    parser.add_argument("--mysql-user", default=os.environ.get("C2C_MYSQL_USER", "root"))
    parser.add_argument("--mysql-db", default=os.environ.get("C2C_MYSQL_DB", "c2c"))
    args = parser.parse_args()

    manifest_path = args.manifest or find_latest_manifest()
    manifest_dir = manifest_path.resolve().parent
    if not manifest_path.is_file():
        die(f"清单不存在：{manifest_path}")
    manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    products = manifest.get("products") or []
    if not products:
        die("清单中没有商品")
    batch = manifest.get("batch")
    if not batch:
        die("清单缺少 batch 字段")

    # 校验本地图片文件
    missing = []
    for p in products:
        imgs = p.get("images") or []
        if not imgs:
            missing.append(f"商品 {p.get('source_id')} 无图片")
            continue
        for img in imgs:
            for key in ("file", "thumb_file"):
                path = manifest_dir / img[key]
                if not path.is_file() or path.stat().st_size == 0:
                    missing.append(str(path))
    if missing:
        die("图片文件校验失败：\n  " + "\n  ".join(missing[:10]))
    log(f"清单：{manifest_path}，批次：{batch}，商品 {len(products)} 条")

    if args.dry_run:
        total_imgs = sum(len((p.get("images") or [])) * 2 for p in products)
        log(f"[dry-run] 校验通过：{len(products)} 条商品，{total_imgs} 个图片文件，未连接服务器/数据库")
        return

    # 1) 上传图片（先图片后数据库，失败不会产生孤立商品记录）
    remote_dir = upload_images(manifest, manifest_dir, args)
    url_prefix = f"/files/scraped/{batch}"

    # 2) 导入数据库（单事务，按 seller_id + title 判重，保留旧数据）
    conn = db_connect(args)
    inserted = 0
    skipped = 0
    failed = 0
    try:
        with conn.cursor() as cur:
            seller_ids = sorted({int(p["seller_id"]) for p in products})
            cur.execute(
                "SELECT id FROM `user` WHERE id IN (" + ",".join(["%s"] * len(seller_ids)) + ")",
                seller_ids,
            )
            existing_sellers = {int(r[0]) for r in cur.fetchall()}
            missing_sellers = sorted(set(seller_ids) - existing_sellers)
            if missing_sellers:
                die(f"卖家账号不存在：{missing_sellers}")

            category_ids = sorted({int(p["category_id"]) for p in products})
            cur.execute(
                "SELECT id FROM category WHERE id IN (" + ",".join(["%s"] * len(category_ids)) + ")",
                category_ids,
            )
            existing_cats = {int(r[0]) for r in cur.fetchall()}
            missing_cats = sorted(set(category_ids) - existing_cats)
            if missing_cats:
                die(f"分类不存在：{missing_cats}")

            if args.replace_products:
                # 依赖表先删，商品图片/商品最后删；订单表保留历史快照，不重置自增 ID
                for table in ("report", "product_appeal", "product_comment", "product_intent", "favorite", "product_image", "product"):
                    cur.execute(f"DELETE FROM `{table}`")
                log("已清空旧商品与关联记录（订单保留历史快照，自增 ID 不重置）")

            now = datetime.now()
            for p in products:
                seller_id = int(p["seller_id"])
                title = str(p["title"]).strip()[:200]
                cur.execute(
                    "SELECT id FROM product WHERE seller_id=%s AND title=%s LIMIT 1",
                    (seller_id, title),
                )
                if cur.fetchone() is not None:
                    skipped += 1
                    continue
                pid = int(p["source_id"])
                created = now - timedelta(days=(pid % 30), hours=(pid % 24), minutes=(pid * 7) % 60)
                cur.execute(
                    "INSERT INTO product "
                    "(seller_id, category_id, title, description, price, original_price, `condition`, "
                    "status, freight_type, freight_amount, view_count, favorite_count, location, created_at, updated_at) "
                    "VALUES (%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s)",
                    (
                        seller_id,
                        int(p["category_id"]),
                        title,
                        p.get("description") or "",
                        Decimal(str(p["price"])),
                        Decimal(str(p["original_price"])),
                        int(p["condition"]),
                        int(p.get("status", 1)),
                        int(p.get("freight_type", 1)),
                        Decimal(str(p.get("freight_amount") or "0.00")),
                        int(p.get("view_count", 0)),
                        int(p.get("favorite_count", 0)),
                        p.get("location") or "南校区",
                        created,
                        created,
                    ),
                )
                product_id = cur.lastrowid
                for idx, img in enumerate(p.get("images") or []):
                    main_name = Path(img["file"]).name
                    thumb_name = Path(img["thumb_file"]).name
                    cur.execute(
                        "INSERT INTO product_image (product_id, url, thumb_url, sort_order, is_cover, created_at) "
                        "VALUES (%s,%s,%s,%s,%s,%s)",
                        (
                            product_id,
                            f"{url_prefix}/{main_name}",
                            f"{url_prefix}/{thumb_name}",
                            idx,
                            1 if idx == 0 else 0,
                            created,
                        ),
                    )
                inserted += 1
                if inserted % 20 == 0:
                    log(f"已写入 {inserted} 条商品...")
        conn.commit()
    except SystemExit:
        conn.rollback()
        raise
    except Exception as e:
        conn.rollback()
        die(f"数据库导入失败，已回滚：{e}")
    finally:
        conn.close()

    log(f"导入完成：新增 {inserted} 条，跳过已存在 {skipped} 条，失败 {failed} 条")
    clear_redis_product_cache(args)
    log(f"图片远程目录：{remote_dir}")
    log(f"访问地址示例：https://icatfish.site{url_prefix}/p{products[0]['source_id']}_1.jpg")


if __name__ == "__main__":
    main()
