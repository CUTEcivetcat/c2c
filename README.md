# 青禾集市（C2C）

> 🔄 让闲置流转起来 —— 一个前后端分离的 C2C 二手交易系统（Spring Boot 单体 + Vue3 双前端）。

---

## ✨ 项目简介

**青禾集市** 是一个校园/社区场景的二手交易平台，支持商品发布与浏览、买卖双方站内私信、下单交易与评价、违规举报与审核申诉、管理员后台等完整闭环。代码结构清晰、注释齐全（中文），适合作为 **Java Web 全栈学习项目** 参考。

## 🚀 功能特性

| 模块 | 功能 |
|---|---|
| 👤 用户 | 邮箱/手机注册登录、验证码登录（本地开发验证码前端回显）、找回密码、收货地址、个人主页、信誉评分、**微信小程序登录**、**绑定手机号/邮箱** |
| 🛍️ 商品 | 发布/编辑/上下架、两级分类（**统一风格分类图标**）、多图上传、搜索筛选排序、**搜索历史/热门词/联想**、商品评论、购买意向、**猜你喜欢、浏览历史** |
| 💬 即时通讯 | 买卖双方站内私信、会话列表、未读角标、已读回执、微信风格聊天界面 |
| 📦 订单 | 下单/支付/**余额担保交易**/发货（模拟物流运单与轨迹）/确认收货/取消 全状态流转、订单快照、优惠券占用与释放、超时自动关单、**发货提醒与超时自动发货** |
| ⭐ 评价 | 交易完成后买卖双方互评、**信誉平均分自动计算** |
| 📢 公告 | 强制弹窗/停留秒数/滚动显示/**发布页右侧展示**，管理员全流程管理 |
| 💰 钱包 | **余额充值（演示银行卡 / 扫码二维码 H5 两方式）、演示银行卡绑定管理、模拟提现到演示卡、平台担保托管（支付/确认收款/退款）、资金流水（充值/提现/余额券到账等）** |
| 🎟️ 优惠券 | 满减/折扣/**余额券**（使用门槛/适用分类/折扣封顶）、领券与我的券包、结算选券抵扣、未支付占用券态与过期自动失效；余额券领取/分发即加余额，管理端券模板管理与**定向分发** |
| 🎯 活动弹窗 | 管理员配置的活动提示弹窗，可绑定优惠券等活动；绑券时有效期跟随券，支持优惠券/商品/公告/外链跳转 |
| 💬 意见反馈 | 用户在个人中心提交建议/反馈（联系方式可空），管理端分页查看（状态/关键字筛选）并回复是否采纳（已采纳/未采纳），用户端可查看我的建议与回复 |
| ⚑ 审核 | 举报/违规下架/申诉/昵称审核，审核员工作台 |
| 🖥️ 管理后台 | 仪表盘（ECharts、**7日/30日/自定义趋势**、**待处理卡片**、**低碳循环看板**）、用户/商品/**分类管理**/订单/审核/公告管理、**登录来源**、**二级密码 + 次级管理员 + 删除账户**、**侧边栏折叠**、**uiverse 风格** |
| 🤖 AI 智能发布 | **拍照即发布**：基于 Spring AI 多模态识别首图 → 一键回填标题/描述/分类/成色 + AI 建议价区间；**未配置 API Key 自动降级本地规则引擎**；同分类已售历史成交均价修正估价；Redis 按图 24h 缓存 |
| 💬 AI 智能客服 | **平台助手会话**：Spring AI 工具回调查订单状态/余额/公告（权限收敛）、FAQ 规则问答；大模型 + 规则引擎三层降级；快捷问题 chips；日限频；管理端「AI 接入」页配置 Base URL/Key/模型/超时（表单 + JSON 导入导出，运行时热更新），「系统设置」可开关 |
| 🌱 低碳循环 | **我的环保贡献**（成交笔数/累计省钱/减排量/植树等效）+ 管理端**低碳循环看板**（平台总览三卡 + 近 30 日减排趋势）；减排量为平台估算口径 |
| 📄 接口文档 | Swagger UI 在线文档（中文注释），接口 URL 常量集中管理 |

## 🛠️ 技术栈

| 层 | 技术 |
|---|---|
| 后端 | Java 17 · Spring Boot 3.3 · Spring AI 1.1(OpenAI 兼容) · MyBatis-Plus 3.5(boot3 starter) · MySQL 8 · Redis · JWT · Hutool · Lombok · SpringDoc 2.x(Swagger) |
| 用户端前端 | Vue 3 · Vite 5 · Vue Router · Pinia · Element Plus · ESLint |
| 管理端前端 | Vue 3 · Element Plus · ECharts · ESLint |
| 微信小程序 | 原生微信小程序（完整闭环：登录/发布/订单/钱包）· **已于 2026-11-13 停更**，后续迭代仅覆盖 Web 端，代码保留作历史参考 |
| 部署 | Maven 打包 jar（JDK 17）· Nginx 静态托管 · systemd · 宝塔面板 · `deploy-tools/deploy.py` 自动化发布 |

