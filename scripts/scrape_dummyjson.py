#!/usr/bin/env python3
# /// script
# requires-python = ">=3.10"
# dependencies = ["requests", "pillow"]
# ///
"""从 DummyJSON 公开商品 API 抓取演示用真实商品数据与图片。

说明：
  - 仅用于本项目毕设演示数据集，低频、限量抓取公开 API，不绕过登录/验证码/反爬；
  - 商品图片转为 JPEG 并生成 400px 缩略图，保存在 data/scraped/<批次>/images/；
  - 输出清单 data/scraped/<批次>/products.json，供 scripts/import_scraped_to_prod.py 导入；
  - 不写入数据库、不包含任何线上/数据库凭据。

运行示例：
  uv run scripts/scrape_dummyjson.py --limit 200
"""
from __future__ import annotations

import argparse
import io
import json
import sys
import time
from collections import defaultdict
from datetime import datetime
from decimal import Decimal, ROUND_HALF_UP
from pathlib import Path

import requests
from PIL import Image, ImageOps

for _stream in (sys.stdout, sys.stderr):
    if isinstance(_stream, io.TextIOWrapper):
        _stream.reconfigure(encoding="utf-8", errors="replace")

API_URL = "https://dummyjson.com/products?limit=200&skip=0"
USER_AGENT = "c2c-campus-demo-dataset/1.0 (academic demo; polite low-volume fetch)"

# 目标平台分类与每类最多抓取数量（映射到现有 category.id）
CATEGORY_PLAN = [
    ("kitchen-accessories", 30, 401),
    ("groceries", 27, 401),
    ("sports-accessories", 17, 402),
    ("smartphones", 16, 302),
    ("mobile-accessories", 14, 205),
    ("mens-watches", 6, 401),
    ("beauty", 5, 401),
    ("fragrances", 5, 401),
    ("furniture", 5, 401),
    ("home-decoration", 5, 401),
    ("laptops", 5, 201),
    ("mens-shirts", 5, 501),
    ("mens-shoes", 5, 402),
    ("motorcycle", 5, 501),
    ("sunglasses", 5, 401),
    ("tops", 5, 501),
    ("vehicle", 5, 501),
    ("womens-bags", 5, 401),
    ("womens-dresses", 5, 501),
    ("womens-shoes", 5, 402),
    ("womens-watches", 5, 401),
    ("skin-care", 3, 401),
    ("tablets", 3, 202),
    ("womens-jewellery", 3, 401),
]

CONDITION_FACTOR = {1: Decimal("0.85"), 2: Decimal("0.72"), 3: Decimal("0.58"), 4: Decimal("0.45")}
CONDITION_TEXT = {1: "全新未使用", 2: "几乎全新", 3: "轻微使用痕迹", 4: "明显使用痕迹"}
LOCATIONS = ["南校区", "北校区", "景华校区", "开元校区"]
SELLERS = list(range(10001, 10011))
MAX_IMAGES_PER_PRODUCT = 2
MAIN_MAX_EDGE = 1200
THUMB_EDGE = 400


def log(msg: str) -> None:
    print(f"[scrape] {msg}", flush=True)


def fetch_products(session: requests.Session) -> list[dict]:
    log(f"请求公开商品数据：{API_URL}")
    resp = session.get(API_URL, timeout=30)
    resp.raise_for_status()
    payload = resp.json()
    products = payload.get("products") or []
    log(f"获取到 {len(products)} 条候选商品（API total={payload.get('total')}）")
    return products


def select_products(products: list[dict], limit: int) -> list[tuple[dict, int]]:
    buckets: dict[str, list[dict]] = defaultdict(list)
    for p in products:
        buckets[p.get("category")].append(p)
    selected: list[tuple[dict, int]] = []
    # 轮询各分类，保证品类分布均衡
    idx = 0
    while len(selected) < limit:
        progressed = False
        for category, cap, target_cid in CATEGORY_PLAN:
            if idx >= cap:
                continue
            bucket = buckets.get(category) or []
            if idx < len(bucket):
                selected.append((bucket[idx], target_cid))
                progressed = True
                if len(selected) >= limit:
                    break
        if not progressed:
            break
        idx += 1
    log(f"按分类计划选出 {len(selected)} 条商品")
    return selected


def map_category_id(product: dict, default_cid: int) -> int:
    if product.get("category") == "smartphones":
        text = f"{product.get('brand') or ''} {product.get('title') or ''}".lower()
        if "iphone" in text or "apple" in text:
            return 301  # 苹果手机
    return default_cid


def decimal_money(value: Decimal) -> Decimal:
    return value.quantize(Decimal("0.01"), rounding=ROUND_HALF_UP)


