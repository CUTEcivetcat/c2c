# deploy-tools —— 生产部署脚本与使用约束

本目录保存 C2C 项目的**正式部署脚本**，替代此前散落在个人电脑外部的一次性 Python 脚本。
脚本通过 SSH/SFTP 连接现役生产服务器，负责后端 jar、用户端与管理端静态文件的发布及线上只读验证。

> **安全红线**：服务器密码、MySQL 密码、任何真实凭据都只能通过环境变量临时传入。
> **严禁**把密码写进本目录任何文件，严禁提交到 Git，严禁在聊天/截图/日志中泄露。

---

## 1. 现役环境（截至 2026-12-26）

| 项目 | 值 |
|---|---|
| 服务器 | `81.71.118.128`，SSH 端口 `22`，用户 `root`（文档里的旧端口 `221` 已过期） |
| 域名 | `https://icatfish.site/`（用户端）、`https://icatfish.site/admin/`（管理端） |
| 部署根目录 | `/softservice/c2c/` |
| 后端 | systemd 服务 `c2c`，运行 `/softservice/c2c/c2c.jar`，只监听 `127.0.0.1:8080`；健康检查 `/api/v1/actuator/health` |
| 后端日志 | `/softservice/c2c/logs/app.log`；服务日志 `journalctl -u c2c` |
| 外部配置 | `/softservice/c2c/config/application-pro.yml`（**服务器本地文件，不在 Git 仓库**） |
| 用户端 | `/softservice/c2c/frontend/`（Nginx 80 端口直读，更新无需重启） |
| 管理端 | `/softservice/c2c/admin-frontend/`（Nginx `/admin/` 别名，更新无需重启） |
| 数据库 | 本机 MySQL `127.0.0.1:3306`，库 `c2c`，客户端在 `/opt/gm/mysql`（以线上实际路径/配置为准） |

> 注意：`c2c.service` 目前是 `disabled` 状态（可手动 `systemctl start` 并使用，但服务器重启后不会自动拉起）。如希望开机自启，请由有权限的人在服务器执行 `systemctl enable c2c`；本脚本不会修改 systemd 配置。

---

## 2. 依赖与一次性准备

- Python 3.9+
- `paramiko`（推荐用 `uv` 临时注入，无需污染系统 Python）：

```bash
uv run --with paramiko python deploy-tools/deploy.py verify
```

- 发布前必须在本地完成构建：
  - **后端必须使用 JDK 17**（默认 JDK 25 会导致 Lombok 注解处理失败）：
    ```powershell
    $env:JAVA_HOME = "C:\path\to\jdk-17"   # 例如本机的 C:\Users\wm\.jdks\ms-17.0.17
    cd D:\Ide_HOME\IDe_HOME\java\c2c
    mvn -o -q package -DskipTests
    ```
  - 用户端：`cd frontend && npm run build`
  - 管理端：`cd admin-frontend && npm run build`

- 产物路径（默认值，可用 `--jar` / `--dist` 覆盖）：
  - `target/c2c-monolith.jar`
  - `frontend/dist`
  - `admin-frontend/dist`

---

## 3. 凭据传入方式（禁止落盘）

服务器 SSH 密码只从环境变量 `C2C_SSH_PASSWORD` 读取。脚本检测不到该变量会直接退出，**不提供明文密码回退**。

PowerShell（推荐）：

```powershell
$env:C2C_SSH_PASSWORD = Read-Host "服务器 root 密码"
cd D:\Ide_HOME\IDe_HOME\java\c2c
uv run --with paramiko python deploy-tools/deploy.py verify
Remove-Item Env:C2C_SSH_PASSWORD
```

Bash / Git Bash（`read -s` 不回显、不进入命令历史）：

```bash
read -rsp "服务器 root 密码: " C2C_SSH_PASSWORD; echo
export C2C_SSH_PASSWORD
uv run --with paramiko python deploy-tools/deploy.py verify
unset C2C_SSH_PASSWORD
```

可选环境变量（默认值已对准现役环境，一般无需设置）：

| 变量 | 默认值 | 说明 |
|---|---|---|
| `C2C_SSH_HOST` | `81.71.118.128` | 服务器地址 |
| `C2C_SSH_PORT` | `22` | SSH 端口 |
| `C2C_SSH_USER` | `root` | SSH 用户 |
| `C2C_SSH_PASSWORD` | 无（必填） | SSH 密码 |
| `C2C_MYSQL_PASSWORD` | 不设置 | 执行 `sql` 子命令时默认从服务器本地 `application-pro.yml` 读取；仅在特殊情况下用此变量覆盖 |

> 不要把 `C2C_SSH_PASSWORD` 写进 `.env`、脚本、快捷方式、Git 配置或任何仓库文件；
> 不要执行 `echo $C2C_SSH_PASSWORD`；使用完立即删除环境变量。

---

## 4. 常用命令

以下命令均在项目根目录执行（先按第 3 节设置好 `C2C_SSH_PASSWORD`）：

```bash
# ① 只读验证线上状态（建议每次发版前后都跑）
uv run --with paramiko python deploy-tools/deploy.py verify

# ② 后端发布：清理游离旧进程 → 备份旧 jar → 上传并校验 SHA-256 → 替换 → 重启 c2c → 等健康检查与端口归属
uv run --with paramiko python deploy-tools/deploy.py backend

# ③ 用户端发布：备份目录 → 覆盖上传 frontend/dist → chown www:www → 检查页面 200
uv run --with paramiko python deploy-tools/deploy.py frontend

# ④ 管理端发布：上传到临时目录 → 切换目录（保留旧目录备份）→ 检查 /admin/ 200
uv run --with paramiko python deploy-tools/deploy.py admin

# ⑤ 一键发布三端并验证
uv run --with paramiko python deploy-tools/deploy.py all

# ⑥ 执行已审核的增量 SQL（必须人工确认加 --yes）
uv run --with paramiko python deploy-tools/deploy.py sql sql/sqlgx/2026-12-26_1300.sql --yes
```