## 📁 项目结构

```
c2c/
├── src/main/java/com/c2c/        # 后端源码
│   ├── common/                   # 通用：统一响应R/异常/JWT过滤器/常量/配置/分布式锁/限流/分页工具
│   ├── user/                     # 用户模块：登录注册/地址/邮箱/微信登录
│   ├── product/                  # 商品模块：商品/分类/评论/意向/上传
│   ├── order/                    # 订单模块：下单/状态流转/担保交易/模拟物流/自动发货/超时任务/通知
│   ├── im/                       # 即时通讯：会话/消息/未读
│   ├── favorite/ rating/         # 收藏 / 评价
│   ├── review/                   # 举报/申诉/审核工作台
│   ├── wallet/                   # 余额钱包：绑演示卡/充值(银行卡+扫码H5)/提现/支付/退款/流水
│   ├── coupon/                   # 优惠券：模板/领取/结算抵扣/过期任务/余额券定向分发
│   ├── popup/                    # 活动弹窗：用户端生效弹窗查询 / 管理端 CRUD（可绑券跟随有效期）
│   ├── suggestion/               # 意见反馈：用户提交建议/我的建议 / 管理端分页查看与回复是否采纳
│   ├── ai/                       # AI 智能发布(多模态识别+规则引擎降级+历史价修正) / 智能客服会话看板与 FAQ 管理
│   ├── eco/                      # 低碳循环：用户环保贡献 / 平台减排总览与趋势
│   ├── announcement/             # 平台公告管理
│   └── admin/                    # 管理端接口：认证/统计/角色
├── src/main/resources/           # 配置（脱敏占位符版，真实值走外部 config/）
├── frontend/                     # 用户端前端（Vite 5173）
├── admin-frontend/               # 管理端前端（Vite 5174，base /admin/）
├── weapp/                        # 微信小程序（已于 2026-11-13 停更，历史保留，不再随 Web 端迭代）
├── sql/                          # init.sql 全量建表(25张) / data.sql 全量演示数据 / sqlgx/ 增量
├── config/                       # 外部配置模板与本地真实配置（含敏感值，已被 .gitignore 排除）
├── deploy-tools/                 # 正式生产发布脚本（Python + paramiko）与使用说明
├── deploy/                       # 历史脚本、示例配置与本地维护的 deploy/docs
├── start/                        # 前端一键启动脚本（bat/sh）
├── assets/                       # 演示图片等素材（部署时复制到 uploads/）
└── docs/                         # 文档中心：学习文档 8 册 / 项目计划书 / 优化台账 / 真实支付接入方案
```

> 📕 **文档中心：[docs/README.md](docs/README.md)** · 规划与里程碑：`docs/项目计划书.md` · 问题台账：`docs/优化台账.md`
>
> 🎓 **系统学习本项目：[docs/学习文档/README.md](docs/学习文档/README.md)**（8 册：架构/数据库/后端/前端/AI 链路/部署排障/面试/技术栈，含 4~6 周学习路线）· 🚀 生产发布：[deploy-tools/README.md](deploy-tools/README.md) · 历史部署手册 `deploy/docs/07`（本地维护）

## 🏃 快速开始（本地开发）

### 环境要求
- JDK **17**（Spring Boot 3.3 要求 17+；⚠️ 勿用 JDK 21+：Lombok 1.18.30 不支持，编译会报"找不到符号"）
- Maven 3.6+
- MySQL 8（或 MariaDB 10.3+）、Redis（本地或远程均可）
- Node.js 16+、npm

### 1. 数据库
```sql
-- 全新部署：建库 + 建表 + 演示数据（init 会清空重建 c2c 库）
source sql/init.sql;      -- 全量建表（25 张表 + 字段注释）
source sql/data.sql;      -- 全量演示数据（8 个人类用户含 admin 总管理员 + 平台助手 + 30+ 商品覆盖全部分类）

-- 注意：历史增量脚本（二级密码、管理员等级等）已全部并入全量脚本并删除，
-- 全新部署只需上面两步；SQL 目录规范详见 sql/README.md
```

### 2. 后端
```bash
# 复制配置模板并填入你的真实值（数据库/Redis/邮箱授权码/JWT密钥）
cp config/application.example.yml config/application-test.yml

mkdir logs        # Windows 先手动建日志目录（Spring Boot 不会自动创建父目录）
mvn clean package -DskipTests
java -jar target/c2c-monolith.jar
# 默认激活 test profile（读取 config/application-test.yml）；生产用 SPRING_PROFILES_ACTIVE=prod + config/application-pro.yml
# 启动后访问 http://localhost:8080/api/v1/swagger-ui/index.html 查看接口文档
```

> 配置说明：`src/main/resources/application*.yml` 为脱敏占位符版（可公开），
> 真实敏感值放在 `config/` 外部目录（已被 .gitignore 排除，不进仓库）。
> Spring Boot 启动时自动加载 jar 同目录 `config/` 下的配置并逐 key 覆盖。

