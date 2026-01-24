# HRMS Core V2.4 发布说明

## 版本信息
- **版本号**：V2.4
- **发布日期**：2026-01-17
- **版本定位**：登录态工程化（JWT）

## 核心更新内容

### JWT 基础能力（V2.4-1）
- **引入 JWT 工具类**
  - 新增 `JwtUtil` 工具类，提供 JWT 生成、解析、校验能力
  - 使用 `jjwt` 0.12.x 版本（HS256 签名算法）
  - 支持配置化 secret 和过期时间（`jwt.secret`、`jwt.expireSeconds`）
  - JWT 包含用户信息：`userId`、`username`、`roleCode`
  - 支持自动处理 Bearer 前缀
  - 提供完整的单元测试验证功能

### 登录接口切换 JWT（V2.4-2）
- **登录接口返回 JWT**
  - `/api/auth/login` 接口返回 JWT token 替代随机字符串 token
  - 保持原有响应结构（`data.token`），前端无需修改
  - JWT 自包含用户身份和角色信息，减少数据库查询

### 鉴权链路切换 JWT（V2.4-3）
- **拦截器统一 JWT 校验**
  - `AuthInterceptor` 从 `TokenUtil` 切换为 `JwtUtil`
  - 从 `Authorization: Bearer <JWT>` 请求头读取 token
  - 使用 `JwtUtil.validateToken()` 校验 token 有效性和过期时间
  - 从 JWT claims 中提取 `userId` 和 `roleCode`
  - 优先使用 JWT 中的角色信息，缺失时回退到数据库查询（兼容性处理）

### 稳定性与边界（V2.4-4）
- **登录接口白名单**
  - `/api/auth/login` 接口加入拦截器白名单，允许匿名访问
  - OPTIONS 预检请求自动放行，支持跨域请求
  - `/error` 路径加入白名单，避免错误页面被拦截
- **错误处理完善**
  - 无 token / 伪造 token / 过期 token → 返回 401（未授权）
  - USER 用户访问写操作接口 → 返回 403（无权限）
  - 前端 401 响应自动清除 token 并跳转登录页
  - 切换账号时无状态残留，token 完全隔离

## 技术说明

### JWT 实现细节
- **签名算法**：HS256（HMAC-SHA256）
- **密钥管理**：`jwt.secret` 由配置文件提供（开发环境默认值，生产环境需使用环境变量）
- **过期时间**：默认 7200 秒（2 小时），可通过 `jwt.expireSeconds` 配置
- **Claims 结构**：
  - `userId`：用户 ID（Long）
  - `username`：用户名（String）
  - `roleCode`：角色代码（String，如 ADMIN/USER）
  - `iat`：签发时间
  - `exp`：过期时间

### 兼容性处理
- **TokenUtil 保留**：`TokenUtil` 类保留但不再用于主鉴权链路，确保向后兼容
- **Bearer 前缀兼容**：`JwtUtil` 自动处理 "Bearer " 前缀，支持直接传入或带前缀的 token
- **角色信息回退**：如果 JWT 中缺少 `roleCode`，自动从数据库查询用户角色（兼容性处理）

## 兼容性说明

### 完全兼容 V2.3
- 所有 V2.3 功能保持不变
- 权限控制逻辑无变更
- 前端接口与存储 key 不变（仍使用 `localStorage.token`）
- 数据库结构无变更

### 前端升级平滑
- 登录接口响应结构保持不变（`data.token`）
- 前端无需修改即可使用 JWT
- 请求头格式保持不变（`Authorization: Bearer <token>`）
- 401/403 错误处理逻辑保持不变

### 后端接口无变更
- 所有业务 API 接口保持 V2.3 版本不变
- 请求/响应格式无变更
- 权限校验逻辑保持一致（ADMIN/USER 角色判断）

## 已知限制

### 当前未实现功能
- **Refresh Token**：当前未实现 Refresh Token 机制，token 过期后需重新登录
- **多端登录控制**：当前不支持同一账号多端登录控制（踢出其他设备）
- **权限表动态配置**：当前权限规则仍在代码中定义，不支持运行时配置
- **Token 黑名单**：当前不支持 token 主动失效（如登出后 token 仍有效直到过期）

### 技术债务
- **Secret 管理**：开发环境使用硬编码 secret，生产环境需使用环境变量或配置中心
- **Token 存储**：当前 token 存储在 localStorage，未考虑 XSS 攻击风险（后续版本可考虑 httpOnly cookie）
- **Token 刷新**：当前未实现自动刷新机制，用户体验可能受影响（token 过期需重新登录）

## 升级建议

### 从 V2.3 升级到 V2.4
1. **后端升级**：
   - 确保 `jwt.secret` 配置已设置（生产环境使用环境变量）
   - 建议清除旧的随机 token（如果存在 token 映射表）
2. **前端升级**：
   - 无需修改代码，自动兼容 JWT
   - 建议清除浏览器缓存后重新登录
3. **生产环境部署**：
   - **必须**使用环境变量或配置中心管理 `jwt.secret`
   - 建议设置合理的 `jwt.expireSeconds`（根据业务需求）
   - 建议监控 token 过期导致的 401 错误率

### 后续版本规划
- V2.5：考虑实现 Refresh Token 机制
- V2.6：考虑实现多端登录控制
- V2.7：考虑实现细粒度权限配置
- V2.8：考虑实现 Token 黑名单机制
