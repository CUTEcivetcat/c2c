# SQL 目录说明

> **当前只有一套全量脚本**：历史增量（二级密码、三级权限、扩充数据）已全部并入 `init.sql` + `data.sql`，无需再执行任何增量/归档脚本。
> 轮播图（banner）功能已废弃并清理，全量脚本不再包含 `banner` 表；存量库可执行 `sql/sqlgx/2026-12-26_1300.sql` 删除旧表并补齐登录重试配置项。

## 一、全量脚本（全新环境 / 重灌唯一入口）

| 文件 | 用途 | 用法 |
|---|---|---|
| `init.sql` | **全量建表**：25 张表 + 全部字段（含 `secondary_pwd`、`admin_level`、`admin_perms`、`sys_config`、`faq` 客服知识库） | `mysql -uroot -p c2c < init.sql` |
| `data.sql` | **全量演示数据**：8 用户（admin 总管理员）+ 平台助手账号 + 30 条 FAQ + 登录锁定/限流等系统配置 + 30 商品、图、订单/钱包等 | `mysql -uroot -p c2c < data.sql` |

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