### 3. 前端（任选一种）
```bash
# 方式一：一键脚本（Windows 双击 start-frontend.bat 或 Git Bash 运行）
bash start/start-frontend.sh frontend    # 用户端  http://localhost:5173
bash start/start-frontend.sh admin       # 管理端  http://localhost:5174
bash start/start-frontend.sh all         # 全部

# 方式二：手动
cd frontend && npm install && npm run dev
```

### 4. 代码检查（可选）
```bash
cd frontend && npm run lint   # ESLint 检查 Vue 项目
```

### 5. 微信小程序（已于 2026-11-13 停更，仅供历史参考）

> ⚠️ 小程序端自 **2026-11-13** 起停止维护，后续新功能/缺陷修复仅覆盖 Web 用户端与管理端；下列启动步骤仅为复现历史版本保留。

```bash
# 微信开发者工具 → 导入项目 → 选择 weapp/ 目录
# 修改 weapp/app.js 中的 serverUrl 为你的后端地址
# 需填入 AppID（或使用测试号）；勾选"不校验合法域名"
# 功能：微信登录、首页/分类/搜索、发布、详情、订单、钱包、收藏、绑定邮箱
```

## 📄 API 文档

部署后访问（接口前缀 `/api/v1`）：
- Swagger UI：`http://<host>:8080/api/v1/swagger-ui/index.html`
- 原始 JSON：`http://<host>:8080/api/v1/v3/api-docs`

> 除标注「公开」的接口外，均需请求头 `Authorization: Bearer <token>`（登录接口返回）。

## ☁️ 部署（生产）

> 现役生产环境的**正式发布入口**是 `deploy-tools/deploy.py`，命令、凭据约束、发布校验与回滚详见 [deploy-tools/README.md](deploy-tools/README.md)。以下为通用步骤，旧的手工脚本 `deploy/` 仅作历史参考。

1. 本地用 **JDK 17** 构建：`mvn clean package -DskipTests`；用户端 `cd frontend && npm run build`；管理端 `cd admin-frontend && npm run build`
2. 在项目根设置临时环境变量 `C2C_SSH_PASSWORD`（不要写入文件），然后按需发布：
   ```bash
   uv run --with paramiko python deploy-tools/deploy.py verify
   uv run --with paramiko python deploy-tools/deploy.py backend   # jar 校验/备份/替换/重启/健康检查
   uv run --with paramiko python deploy-tools/deploy.py frontend  # 用户端 dist
   uv run --with paramiko python deploy-tools/deploy.py admin     # 管理端 dist
   uv run --with paramiko python deploy-tools/deploy.py all       # 三端一键
   ```
3. 生产服务器外部配置位于 `/softservice/c2c/config/application-pro.yml`（服务器本地文件，不在 Git）；`SPRING_PROFILES_ACTIVE=prod`
4. 前端 `frontend/dist/` 和 `admin-frontend/dist/` 由 Nginx 托管（参考 `deploy/` 下示例配置）

### 日志

- 生产日志默认写入 **项目根 `logs/app.log`**（即 `/softservice/c2c/logs/app.log`，绝对路径，与启动目录无关）。
- 如使用 systemd/宝塔自定义启动，请确保日志目录存在，或显式设置环境变量 `APP_LOG_FILE=/绝对路径/logs/app.log`、`APP_LOG_DIR=/绝对路径/logs`（历史脚本 `deploy/start-backend.sh` 会 `mkdir -p logs` 并注入）。
- Spring Boot 的文件日志不会自动创建父目录，这是部署后「没有日志文件」最常见原因。

### 管理端安全（三级权限体系）

**权限模型（自上而下）：**

