# HRMS Core V2.4 验收清单

## 版本信息
- **版本号**：V2.4
- **验收日期**：2026-01-17
- **验收人**：qinyilin

## 功能验收项

### JWT 基础能力（V2.4-1）
- [x] jjwt 引入完成
- [x] JwtUtil 支持生成/解析/校验
- [x] HS256 secret ≥ 32 bytes

### 登录接口切换 JWT（V2.4-2）
- [x] /api/auth/login 返回 JWT
- [x] 返回结构保持兼容（data.token）
- [x] 前端无需修改即可登录

### 鉴权链路切换 JWT（V2.4-3）
- [x] 拦截器基于 JWT 校验
- [x] Bearer 前缀兼容
- [x] userId / roleCode 来自 JWT

### 稳定性与边界（V2.4-4）
- [x] login 接口白名单放行
- [x] OPTIONS 预检请求放行
- [x] 无 token / 伪造 token / 过期 token → 401
- [x] USER 写操作 → 403
- [x] 前端 401 自动登出
- [x] 切换账号无状态残留

## 验收结论

- [x] **通过**

## 验收签名

- **验收人**：qinyilin
- **完成日期**：2026-01-17
