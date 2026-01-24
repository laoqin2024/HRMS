# HRMS Core V2.5 架构复盘

## 背景

### 为什么从随机 token → JWT + Refresh Token

**V2.4 之前的问题**：
- 随机 token 存储在内存，服务重启失效
- Token 无法携带用户信息，每次请求需查询数据库
- Token 无过期机制，安全性较低

**V2.4 引入 JWT**：
- JWT 自包含用户信息（userId、username、roleCode），减少数据库查询
- JWT 支持过期时间校验，提升安全性
- JWT 无状态，支持分布式部署

**V2.5 引入 Refresh Token**：
- Access Token 过期后，用户无需重新登录
- Refresh Token 独立管理，支持轮换机制，降低泄漏风险
- 提升用户体验（无感续期）

---

## 现状架构

### Access Token（JWT）
- **格式**：JWT（HS256 算法）
- **内容**：userId、username、roleCode、过期时间
- **存储**：前端 `localStorage.token`
- **使用**：每次请求携带 `Authorization: Bearer <accessToken>`
- **过期**：由后端 `jwt.expireSeconds` 配置（默认 3600 秒）

### Refresh Token
- **格式**：随机字符串（UUID + SecureRandom）
- **存储**：后端内存（`ConcurrentHashMap`），前端 `localStorage.refreshToken`
- **使用**：仅用于调用 `/auth/refresh` 接口换取新 accessToken
- **过期**：由后端 `refresh.expireSeconds` 配置（默认 7 天）
- **轮换**：每次 refresh 成功后，旧 refreshToken 立即失效，返回新 refreshToken

### 前端自动刷新机制
- **触发条件**：业务请求返回 401（accessToken 过期）
- **并发控制**：`isRefreshing` 标志，确保同时只进行一次 refresh
- **请求队列**：多个请求同时 401 时，后续请求进入队列等待
- **请求重放**：refresh 成功后，自动更新原请求的 `Authorization` 头并重放
- **防死循环**：同一请求只重试一次（`_retry` 标志）

### 工程化收口
- **authClient.js**：独立模块，负责 token 存取、refresh 逻辑、认证清理
- **request.js**：仅保留拦截器逻辑，调用 `authClient` 处理 refresh
- **职责分离**：认证逻辑与请求逻辑分离，代码更清晰

---

## 关键设计决策

### 1. Refresh Token Rotation（轮换机制）
**决策**：每次 refresh 成功后，旧 refreshToken 立即失效，返回新 refreshToken。

**原因**：
- 降低 refreshToken 泄漏风险（即使泄漏，也只能使用一次）
- 符合 OAuth 2.0 最佳实践

**实现**：`RefreshTokenServiceImpl.revoke()` 在生成新 refreshToken 前，先撤销旧 refreshToken。

---

### 2. 单飞 Refresh（并发锁）
**决策**：多个请求同时 401 时，只触发一次 refresh，其他请求进入队列等待。

**原因**：
- 避免重复 refresh 请求，减少后端压力
- 确保所有等待请求使用同一个新 accessToken

**实现**：`isRefreshing` 标志 + `refreshSubscribers` 队列，refresh 成功后统一通知所有等待者。

---

### 3. 队列重放机制
**决策**：等待 refresh 的请求在成功后自动重放，用户无感。

**原因**：
- 提升用户体验（无需手动重试）
- 保证业务请求最终成功

**实现**：`subscribeTokenRefresh()` 订阅机制，refresh 成功后调用回调函数，更新原请求的 `Authorization` 头并重放。

---

### 4. Token 字段兼容（token = accessToken）
**决策**：登录接口同时返回 `accessToken` 和 `token`（`token = accessToken`）。

**原因**：
- 保持 V2.4 前端代码无需修改
- 向后兼容，降低升级成本

**实现**：`LoginResponse` 同时设置 `accessToken` 和 `token` 字段。

---

### 5. refreshAxios 独立实例
**决策**：使用独立的 `refreshAxios` 实例调用 `/auth/refresh`，而非使用 `request` 实例。

**原因**：
- 避免循环依赖（`request` 依赖 `authClient`，`authClient` 不能依赖 `request`）
- 避免 refresh 请求被拦截器再次处理

**实现**：`authClient.js` 中创建独立的 `axios.create()` 实例，配置相同的 `baseURL` 和 `timeout`。

---

### 6. 防死循环机制（_retry 标志）
**决策**：同一请求只重试一次，避免无限循环。