| 级别 | 标识 | 权限范围 |
|---|---|---|
| **总管理员（母管理）** | `admin_level=2`，username=admin | 最高权限：全部模块 + 配置次级/子级管理员并赋权 + 角色分配 + 删除账户（需二级密码） |
| **次级/子级管理员** | `admin_level=1`，role=1 | 拥有 `admin_perms` 中勾选的模块权限（数据大屏/用户/商品/订单/审核/公告/权限），可设置自己的二级密码 |
| **审核员** | `role=2` | **最低级别**：仅可进入用户端「审核工作台」（/review/**），**不能登录管理端口**（/admin/login 仅接受 role=1） |
| 普通用户 | role=0 | 用户端功能 |

**要点：**
- 所有管理员可在「安全设置」中设置自己的**二级密码**；**删除用户账户**必须输入二级密码（高危操作二次校验）。
- 仅总管理员（admin）可在「安全设置」中**添加/编辑/删除次级·子级管理员**：为其设置账户名 + 登录密码 + 二级密码 + 勾选模块权限（未勾选任何权限时仅可使用安全设置）。
- 权限在**后端强制校验**（AuthTokenFilter 按接口路径映射权限码）+ **前端菜单/路由过滤**双重控制；总管理员修改权限后，对应管理员重新登录生效。
- 删除用户时：目标不能是管理员/审核员，且该用户不能有进行中的订单（待支付~已收货），否则拒绝删除；删除会级联清理其商品、收藏、地址、评价、意向、会话等数据，历史已完成订单保留。

## 🔒 安全说明

- 真实密码/密钥/IP 一律放在本地 `config/`（gitignore 排除），仓库内仅保留占位符模板
- 同步/上传仓库前请自查：`config/`、`*.sql` 导出、部署文档等含真实信息的文件不得入仓
- 验证码回显仅本地开发开启（`app.sms-echo-code: true`），生产强制关闭（`application-prod.yml`）
- 高频/写接口（登录、发码、注册、发商品、领券、上传、AI 对话）按用户/IP + 接口做 Redis 窗口限流，超限返回 429；下单/支付基于 Redis 分布式锁防并发超卖

## 📜 许可证

本项目仅供学习交流使用，请勿用于商业用途。




## 📊 数据库表结构

共 25 张表，280 个字段。

### 关系图（E-R图）

```mermaid
%%{init: {'flowchart': {'nodeSpacing': 40, 'rankSpacing': 50}}}%%
flowchart LR
  subgraph 用户体系
    U[USER 用户表]-->UA[USER_ADDRESS 收货地址]
    U-->F[FAVORITE 收藏]
    U-->W[WALLET_LOG 资金流水]
    U-->BC[USER_BANK_CARD 演示银行卡]
    U-->R[REPORT 举报]
    U-->PA[PRODUCT_APPEAL 申诉]
    U-->SG[SUGGESTION 意见反馈]
    U-->A[ANNOUNCEMENT 公告]
    U-->AL[ADMIN_LOG 操作日志]
  end
  subgraph 商品体系
    P[PRODUCT 商品]-->PI[PRODUCT_IMAGE 图片]
    P-->PC[PRODUCT_COMMENT 评论]
    P-->PT[PRODUCT_INTENT 购买意向]
    P-->PA
    P-->R
  end
  subgraph 交易体系
    O[ORDER 订单]-->RT[RATING 评价]
    O-->W
    P-->O
    U-->O
  end
  subgraph 券体系
    CT[COUPON_TEMPLATE 券模板]-->UC[USER_COUPON 用户券]
    U-->UC
    UC-->O
    CT-->CAT
    CT-->AP[ACTIVITY_POPUP 活动弹窗]
  end
  subgraph 消息体系
    C[CONVERSATION 会话]-->M[MESSAGE 消息]
    U-->C
  end
  subgraph 其他
    N[NICKNAME_AUDIT 昵称审核]
    CAT[CATEGORY 分类]
    CFG[SYS_CONFIG 系统配置]
    FAQ[FAQ 客服知识库]
  end
```



### `admin_log`

> 管理端/审核操作日志

|字段|类型|注释|可空|默认|
|:---|---|:---|:---:|---|
|`id`|bigint(20)|ID|N||
|`operator_id`|bigint(20)|操作人ID|Y||
|`operator_role`|tinyint(4)|操作人角色|Y|0|
|`action`|varchar(50)|操作类型|N||
|`target_type`|varchar(20)|目标类型|N||
|`target_id`|bigint(20)|目标ID|Y||
|`detail`|varchar(1000)|详情|Y||
|`created_at`|datetime|操作时间|N|CURRENT_TIMESTAMP|

### `announcement`

> 平台公告

|字段|类型|注释|可空|默认|
|:---|---|:---|:---:|---|
|`id`|bigint(20)|ID|N||
|`title`|varchar(200)|标题|N||
|`content`|text|内容|N||
|`type`|tinyint(4)|类型 1公告2公约3通知|N|1|
|`status`|tinyint(4)|状态 1已发布0已下架|N|1|
|`pinned`|tinyint(4)|是否置顶|N|0|
|`is_force`|tinyint(4)|是否强制弹窗|N|0|
|`min_seconds`|int(11)|最低停留秒|N|0|
|`scroll`|tinyint(4)|是否滚动展示|N|1|
|`show_on_publish`|tinyint(4)|发布页展示|N|0|
|`created_by`|bigint(20)|发布人ID|Y||
|`created_at`|datetime|发布时间|N|CURRENT_TIMESTAMP|
|`updated_at`|datetime|更新时间|N|CURRENT_TIMESTAMP|

### `activity_popup`

> 活动弹窗（可绑定优惠券等管理员活动；绑券时有效期跟随券）

|字段|类型|注释|可空|默认|
|:---|---|:---|:---:|---|
|`id`|bigint(20)|ID|N||
|`title`|varchar(100)|弹窗标题|N||
|`content`|varchar(1000)|弹窗内容|Y||
|`image_url`|varchar(500)|弹窗配图(可空)|Y||
|`coupon_template_id`|bigint(20)|关联券模板ID, 0表示无关联活动|Y|0|
|`jump_type`|varchar(20)|跳转类型 coupon/product/announcement/url/none|Y|none|
|`jump_target`|varchar(200)|跳转目标(券/商品/公告ID 或 链接)|Y||
|`valid_start`|datetime|生效开始|Y||
|`valid_end`|datetime|有效期截止; 绑定券时跟随券有效期|Y||
|`status`|tinyint(4)|1展示 0下架|Y|1|
|`created_by`|bigint(20)|创建人ID|Y||
|`created_at`|datetime|创建时间|N|CURRENT_TIMESTAMP|
|`updated_at`|datetime|更新时间|N|CURRENT_TIMESTAMP|

### `suggestion`

> 用户意见建议反馈（管理端查看并回复是否采纳）

|字段|类型|注释|可空|默认|
|:---|---|:---|:---:|---|
|`id`|bigint(20)|ID|N||
|`user_id`|bigint(20)|提交人用户ID|N||
|`content`|varchar(1000)|建议/反馈内容|N||
|`contact`|varchar(50)|联系方式(可空)|Y||
|`status`|tinyint(4)|1待处理 2已采纳 3未采纳|Y|1|
|`reply`|varchar(1000)|管理回复意见|Y||
|`replied_by`|bigint(20)|回复人管理员ID|Y||
|`replied_at`|datetime|回复时间|Y||
|`created_at`|datetime|提交时间|N|CURRENT_TIMESTAMP|
|`updated_at`|datetime|更新时间|N|CURRENT_TIMESTAMP|

### `category`

> 商品分类

|字段|类型|注释|可空|默认|
|:---|---|:---|:---:|---|
|`id`|bigint(20)|ID|N||
|`name`|varchar(50)|分类名|N||
|`parent_id`|bigint(20)|父分类ID|Y|0|
|`level`|tinyint(4)|层级 1一级2二级|Y|1|
|`sort_order`|int(11)|排序|Y|0|
|`icon_url`|varchar(500)|图标|Y||
|`created_at`|datetime|创建时间|Y|CURRENT_TIMESTAMP|

### `conversation`

> 会话/私信记录

|字段|类型|注释|可空|默认|
|:---|---|:---|:---:|---|
|`id`|bigint(20)|ID|N||
|`user1_id`|bigint(20)|用户1ID|N||
|`user2_id`|bigint(20)|用户2ID|N||
|`product_id`|bigint(20)|关联商品ID|Y||
|`last_message`|varchar(500)|最后一条消息|Y||
|`last_message_time`|datetime|最后消息时间|Y||
|`user1_unread`|int(11)|用户1未读数|Y|0|
|`user2_unread`|int(11)|用户2未读数|Y|0|
|`created_at`|datetime|创建时间|Y|CURRENT_TIMESTAMP|
|`updated_at`|datetime|更新时间|Y|CURRENT_TIMESTAMP|

### `coupon_template`

> 优惠券模板（批次）

|字段|类型|注释|可空|默认|
|:---|---|:---|:---:|---|
|`id`|bigint(20)|ID|N||
|`name`|varchar(100)|券名称|N||
|`type`|tinyint(4)|券类型 1满减 2折扣 3余额券(领取/发放即加余额)|N|1|
|`discount_amount`|decimal(10,2)|满减金额|N||
|`min_amount`|decimal(10,2)|使用门槛(订单金额满此额可用)，0无门槛|Y|0|
|`category_id`|bigint(20)|适用分类ID(category.id)，0全部分类通用|Y|0|
|`max_discount_amount`|decimal(10,2)|折扣券减免封顶金额，0不封顶|Y|0|
|`total_count`|int(11)|发行总量|Y|0|
|`claimed_count`|int(11)|已领取数|Y|0|
|`valid_start`|datetime|生效开始|Y||
|`valid_end`|datetime|有效期截止|Y||
|`status`|tinyint(4)|1生效 0停用|Y|1|
|`created_at`|datetime|创建时间|N|CURRENT_TIMESTAMP|
|`updated_at`|datetime|更新时间|Y|CURRENT_TIMESTAMP|

### `favorite`

> 商品收藏

|字段|类型|注释|可空|默认|
|:---|---|:---|:---:|---|
|`id`|bigint(20)|ID|N||
|`user_id`|bigint(20)|用户ID|N||
|`product_id`|bigint(20)|商品ID|N||
|`created_at`|datetime|收藏时间|Y|CURRENT_TIMESTAMP|

### `faq`

> 客服知识库（AI 客服检索源）

|字段|类型|注释|可空|默认|
|:---|---|:---|:---:|---|
|`id`|bigint(20)|ID|N||
|`question`|varchar(200)|标准问|N||
|`answer`|text|答案|N||
|`category`|varchar(50)|分类 交易规则/账号/支付/发货/退款/违规/AI|Y||
|`keywords`|varchar(500)|检索关键词(逗号分隔)|Y||
|`status`|tinyint(4)|1启用 0停用|Y|1|
|`sort_order`|int(11)|排序(小的在前)|Y|0|
|`created_at`|datetime|创建时间|N|CURRENT_TIMESTAMP|
|`updated_at`|datetime|更新时间|Y|CURRENT_TIMESTAMP|

### `message`

> 站内消息

|字段|类型|注释|可空|默认|
|:---|---|:---|:---:|---|
|`id`|bigint(20)|ID|N||
|`conversation_id`|bigint(20)|会话ID|N||
|`sender_id`|bigint(20)|发送者|N||
|`receiver_id`|bigint(20)|接收者|N||
|`content`|text|消息内容|N||
|`message_type`|tinyint(4)|类型 1文字2图片3系统|Y|1|
|`extra`|json|额外数据JSON|Y||
|`is_read`|tinyint(4)|是否已读|Y|0|
|`created_at`|datetime(3)|发送时间|Y|CURRENT_TIMESTAMP(3)|

### `nickname_audit`

> 昵称修改审核记录

|字段|类型|注释|可空|默认|
|:---|---|:---|:---:|---|
|`id`|bigint(20)|ID|N||
|`user_id`|bigint(20)|用户ID|N||
|`old_nickname`|varchar(50)|原昵称|Y||
|`new_nickname`|varchar(50)|新昵称|N||
|`status`|tinyint(4)|状态 0待审核1通过2拒绝|N|0|
|`reason`|varchar(500)|处理说明|Y||
|`handled_by`|bigint(20)|处理人ID|Y||
|`created_at`|datetime|申请时间|N|CURRENT_TIMESTAMP|
|`handled_at`|datetime|处理时间|Y||

### `order`

> 交易订单

|字段|类型|注释|可空|默认|
|:---|---|:---|:---:|---|
|`id`|bigint(20)|ID|N||
|`order_no`|varchar(32)|订单号|N||
|`buyer_id`|bigint(20)|买家ID|N||
|`seller_id`|bigint(20)|卖家ID|N||
|`product_id`|bigint(20)|商品ID|N||
|`product_title`|varchar(200)|商品标题(快照)|N||
|`product_image`|varchar(500)|商品封面(快照)|Y||
|`price`|decimal(10,2)|商品价格|N||
|`freight_amount`|decimal(10,2)|运费|Y|0.00|
|`total_amount`|decimal(10,2)|订单总额|N||
|`address_id`|bigint(20)|地址ID|N||
|`address_snapshot`|json|地址快照JSON|Y||
|`status`|tinyint(4)|状态 0待支付1已支付2已发货3已收货(枚举保留)4已完成5已取消|N|0|
|`payment_method`|varchar(20)|支付方式|Y||
|`escrow`|decimal(10,2)|平台托管金|Y||
|`payment_time`|datetime|支付时间|Y||
|`ship_company`|varchar(50)|快递公司|Y||
|`ship_no`|varchar(50)|快递单号|Y||
|`ship_time`|datetime|发货时间|Y||
|`receive_time`|datetime|收货时间|Y||
|`complete_time`|datetime|完成时间|Y||
|`cancel_time`|datetime|取消时间|Y||
|`cancel_reason`|varchar(500)|取消原因|Y||
|`buyer_rated`|tinyint(4)|买家已评价|Y|0|
|`seller_rated`|tinyint(4)|卖家已评价|Y|0|
|`created_at`|datetime|创建时间|Y|CURRENT_TIMESTAMP|
|`updated_at`|datetime|更新时间|Y|CURRENT_TIMESTAMP|

### `product`

> 商品

|字段|类型|注释|可空|默认|
|:---|---|:---|:---:|---|
|`id`|bigint(20)|ID|N||
|`seller_id`|bigint(20)|卖家ID|N||
|`category_id`|bigint(20)|分类ID|N||
|`title`|varchar(200)|标题|N||
|`description`|text|描述|Y||
|`price`|decimal(10,2)|售价|N||
|`original_price`|decimal(10,2)|原价|Y||
|`condition`|tinyint(4)|成色 1全新2几乎全新3轻微使用4明显使用|N||
|`status`|tinyint(4)|状态 1在售2已预订3已售4已下架5违规下架|Y|1|
|`review_reason`|varchar(500)|违规原因|Y||
|`freight_type`|tinyint(4)|运费类型 1包邮2买家承担|Y|1|
|`freight_amount`|decimal(10,2)|运费|Y|0.00|
|`view_count`|int(11)|浏览量|Y|0|
|`favorite_count`|int(11)|收藏数|Y|0|
|`location`|varchar(100)|所在地|Y||
|`created_at`|datetime|创建时间|Y|CURRENT_TIMESTAMP|
|`updated_at`|datetime|更新时间|Y|CURRENT_TIMESTAMP|

### `product_appeal`

> 卖家整改申诉

|字段|类型|注释|可空|默认|
|:---|---|:---|:---:|---|
|`id`|bigint(20)|ID|N||
|`product_id`|bigint(20)|商品ID|N||
|`seller_id`|bigint(20)|卖家ID|N||
|`appeal_reason`|varchar(1000)|申诉理由|Y||
|`images`|varchar(2000)|图片|Y||
|`status`|tinyint(4)|状态 1待审核2通过3驳回|N|1|
|`appeal_count`|tinyint(4)|申诉次数|N|1|
|`handled_by`|bigint(20)|处理人|Y||
|`reply`|varchar(500)|处理回复|Y||
|`handled_at`|datetime|处理时间|Y||
|`created_at`|datetime|创建时间|N|CURRENT_TIMESTAMP|
|`updated_at`|datetime|更新时间|N|CURRENT_TIMESTAMP|

### `product_comment`

> 商品评论

|字段|类型|注释|可空|默认|
|:---|---|:---|:---:|---|
|`id`|bigint(20) unsigned|ID|N||
|`product_id`|bigint(20)|商品ID|N||
|`user_id`|bigint(20)|用户ID|N||
|`parent_id`|bigint(20)|父评论ID|N|0|
|`content`|varchar(1000)|内容|N||
|`status`|tinyint(4)|状态 1正常0删除|N|1|
|`created_at`|datetime|创建时间|N|CURRENT_TIMESTAMP|

### `product_image`

> 商品图片

|字段|类型|注释|可空|默认|
|:---|---|:---|:---:|---|
|`id`|bigint(20)|ID|N||
|`product_id`|bigint(20)|商品ID|N||
|`url`|varchar(500)|图片地址|N||
|`sort_order`|int(11)|排序|Y|0|
|`is_cover`|tinyint(4)|是否封面 1是0否|Y|0|
|`created_at`|datetime|创建时间|Y|CURRENT_TIMESTAMP|

### `product_intent`

> 购买意向/询价

|字段|类型|注释|可空|默认|
|:---|---|:---|:---:|---|
|`id`|bigint(20) unsigned|ID|N||
|`product_id`|bigint(20)|商品ID|N||
|`seller_id`|bigint(20)|卖家ID|N||
|`buyer_id`|bigint(20)|买家ID|N||
|`message`|varchar(500)|留言|Y||
|`expected_price`|decimal(10,2)|期望价|Y||
|`status`|tinyint(4)|状态 1待回复2已回复3已成交4已关闭|N|1|
|`seller_reply`|varchar(500)|卖家回复|Y||
|`created_at`|datetime|创建时间|N|CURRENT_TIMESTAMP|
|`updated_at`|datetime|更新时间|N|CURRENT_TIMESTAMP|

### `rating`

> 交易评价

|字段|类型|注释|可空|默认|
|:---|---|:---|:---:|---|
|`id`|bigint(20)|ID|N||
|`order_id`|bigint(20)|订单ID|N||
|`rater_id`|bigint(20)|评价人|N||
|`rated_user_id`|bigint(20)|被评价人|N||
|`role`|tinyint(4)|角色 1买家2卖家|N||
|`score`|tinyint(4)|评分 1~5|N||
|`comment`|varchar(500)|评价内容|Y||
|`tags`|json|标签JSON|Y||
|`created_at`|datetime|评价时间|Y|CURRENT_TIMESTAMP|

### `report`

> 举报记录

|字段|类型|注释|可空|默认|
|:---|---|:---|:---:|---|
|`id`|bigint(20)|ID|N||
|`reporter_id`|bigint(20)|举报人|N||
|`product_id`|bigint(20)|商品ID|N||
|`report_type`|tinyint(4)|类型 1违规2虚假3其他|N|1|
|`reason`|varchar(500)|举报原因|Y||
|`images`|varchar(2000)|图片|Y||
|`status`|tinyint(4)|状态 1待处理2已处理3驳回|N|1|
|`handled_by`|bigint(20)|处理人|Y||
|`handle_remark`|varchar(500)|处理备注|Y||
|`handled_at`|datetime|处理时间|Y||
|`created_at`|datetime|创建时间|N|CURRENT_TIMESTAMP|
|`updated_at`|datetime|更新时间|N|CURRENT_TIMESTAMP|

### `sys_config`

> 系统运行配置（后台控制面板可动态调整，运行时经 Redis 缓存读取）

|字段|类型|注释|可空|默认|
|:---|---|:---|:---:|---|
|`id`|bigint(20)|ID|N||
|`config_key`|varchar(100)|配置键|N||
|`config_value`|varchar(500)|配置值|N||
|`remark`|varchar(500)|配置说明|Y||
|`updated_by`|bigint(20)|最后修改人ID|Y||
|`created_at`|datetime|创建时间|N|CURRENT_TIMESTAMP|
|`updated_at`|datetime|更新时间|N|CURRENT_TIMESTAMP|

### `user`

> 用户/账号

|字段|类型|注释|可空|默认|
|:---|---|:---|:---:|---|
|`id`|bigint(20)|用户ID|N||
|`username`|varchar(100)|用户名(登录账号,唯一)|N||
|`password`|varchar(255)|密码(加密存储)|N||
|`phone`|varchar(20)|手机号|Y||
|`email`|varchar(100)|邮箱|Y||
|`openid`|varchar(64)|微信openid|Y||
|`email_verified`|tinyint(4)|邮箱是否验证|Y|0|
|`avatar_url`|varchar(500)|头像地址|Y||
|`nickname`|varchar(50)|昵称|Y||
|`nickname_pending`|varchar(50)|待审核昵称|Y||
|`nickname_status`|tinyint(4)|昵称状态 0正常1审核中|N|0|
|`bio`|text|个人简介|Y||
|`gender`|tinyint(4)|性别 0保密1男2女|Y|0|
|`status`|tinyint(4)|状态 1正常0封禁|Y|1|
|`role`|tinyint(4)|角色 0普通1管理员2审核|Y|0|
|`secondary_pwd`|varchar(255)|二级密码(BCrypt加密)，删除账户等高危操作二次校验|Y||
|`admin_level`|tinyint(4)|管理员等级 0非管理员 1次级·子级管理员 2总管理员admin|N|0|
|`admin_perms`|varchar(500)|管理员权限码(逗号分隔)；admin_level=2 视为全部权限|Y||
|`token_version`|int(11)|令牌版本：改密/封禁/角色权限变更时递增，旧token全部失效|N|0|
|`login_source`|varchar(20)|注册来源 浏览email/wechat/phone|Y|email|
|`reputation_score`|decimal(3,1)|信誉分 0~5|Y|5.0|
|`balance`|decimal(10,2)|账户余额|N|0.00|
|`last_login_at`|datetime|最近登录|Y||
|`created_at`|datetime|注册时间|Y|CURRENT_TIMESTAMP|
|`updated_at`|datetime|更新时间|Y|CURRENT_TIMESTAMP|

### `user_address`

> 收货地址

|字段|类型|注释|可空|默认|
|:---|---|:---|:---:|---|
|`id`|bigint(20)|ID|N||
|`user_id`|bigint(20)|所属用户|N||
|`receiver_name`|varchar(50)|收货人|N||
|`phone`|varchar(20)|收货电话|N||
|`province`|varchar(50)|省|Y||
|`city`|varchar(50)|市|Y||
|`district`|varchar(50)|区县|Y||
|`detail`|varchar(255)|详细地址|N||
|`postal_code`|varchar(10)|邮编|Y||
|`is_default`|tinyint(4)|是否默认地址 1是0否|Y|0|
|`created_at`|datetime|创建时间|Y|CURRENT_TIMESTAMP|
|`updated_at`|datetime|更新时间|Y|CURRENT_TIMESTAMP|

### `user_bank_card`

> 演示银行卡（未接真实支付，仅课程演示；充值/提现均为模拟流程，不发生真实资金划转）

|字段|类型|注释|可空|默认|
|:---|---|:---|:---:|---|
|`id`|bigint(20)|ID|N||
|`user_id`|bigint(20)|持有人用户ID|N||
|`card_holder`|varchar(50)|持卡人姓名|N||
|`card_no`|varchar(30)|演示银行卡号(模拟数据, 非真实卡号)|N||
|`bank_name`|varchar(50)|开户行|Y||
|`is_default`|tinyint(4)|是否默认卡 1是0否|Y|0|
|`created_at`|datetime|创建时间|N|CURRENT_TIMESTAMP|
|`updated_at`|datetime|更新时间|N|CURRENT_TIMESTAMP|

### `user_coupon`

> 用户已领优惠券

|字段|类型|注释|可空|默认|
|:---|---|:---|:---:|---|
|`id`|bigint(20)|ID|N||
|`coupon_id`|bigint(20)|券模板ID(coupon_template.id)|N||
|`user_id`|bigint(20)|持有人|N||
|`status`|tinyint(4)|0未使用 1已使用 2已过期 3已作废 4已锁定(待支付占用)|Y|0|
|`order_id`|bigint(20)|使用后回填订单ID|Y||
|`discount_amount`|decimal(10,2)|本券抵扣金额(快照)|Y|0|
|`receive_time`|datetime|领取时间|N|CURRENT_TIMESTAMP|
|`use_time`|datetime|使用时间|Y||
|`expire_time`|datetime|过期时间|Y||

### `wallet_log`

> 资金流水

|字段|类型|注释|可空|默认|
|:---|---|:---|:---:|---|
|`id`|bigint(20)|ID|N||
|`user_id`|bigint(20)|用户ID|N||
|`type`|varchar(20)|类型 recharge/pay/refund/receive/withdraw/bonus|N||
|`amount`|decimal(10,2)|金额(正收入负支出)|N||
|`balance_before`|decimal(10,2)|变动前余额|N||
|`balance_after`|decimal(10,2)|变动后余额|N||
|`order_id`|bigint(20)|关联订单ID|Y||
|`remark`|varchar(200)|备注|Y||
|`created_at`|datetime|创建时间|N|CURRENT_TIMESTAMP|

