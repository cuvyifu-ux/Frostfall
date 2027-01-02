# 霜落反馈接收端（Cloudflare Worker）

应用内的「问题反馈」把文字和截图 POST 到这里，不经过任何邮件服务或第三方表单。
维护者用带口令的网页查看反馈，全部在 Cloudflare 免费额度内。

## 部署（网页操作，不需要命令行）

1. 打开 Cloudflare Dashboard → **Workers & Pages** → Create → **Worker**，命名 `frostfall-feedback`。
2. 进入 **Storage & Databases → KV** → Create namespace，命名 `frostfall_feedback`，记下 Namespace ID。
3. 回到 Worker → **Settings → Bindings** → Add → **KV Namespace**：
   - Variable name 填 `FEEDBACK`
   - 选择刚建的命名空间
4. Worker → **Settings → Variables and Secrets** → Add → **Secret**：
   - Name 填 `ADMIN_TOKEN`
   - Value 填一串长随机字符串（例如 40 位），只自己保存
5. 编辑 Worker 代码：把 `src/index.js` 全部内容粘贴进去，Deploy。
6. 记下分配的地址，形如 `https://frostfall-feedback.<你的子域>.workers.dev`。
7. 自检：
   - `https://<地址>/health` 应返回 `{"ok":true,...}`
   - `https://<地址>/admin?token=<ADMIN_TOKEN>` 打开反馈列表

## 命令行部署（可选）

```bash
cd worker
npm install -g wrangler
wrangler login
wrangler kv namespace create frostfall_feedback   # 把返回的 id 填进 wrangler.toml
wrangler secret put ADMIN_TOKEN                  # 输入口令
wrangler deploy
```

## 接到 APK 上

把 Worker 地址写进仓库根目录的 `feedback.json`（并同步 `docs/feedback.json`）：

```json
{ "endpoint": "https://frostfall-feedback.<你的子域>.workers.dev" }
```

提交推送到 `main` 后，客户端下次打开反馈弹窗会自行读取该配置，不需要重新打包。
地址留空表示通道未启用，应用会提示稍后再试。

## 接口

- `POST /api/feedback`
  - `multipart/form-data`：字段 `message`、`contact`（可选）、`feedback_id`、`version`、`system`，截图放在 `attachments[]`
  - 或 `application/json`：`{ message, contact, feedback_id, version, system, images: [{ name, type, data(base64) }] }`
  - 限制：文字 ≥5 字且 ≤8000 字；最多 6 张、单张 ≤4MB、合计 ≤12MB
- `GET /admin?token=` 反馈列表
- `GET /admin/image?id=&i=&token=` 单张截图
- `GET /health` 健康检查

记录在 KV 里保留 180 天（`expirationTtl`）。
