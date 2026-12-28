# SQL 目录说明

> **当前只有一套全量脚本**：历史增量已全部并入 `init.sql` + `data.sql`，线上库已执行确认的旧增量脚本已清理。
> 轮播图（banner）功能已废弃并清理，全量脚本不再包含 `banner` 表；2026-12-26 增量已并入全量脚本并在线上执行完成，对应增量文件已清理。
> 当前 `sql/sqlgx/` 为空：已执行的增量脚本均已清理；2026-12-28 商品逻辑删除字段（`product.is_deleted`）已并入 `init.sql` 并在线上执行完成。

## 一、全量脚本（全新环境 / 重灌唯一入口）

| 文件 | 用途 | 用法 |
|---|---|---|
| `init.sql` | **全量建表**：26 张表 + 全部字段（含 `product.is_deleted` 逻辑删除、`secondary_pwd`、`admin_level`、`admin_perms`、`sys_config`、`faq` 客服知识库、`ai_publish_log` AI 发布日志） | `mysql -uroot -p c2c < init.sql` |
| `data.sql` | **全量演示数据**：演示用户（含 admin 总管理员与 10 个卖家账号）+ 平台助手账号 + 30 条 FAQ + 登录锁定/限流等系统配置 + 194 条 DummyJSON 真实商品演示数据（批次 `20261228-083439`）、商品图片、示例订单/评价/收藏/意向等 | `mysql -uroot -p c2c < data.sql` |

```bash
mysql -uroot -p c2c < init.sql   # ① 建表（会清空重建 c2c 库）
mysql -uroot -p c2c < data.sql   # ② 导入演示数据
```

## 二、更新规范

1. 新增表/字段/数据 → **直接同步进全量脚本**（`init.sql` 加表/字段、`data.sql` 加数据），保证全新部署一步到位，不另立增量文件。
2. 线上已有库需要平滑升级且不方便重灌时 → 在 **`sql/sqlgx/`** 目录放一份增量 SQL，**文件名 = 执行时间**（格式 `YYYY-MM-DD_HHmm.sql`，如 `2026-11-01_0130.sql`），幂等语法优先（MariaDB 可用 `IF [NOT] EXISTS`）。文件头部注释写清：用途、适用库、是否已执行。
3. 全量脚本任何修改必须自测通过（建库 → 导数 → 启动后端验证核心页面）后再交付。

## 三、关键数据约定

- 总管理员：`admin`（`role=1` + `admin_level=2` + `admin_perms='*'`）
- 次级管理员：`role=1` 且 `username<>'admin'`（`admin_level=1`，权限码按需配置）
- 审核员：`role=2`（仅用户端审核工作台，不能登录管理端口）
- 演示登录：手机号验证码登录（测试环境验证码回显）或 演示账号统一密码 `ww123456`（含 admin，见 data.sql 头部注释）
- 商品演示数据：来源于 DummyJSON 公开商品 API（仅用于毕设演示），`data.sql` 中所有商品图片路径为 `/files/scraped/20261228-083439/*.jpg`，对应仓库目录 `uploads/scraped/20261228-083439/`（部署时同步到服务器 `/softservice/c2c/uploads/scraped/20261228-083439/`）
- 商品逻辑删除：`product.is_deleted`（0 正常 / 1 已删除），MyBatis-Plus 自动过滤；手写 SQL（AI 估价、图片归属校验等）已显式加 `is_deleted = 0`；卖家下架仍为 `status=4` 可重新上架