**原因**：
- 防止 refresh 失败后，原请求再次触发 refresh，形成死循环
- 保证系统稳定性

**实现**：`originalRequest._retry` 标志，重试前设置，重试时检查。

---

### 7. 工程化抽离（authClient.js）
**决策**：将 refresh 逻辑从 `request.js` 抽离到独立的 `authClient.js` 模块。

**原因**：
- 职责分离：认证逻辑与请求逻辑分离
- 代码复用：其他模块也可使用 `authClient` 的功能
- 代码清晰：`request.js` 代码体量减少，逻辑更清晰

**实现**：`authClient.js` 提供 `getAccessToken()`、`getValidAccessToken()`、`clearAuth()` 等函数，`request.js` 仅调用这些函数。

---

## 风险与限制

### 1. Refresh Token 内存存储重启失效
**风险**：服务重启后，所有 refreshToken 失效，用户需重新登录。

**影响**：
- 用户体验：服务重启后需重新登录
- 生产环境：不适合频繁重启的场景

**缓解措施**：
- 当前阶段：接受此限制，保持系统简单
- 未来方向：V2.6 引入 Redis 或数据库持久化

---

### 2. 多实例部署一致性
**风险**：refreshToken 存储在单实例内存中，多实例部署时无法共享。

**影响**：
- 用户登录在实例 A，refresh 请求可能路由到实例 B，导致 refresh 失败
- 不适合多实例部署场景

**缓解措施**：
- 当前阶段：单实例部署，或使用会话粘性（Session Affinity）
- 未来方向：V2.6 引入 Redis 集中存储

---

### 3. XSS 风险（localStorage）
**风险**：refreshToken 存储在 `localStorage`，存在 XSS 攻击风险。

**影响**：
- 恶意脚本可读取 `localStorage.refreshToken`，获取 refreshToken
- 攻击者可利用 refreshToken 获取新的 accessToken

**缓解措施**：
- 当前阶段：依赖前端 XSS 防护（输入验证、CSP 等）
- 未来方向：V2.6 改为 HttpOnly Cookie 存储 refreshToken

---

### 4. Token 撤销机制缺失
**风险**：无法主动撤销 refreshToken（如用户登出、密码修改）。

**影响**：
- 用户登出后，refreshToken 仍可使用（直到过期）
- 密码修改后，旧 refreshToken 仍可使用

**缓解措施**：
- 当前阶段：依赖 refreshToken 过期时间（7 天）
- 未来方向：V2.6 引入 Token 黑名单或撤销机制

---

## 演进路线

### V2.6：安全收口与持久化

#### 1. Refresh Token 持久化
- **目标**：支持多实例部署，服务重启不失效
- **方案**：引入 Redis 或数据库存储 refreshToken
- **实现**：`RefreshTokenService` 改为从 Redis/DB 读取和写入

#### 2. Cookie 存储
- **目标**：降低 XSS 风险
- **方案**：refreshToken 改为 HttpOnly Cookie 存储
- **实现**：后端设置 HttpOnly Cookie，前端不再读取 `localStorage.refreshToken`

#### 3. Token 撤销机制
- **目标**：支持主动撤销 refreshToken
- **方案**：引入 Token 黑名单或撤销列表
- **实现**：用户登出/密码修改时，将 refreshToken 加入黑名单

#### 4. 审计日志（可选）
- **目标**：记录所有认证相关操作
- **方案**：记录 login、refresh、logout 等操作日志
- **实现**：新增审计日志表，记录操作时间、用户、IP 等信息

---

### V3：权限产品化（可选）

#### 1. 动态权限配置
- **目标**：权限规则从数据库读取，支持动态配置
- **方案**：新增权限配置表，支持角色-权限映射配置

#### 2. 细粒度权限
- **目标**：支持更细粒度的权限控制（如部门级、数据级权限）
- **方案**：扩展权限模型，支持数据权限规则

#### 3. 风控与审计
- **目标**：支持权限操作审计和风控
- **方案**：记录所有权限相关操作，支持异常行为检测

---

## 总结

V2.5 在 V2.4 JWT 基础上，引入了 Refresh Token 机制，实现了无感续期和轮换机制，提升了用户体验和安全性。同时，通过工程化抽离 `authClient.js`，使代码结构更清晰、职责更单一。

当前架构在单实例部署场景下表现良好，但在多实例部署、持久化、安全收口等方面仍有改进空间。V2.6 将重点解决这些问题，进一步提升系统的可靠性和安全性。