### 各命令行为说明

- **backend**
  - 若发现 8080 被**不是** systemd 主进程的 `c2c.jar` 占用，会先停止该游离进程再重启（2026-12-26 曾因旧手动进程占住 8080，导致新进程反复 `Port 8080 already in use`，而旧脚本的健康检查误判成功）。
  - 若 8080 被其它程序占用，脚本报错中止，不会盲目杀进程。
  - 上传完成后比对远端与本地 SHA-256，不一致直接中止，不替换线上 jar。
  - 重启后最多等待 90 秒，必须同时满足：`systemctl is-active c2c == active`、健康接口返回 200、8080 监听 PID 等于 systemd 的 `MainPID`。失败时打印 `journalctl` 与 `app.log` 末尾并给出回滚命令。
- **frontend**
  - 先 `cp -a` 备份整个 `/softservice/c2c/frontend` 为 `frontend-backup-<时间戳>`，再增量覆盖上传；不删除服务器上原有的 `.well-known`、`.user.ini` 等文件。
  - `.user.ini` 受宝塔保护，`chown` 可能报 `Operation not permitted`，脚本会提示并继续。
- **admin**
  - 上传到 `admin-frontend.new`，成功后把旧目录改名为 `admin-frontend-backup-<时间戳>`，再把新目录切换过去；上传失败不影响线上旧版本。切换失败会自动尝试恢复。
- **sql**
  - 强制要求 `--yes`；数据库密码优先取 `C2C_MYSQL_PASSWORD`，否则从服务器本地 `application-pro.yml` 解析，写入权限 `600` 的临时 `/root/.c2c-deploy-mysql.cnf`，执行结束（含异常）在 `finally` 中删除临时 cnf 与上传的 SQL。
  - 不会自动备份全库；**执行前请自行确认脚本已审核、幂等，必要时先 `mysqldump` 备份相关表**（例如 2026-12-26 的迁移已先把 `banner` 表备份到服务器 `/softservice/c2c/banner_backup_20261226.sql`）。
- **verify**
  - 只读检查：systemd 状态、健康接口、8080 归属、用户端首页/商品页、管理端 `/admin/`。

---

## 5. 约束与注意事项

1. **授权范围**：本脚本仅可用于本项目已授权的生产服务器 `81.71.118.128`。不要把 `C2C_SSH_HOST` 指向未授权主机，不要在共享电脑上保持密码环境变量。
2. **凭据安全**：
   - 本目录及整个 Git 仓库不得出现任何明文密码、私钥、`config/*.yml` 真实配置、数据库导出。
   - 提交前自查：`git diff --cached`、`git status`，确认没有 `.env`、`config/`、日志、备份文件；不要提交 `deploy/docs/`（已被 `.gitignore` 忽略，内含真实环境说明）。
   - 不要把个人外部脚本目录（如旧的一次性脚本目录）里的内容复制进仓库。
3. **构建要求**：后端必须 JDK 17；前端变更必须重新 `npm run build`，脚本只上传 `dist`，不会替你构建。`target/`、`dist/` 已被 `.gitignore` 忽略，属于本地产物，绝不提交。
4. **发布前检查**：
   - 本地单测/构建通过（后端至少编译通过；前端 `eslint` 0 error）。
   - 确认当前 Git 提交与要发布的代码一致。
   - SQL 增量必须人工审核；含 `DROP`/`TRUNCATE`/`DELETE` 的脚本先备份相关表。
5. **影响窗口**：`backend` 会重启 `c2c` 服务，通常有数秒到二十秒不可用，请避开业务高峰；`frontend`/`admin` 不重启后端，其中 `admin` 目录切换有极短瞬断。
6. **禁止手工改线上关键文件**：不要删除 `/softservice/c2c/config/`、`uploads/`、`logs/`、`frontend/.well-known/`、`frontend/.user.ini`；需要改配置/服务单元时先备份并记录。
7. **回滚方式**（把 `<时间戳>` 换成发布输出里的实际值）：
   ```bash
   # 后端
   cp -a /softservice/c2c/c2c.jar.bak.<时间戳> /softservice/c2c/c2c.jar
   systemctl restart c2c
   # 用户端（连同旧 assets）
   rm -rf /softservice/c2c/frontend && cp -a /softservice/c2c/frontend-backup-<时间戳> /softservice/c2c/frontend
   chown -R www:www /softservice/c2c/frontend
   # 管理端
   mv /softservice/c2c/admin-frontend /softservice/c2c/admin-frontend.failed
   mv /softservice/c2c/admin-frontend-backup-<时间戳> /softservice/c2c/admin-frontend
   ```
   回滚后执行 `deploy.py verify` 确认。
8. **服务器历史发布遗留物**：`/softservice/c2c/` 下会累积 `*.bak.*`、`frontend-backup-*`、`admin-frontend-backup-*` 和旧 SQL 备份，请定期人工清理，保留最近若干份即可，勿在脚本里自动全删。
9. **主机密钥**：脚本通过 Paramiko 首次连接自动接受主机密钥；生产环境建议后续把服务器公钥指纹固定到 `~/.ssh/known_hosts` 或改密钥登录，避免中间人风险。
10. **旧文档提醒**：`deploy/docs/` 中 `01/02/03` 描述的旧机器（SSH 221、旧博客、JDK 8 等）已下线，勿照搬；现役说明以 `deploy/docs/07-2026-11公网机部署手册.md` 为准。
