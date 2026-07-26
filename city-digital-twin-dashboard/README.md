# 城市数字孪生 · 管理员端

Vue 3 + Element Plus + Cesium 管理驾驶舱。

## 开发

```bash
npm install
npm run dev
```

- 默认端口：**3001**（避免与 H5 公众端 3000 冲突）
- API 代理：`/api` → `http://localhost:8080`

## 管理员登录

1. 启动后端 `city-digital-twin`（端口 8080，会自动创建预设管理员）
2. 打开 http://localhost:3001/login

**默认账号（首次启动自动写入数据库）：**

| 账号 | 密码 |
|------|------|
| `admin` | `admin123` |

接口：`POST /api/admin/auth/login`（仅 `role=admin` 可登录）

如需额外管理员，可在 `application.yml` 的 `app.admin.accounts` 中配置，或执行：

```sql
UPDATE users SET role = 'admin' WHERE username = '某已有账号';
```

## 与用户端（H5）对齐说明

- 请求层与 H5 一致：直接解析 JSON 响应，Bearer Token
- 管理接口统一前缀：`/api/admin/*`
- 反馈工单状态：`open` / `reviewed` / `closed`（与公众端一致）

## 后续（P1）

- 驾驶舱指标、地图接 `/api/admin/vitality`、`buildings`、`roads`
- 方案推演接 `/api/admin/simulation`
