# HRMS Core V2.5 验收清单

## 版本信息
- **版本号**：V2.5
- **验收日期**：2026-01-17
- **验收人**：qinyilin

## 功能验收项

### A. 登录与Token落库
- [ ] 登录成功返回字段兼容：`data.token` 等于 `data.accessToken`
- [ ] `localStorage.token` 写入正确（值为 accessToken）
- [ ] `localStorage.refreshToken` 写入正确（值为 refreshToken）

### B. Refresh Token 接口验收（Postman）
- [ ] login 接口返回 `refreshToken=R1`
- [ ] refresh 接口使用 R1 → 返回 200，响应包含新的 `refreshToken=R2`
- [ ] 再次使用旧 R1 调用 refresh → 返回 401（rotation 生效）
- [ ] 使用新 R2 调用 refresh → 返回 200，响应包含新的 `refreshToken=R3`

### C. 前端无感续期（浏览器）
- [ ] accessToken 过期后业务请求返回 401
- [ ] 自动触发 refresh 请求（Network 可见）
- [ ] 原请求自动重放并成功返回（用户无感）
- [ ] Network 中 refresh 请求只出现一次（无重复刷新）

### D. 并发续期
- [ ] 同时打开多个页面标签，同时触发业务请求
- [ ] 多个请求同时返回 401
- [ ] Network 中 refresh 请求只出现一次
- [ ] 所有等待的请求在 refresh 成功后自动重放并成功返回

### E. 失败策略
- [ ] refreshToken 缺失时，401 直接登出并跳转 `/login`
- [ ] refreshToken 无效/过期时，refresh 返回 401，前端清理并跳转 `/login`
- [ ] 防死循环：同一请求只重试一次（`_retry` 标志生效）
- [ ] login/refresh 接口本身返回 401 时，直接登出（不触发 refresh）

### F. 工程化收口
- [ ] `frontend/src/utils/authClient.js` 文件存在
- [ ] `authClient.js` 职责单一：仅负责 token 存取、refresh 逻辑、认证清理
- [ ] `request.js` 不再包含复杂 refresh 逻辑（仅拦截器 + 调用 `authClient`）
- [ ] `Login.vue` 使用 `setAuthFromLoginResponse()` 统一保存 token/refreshToken
- [ ] 未改动任何业务页面（employee/department/position/user）

### G. 安全基线（最小）
- [ ] refreshToken rotation 已生效（旧 token 立即失效）
- [ ] 前端不打印 token/refreshToken 到 console（默认无日志）

## 验收结论

- [ ] **通过**
- [ ] **不通过**（需说明原因）

## 验收签名

- **验收人**：qinyilin
- **完成日期**：2026-01-17
