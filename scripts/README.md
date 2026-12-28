# 抓取真实商品数据与生产导入脚本

> 数据集仅用于本项目毕设演示；来源为 **DummyJSON 公开商品 API**（`https://dummyjson.com/products`），
> 脚本低频、限量访问，不绕过登录/验证码/反爬，不采集个人信息。

> 当前仓库内置商品数据集：批次 `20261228-083439`（194 条商品，620 个图片文件），图片位于 `uploads/scraped/20261228-083439/`，已同步写入 `sql/data.sql`。

## 脚本说明

| 脚本 | 作用 |
|---|---|
| `backup_prod.py` | 导入前备份生产 MySQL 全库与 `uploads` 图片目录到服务器 `/softservice/c2c/backups/pre-scrape-<时间戳>/` |
| `scrape_dummyjson.py` | 抓取 DummyJSON 公开商品信息与图片到本地 `data/scraped/<批次>/`（已加入 `.gitignore`），生成图片主图与 400px 缩略图 |
| `import_scraped_to_prod.py` | 上传图片到线上 `uploads/scraped/<批次>/` 并导入商品到生产库；默认按 `(seller_id, title)` 判重追加，`--replace-products` 可清空旧商品后替换导入，成功后清理 Redis `product:*` 缓存 |

所有脚本均使用 Python 3.10+ 与 PEP 723 内联依赖（`uv run scripts/xxx.py` 会自动安装依赖），不含任何密码。

## 使用步骤

### 1. 备份线上旧数据（必须先执行）

```bash
export C2C_SSH_PASSWORD='<服务器 root 密码>'
uv run scripts/backup_prod.py
```

备份目录示例：`/softservice/c2c/backups/pre-scrape-YYYYMMDD-HHMMSS/`
- `c2c-db.sql.gz`：MySQL 全库逻辑备份
- `uploads.tar.gz`：原图片目录归档
- `manifest.txt`：时间、文件大小与 SHA-256

回滚：
```bash
# 恢复数据库
gunzip < /softservice/c2c/backups/pre-scrape-<时间戳>/c2c-db.sql.gz | mysql -uroot -p c2c
# 恢复图片目录
tar -xzf /softservice/c2c/backups/pre-scrape-<时间戳>/uploads.tar.gz -C /softservice/c2c/
```

### 2. 在本地抓取数据与图片

```bash
uv run scripts/scrape_dummyjson.py --limit 200   # 全部 194 条；也可用 --limit 60 等按需抓取
```

输出：
- `data/scraped/<批次>/products.json`：商品清单（已映射平台分类、卖家、成色、二手价格）
- `data/scraped/<批次>/images/`：主图 `p<来源ID>_<序号>.jpg` 与缩略图 `p<来源ID>_<序号>_400.jpg`

### 3. 校验后导入生产

默认追加；如需清空旧商品并统一替换为本批次数据，加 `--replace-products`（需先完成第 1 步备份）：

```bash
export C2C_SSH_PASSWORD='<服务器 root 密码>'
export C2C_MYSQL_PASSWORD='<生产数据库密码>'
export C2C_MYSQL_HOST='<生产数据库地址>'
export C2C_MYSQL_PORT=3306
export C2C_MYSQL_USER=root
export C2C_MYSQL_DB=c2c

# 先干跑校验清单与图片文件
uv run scripts/import_scraped_to_prod.py --manifest data/scraped/<批次>/products.json --dry-run

# 正式上传图片并追加商品
uv run scripts/import_scraped_to_prod.py --manifest data/scraped/<批次>/products.json

# 或：清空旧商品/商品图片/收藏/意向/评论/举报/申诉后替换导入（订单保留历史快照，自增 ID 不重置）
uv run scripts/import_scraped_to_prod.py --manifest data/scraped/<批次>/products.json --replace-products
```

说明：
- 图片先经 SFTP 上传到 `/softservice/c2c/uploads/scraped/<批次>/`，再在单个数据库事务中写入 `product` 与 `product_image`；
- 商品使用现有演示卖家账号 `10001~10010`，分摊到已有分类；`--replace-products` 会在单个事务内清空旧商品及关联记录（订单保留）；
- 导入完成后清理 Redis `product:*` 商品缓存，并保留商品自增 ID 不重置，避免历史订单 `product_id` 误指向新商品；
- 图片 URL 例如 `/files/scraped/<批次>/p121_1.jpg`，缩略图 `/files/scraped/<批次>/p121_1_400.jpg`；
- 仓库内保留同批次商品图片（`uploads/scraped/<批次>/`），`sql/data.sql` 的演示商品也同步替换为该批次数据。
