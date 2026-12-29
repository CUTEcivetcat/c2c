# 项目约定

## 服务器凭据（仅本地，禁止进入 Git）

- 各服务器的真实 IP、用户名、密码、Token 统一保存在 `deploy/servers/` 目录（已被 `.gitignore` 排除）。
- 生产服务器 81.71.118.128 的明文账号密码表：`deploy/servers/81.71.118.128-accounts.txt`。
- AI 模型服务器 191.124.165.10 的账号与服务信息：`deploy/servers/191.124.165.10-ai.md`。
- 需要 SSH、部署、连接 MySQL/Redis 或调用 AI 接口前，先读取上述对应文件获取凭据；不要要求用户在聊天里重新粘贴密码。
- 禁止把 `deploy/servers/` 中的真实密码、Token 写入代码、脚本、提交信息、仓库模板或在回复中明文输出。
