# HRMS Core V2.5 发布说明

## 版本信息
- **版本号**：V2.5
- **发布日期**：2026-01-17
- **版本类型**：技术深化

## 更新内容

### V2.5-1：后端 Refresh Token 基础能力
- 新增 `RefreshTokenService` 接口及内存实现
- 登录接口返回 `accessToken`（JWT）和 `refreshToken`（随机字符串）
- 保留 `token` 字段兼容性（`token = accessToken`）
- 新增 `POST /api/auth/refresh` 接口，支持 refreshToken 换取新 accessToken
- 配置文件中新增 `jwt.expireSeconds` 和 `refresh.expireSeconds`

### V2.5-1.1：Refresh Token Rotation
- 实现 refreshToken 轮换机制：refresh 成功后旧 refreshToken 立即失效
- 每次 refresh 返回新的 refreshToken，旧 refreshToken 无法再次使用
- 降低 refreshToken 泄漏风险

### V2.5-2：前端自动刷新 Access Token
- axios 响应拦截器自动处理 401 错误
- 自动调用 `/auth/refresh` 刷新 accessToken
- 实现并发锁机制：多个请求同时 401 时，只触发一次 refresh
- 实现请求队列：等待 refresh 的请求在成功后自动重放
- 实现防死循环：同一请求只重试一次（`_retry` 标志）

### V2.5-3：Auth 状态机封装 / 工程化收口
- 新增 `frontend/src/utils/authClient.js` 独立模块
- 抽离 token 存取、refresh 并发控制、队列管理逻辑
- `request.js` 代码体量减少（从 173 行减少到 102 行）
- `Login.vue` 统一使用 `setAuthFromLoginResponse()` 保存认证信息

## 技术说明

### Refresh Token 存储方式
- **当前实现**：内存存储（`RefreshTokenServiceImpl` 使用 `ConcurrentHashMap`）
- **未引入 Redis**：保持系统简单，避免外部依赖
- **限制**：服务重启后 refreshToken 失效，需重新登录

### Token 兼容性
- 登录接口同时返回 `accessToken` 和 `token`（`token = accessToken`）
- 前端优先使用 `accessToken`，兼容旧代码读取 `token`
- 保持 V2.4 前端代码无需修改即可使用

### 前端自动刷新机制
- 使用独立的 `refreshAxios` 实例避免循环依赖
- 并发控制：`isRefreshing` 标志 + `refreshSubscribers` 队列
- 请求重放：refresh 成功后自动更新原请求的 `Authorization` 头并重放

## 兼容性

### 向后兼容
- V2.4 前端代码无需修改（`token` 字段保留）
- 后端接口保持兼容（登录接口返回结构不变）
- 未修改任何业务页面代码

### 接口兼容
- `/api/auth/login` 返回结构保持不变（新增 `accessToken` 和 `refreshToken` 字段）
- `/api/auth/refresh` 为新增接口，不影响现有功能

## 限制说明

### Refresh Token 存储限制
- **内存存储**：服务重启后 refreshToken 失效，用户需重新登录
- **多实例部署**：refreshToken 存储在单实例内存中，多实例部署时无法共享
- **建议**：生产环境如需持久化，可考虑 Redis 或数据库存储（V2.6 方向）

### 安全限制
- refreshToken 存储在 `localStorage`，存在 XSS 风险
- 建议：生产环境考虑使用 HttpOnly Cookie 存储 refreshToken（V2.6 方向）

## 下一步建议

### V2.6：安全收口与持久化
1. **Refresh Token 持久化**：引入 Redis 或数据库存储，支持多实例部署
2. **Cookie 存储**：refreshToken 改为 HttpOnly Cookie，降低 XSS 风险
3. **Token 撤销机制**：支持主动撤销 refreshToken（如用户登出、密码修改）

### V3：权限产品化（可选）
1. **动态权限配置**：权限规则从数据库读取，支持动态配置
2. **细粒度权限**：支持更细粒度的权限控制（如部门级、数据级权限）
3. **审计日志**：记录所有权限相关操作，支持审计和风控

## 已知问题

无
