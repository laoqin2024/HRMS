# HRMS Core V2.0 发布说明

**版本号：** V2.0  
**发布日期：** 2026-01-17

---

## 核心能力

### 1. 登录认证
- 用户登录接口：`POST /api/auth/login`
- 支持用户名密码登录
- 登录成功后返回 token 和用户信息（包含角色列表）
- 登录失败场景处理：用户名不存在、密码错误、用户被禁用

### 2. Token 鉴权
- 前端统一使用 `localStorage` 存储 token，键名：`token`
- 请求头自动注入：`Authorization: Bearer <token>`
- 401 未授权自动处理：清除 token，跳转登录页
- 路由守卫：无 token 时自动跳转登录页

### 3. 角色授权（ADMIN/USER）
- **读操作（GET）**：ADMIN 和 USER 都可访问
- **写操作（POST/PUT/DELETE）**：仅 ADMIN 可访问
- 无权限返回 403，错误信息：`FORBIDDEN`

---

## Token 说明

**当前实现：**
- Token 类型：随机字符串 token（非 JWT）
- 存储方式：后端内存 Map（`TokenUtil`）
- 前端存储：`localStorage.getItem('token')`
- 请求头格式：`Authorization: Bearer <token>`

**注意事项：**
- 当前 token 为服务端内存存储，服务重启后 token 失效
- 如需 JWT 实现，需要添加 JWT 依赖并修改后端 token 生成/解析逻辑

---

## 兼容性

- **对 V1.1 业务接口完全兼容**：所有业务 CRUD 接口（Department、Position、Employee、User）保持不变
- 前端业务页面功能不变，仅增加登录鉴权流程
- 数据库结构向后兼容，新增 `sys_role` 和 `sys_user_role` 表

---

## 数据库变更

- 新增表：`sys_role`（角色表）
- 新增表：`sys_user_role`（用户角色关联表）
- 执行脚本：`backend/src/main/resources/db/migration_v2_0_auth.sql`

---

## 技术实现

### 后端
- 认证拦截器：`AuthInterceptor`（统一处理 token 校验和角色鉴权）
- Token 工具：`TokenUtil`（内存存储 token）
- 认证上下文：`AuthContext`（ThreadLocal 存储当前用户信息）

### 前端
- 请求拦截器：自动注入 token 到请求头
- 响应拦截器：统一处理 401 错误
- 路由守卫：无 token 时跳转登录页

---

## 验收清单

详细验收清单请参考：`CHECKLIST_V2.0.md`

---

**发布人：** qinyilin  
**发布日期：** 2026-01-17