def build_product_record(product: dict, target_cid: int) -> dict:
    pid = int(product["id"])
    title = str(product.get("title") or "").strip()[:200]
    source_price = Decimal(str(product.get("price") or 0))
    if source_price <= 0:
        source_price = Decimal("9.99")
    discount = Decimal(str(product.get("discountPercentage") or 0))
    if Decimal("0") < discount < Decimal("100"):
        retail = source_price / (Decimal("1") - discount / Decimal("100"))
    else:
        retail = source_price * Decimal("1.25")
    original_price = decimal_money(max(retail, source_price * Decimal("1.15")))
    condition = (pid % 4) + 1
    price = decimal_money(max(Decimal("1.00"), source_price * CONDITION_FACTOR[condition]))
    if price > original_price:
        price = decimal_money(original_price * Decimal("0.85"))

    brand = str(product.get("brand") or "").strip()
    desc_src = str(product.get("description") or "").strip()
    description = (
        f"{brand + ' ' if brand else ''}{title}，{CONDITION_TEXT[condition]}，功能正常，实拍如图，支持校内自提。\n\n"
        f"商品说明：{desc_src}\n\n"
        f"数据来源：DummyJSON 公开商品演示数据（来源 ID {pid}）"
    )
    seller_id = SELLERS[(pid - 1) % len(SELLERS)]
    return {
        "source": "dummyjson",
        "source_id": pid,
        "seller_id": seller_id,
        "category_id": map_category_id(product, target_cid),
        "source_category": product.get("category"),
        "title": title,
        "description": description,
        "price": str(price),
        "original_price": str(original_price),
        "condition": condition,
        "status": 1,
        "freight_type": 1,
        "freight_amount": "0.00",
        "location": LOCATIONS[pid % len(LOCATIONS)],
        "view_count": 20 + (pid * 17) % 400,
        "favorite_count": (pid * 7) % 40,
        "rating": product.get("rating"),
        "brand": brand,
        "source_images": list(product.get("images") or [])[:MAX_IMAGES_PER_PRODUCT],
    }


def download_image(session: requests.Session, url: str, target: Path, max_edge: int, quality: int) -> None:
    last_err = None
    for attempt in range(1, 4):
        try:
            resp = session.get(url, timeout=30)
            resp.raise_for_status()
            img = Image.open(io.BytesIO(resp.content))
            img = ImageOps.exif_transpose(img)
            if img.mode in ("RGBA", "LA") or (img.mode == "P" and "transparency" in img.info):
                rgba = img.convert("RGBA")
                bg = Image.new("RGB", rgba.size, (255, 255, 255))
                bg.paste(rgba, mask=rgba.split()[-1])
                img = bg
            else:
                img = img.convert("RGB")
            img.thumbnail((max_edge, max_edge), Image.LANCZOS)
            target.parent.mkdir(parents=True, exist_ok=True)
            img.save(target, format="JPEG", quality=quality, optimize=True)
            return
        except Exception as e:
            last_err = e
            time.sleep(0.5 * attempt)
    raise RuntimeError(f"下载图片失败 {url}: {last_err}")


def scrape_one(session: requests.Session, record: dict, images_dir: Path) -> dict:
    pid = record["source_id"]
    downloaded = []
    for idx, url in enumerate(record.pop("source_images"), start=1):
        main_name = f"p{pid}_{idx}.jpg"
        thumb_name = f"p{pid}_{idx}_400.jpg"
        main_path = images_dir / main_name
        thumb_path = images_dir / thumb_name
        try:
            if not (main_path.exists() and main_path.stat().st_size > 0):
                download_image(session, url, main_path, MAIN_MAX_EDGE, 85)
            if not (thumb_path.exists() and thumb_path.stat().st_size > 0):
                download_image(session, url, thumb_path, THUMB_EDGE, 80)
            downloaded.append({
                "file": f"images/{main_name}",
                "thumb_file": f"images/{thumb_name}",
                "source_url": url,
            })
        except Exception as e:
            log(f"  [WARN] 商品 {pid} 第 {idx} 张图片失败，已跳过：{e}")
        time.sleep(0.05)
    record["images"] = downloaded
    return record


def main() -> None:
    parser = argparse.ArgumentParser(description="抓取 DummyJSON 公开商品数据与图片")
    parser.add_argument("--limit", type=int, default=200, help="最多抓取商品数（默认 200，覆盖全部 194 条）")
    parser.add_argument("--out", type=Path, default=Path("data/scraped"), help="输出根目录")
    parser.add_argument("--batch", default=datetime.now().strftime("%Y%m%d-%H%M%S"), help="批次号")
    args = parser.parse_args()

    batch_dir = args.out / args.batch
    images_dir = batch_dir / "images"
    images_dir.mkdir(parents=True, exist_ok=True)

    session = requests.Session()
    session.headers.update({"User-Agent": USER_AGENT, "Accept": "application/json,image/*"})

    candidates = fetch_products(session)
    selected = select_products(candidates, max(1, args.limit))

    results = []
    for i, (product, cid) in enumerate(selected, start=1):
        record = build_product_record(product, cid)
        log(f"[{i}/{len(selected)}] 处理商品 {record['source_id']}: {record['title']}（{record['source_category']}）")
        record = scrape_one(session, record, images_dir)
        if not record["images"]:
            log(f"  [WARN] 商品 {record['source_id']} 没有可用图片，已跳过")
            continue
        results.append(record)

    manifest = {
        "source": "DummyJSON https://dummyjson.com/products",
        "generated_at": datetime.now().isoformat(timespec="seconds"),
        "batch": args.batch,
        "count": len(results),
        "products": results,
    }
    manifest_path = batch_dir / "products.json"
    manifest_path.write_text(json.dumps(manifest, ensure_ascii=False, indent=2), encoding="utf-8")
    log(f"抓取完成：{len(results)} 条商品，清单：{manifest_path}")
    log(f"图片目录：{images_dir}")


if __name__ == "__main__":
    main()
