# HRMS Core V2.0 验收清单

**版本：** V2.0（登录与角色鉴权）  
**验收日期：** 2026-01-17  
**验收人：** qinyilin

---

## 一、环境检查

### 后端环境
- [ ] Java 17 已安装
- [ ] MySQL 8.0+ 已启动
- [ ] 数据库 `hrms_db` 已创建
- [ ] 已执行数据库迁移脚本 `migration_v2_0_auth.sql`
- [ ] 后端服务已启动（端口 8080）

### 前端环境
- [ ] Node.js 已安装
- [ ] 前端依赖已安装（`npm install`）
- [ ] 前端服务已启动（`npm run dev`）

### 数据库数据准备
- [ ] `sys_user` 表中有测试用户（至少 2 个：1 个 ADMIN 角色，1 个 USER 角色）
- [ ] `sys_role` 表中有 ADMIN 和 USER 角色
- [ ] `sys_user_role` 表中有用户角色关联数据

---

## 二、登录接口验收

### 2.1 登录成功场景

**测试步骤：**
1. 打开浏览器，访问前端登录页（`http://localhost:<前端端口>/login`）
2. 输入正确的用户名和密码（ADMIN 角色用户）
3. 点击"登录"按钮

**预期结果：**
- [ ] 前端显示"登录成功"提示
- [ ] 自动跳转到 `/dashboard` 页面
- [ ] 浏览器 localStorage 中存在 `token` 键，值为非空字符串
- [ ] 后端返回数据包含：
  ```json
  {
    "code": 200,
    "message": "操作成功",
    "data": {
      "token": "...",
      "user": {
        "id": 1,
        "username": "admin",
        "roles": [
          {
            "id": 1,
            "code": "ADMIN",
            "name": "管理员"
          }
        ]
      }
    }
  }
  ```

### 2.2 登录失败场景

#### 场景 A：用户名不存在
**测试步骤：**
1. 输入不存在的用户名和任意密码
2. 点击"登录"

**预期结果：**
- [ ] 前端显示"用户名或密码错误"提示
- [ ] 不跳转，停留在登录页
- [ ] localStorage 中无 `token`

#### 场景 B：密码错误
**测试步骤：**
1. 输入正确的用户名，错误的密码
2. 点击"登录"

**预期结果：**
- [ ] 前端显示"用户名或密码错误"提示
- [ ] 不跳转，停留在登录页
- [ ] localStorage 中无 `token`

#### 场景 C：用户被禁用（status=0）
**测试步骤：**
1. 在数据库中设置用户 `status=0`
2. 使用该用户登录

**预期结果：**
- [ ] 前端显示"用户已被禁用"提示
- [ ] 不跳转，停留在登录页
- [ ] localStorage 中无 `token`

#### 场景 D：用户名或密码为空
**测试步骤：**
1. 不输入用户名或密码，直接点击"登录"

**预期结果：**
- [ ] 前端显示"请输入用户名和密码"提示
- [ ] 不跳转，停留在登录页

---

## 三、Token 注入验收

### 3.1 请求头自动注入

**测试步骤：**
1. 登录成功后，打开浏览器开发者工具（F12）
2. 切换到 Network 标签
3. 访问任意需要鉴权的接口（如 `GET /api/department/list`）

**预期结果：**
- [ ] 请求头中包含 `Authorization: Bearer <token>`
- [ ] token 值与 localStorage 中的 `token` 一致
- [ ] 接口正常返回数据（200 状态码）

### 3.2 无 Token 请求

**测试步骤：**
1. 清除 localStorage 中的 `token`
2. 刷新页面或直接访问需要鉴权的接口

**预期结果：**
- [ ] 请求头中无 `Authorization` 字段
- [ ] 后端返回 401 状态码
- [ ] 响应体包含：
  ```json
  {
    "code": 401,
    "message": "未授权，请先登录",
    "data": null
  }
  ```

---

## 四、401 行为验收

### 4.1 Token 无效或过期

**测试步骤：**
1. 登录成功后，手动修改 localStorage 中的 `token` 为无效值
2. 访问任意需要鉴权的接口

**预期结果：**
- [ ] 后端返回 401 状态码
- [ ] 前端显示"登录过期，请重新登录"提示
- [ ] localStorage 中的 `token` 被自动清除
- [ ] 自动跳转到 `/login` 页面

### 4.2 Token 缺失

**测试步骤：**
1. 清除 localStorage 中的 `token`
2. 直接访问需要鉴权的接口（通过 Postman 或 curl，不携带 Authorization 头）

**预期结果：**
- [ ] 后端返回 401 状态码
- [ ] 响应体包含：
  ```json
  {
    "code": 401,
    "message": "未授权，请先登录",
    "data": null
  }
  ```

---

## 五、角色鉴权验收

### 5.1 USER 角色读操作（允许）

**测试步骤：**
1. 使用 USER 角色用户登录
2. 访问读接口：
   - `GET /api/department/list`
   - `GET /api/position/list`
   - `GET /api/employee/list`
   - `GET /api/user/list`

**预期结果：**
- [ ] 所有 GET 请求返回 200 状态码
- [ ] 正常返回数据列表
- [ ] 无权限错误提示

### 5.2 USER 角色写操作（403）

**测试步骤：**
1. 使用 USER 角色用户登录
2. 尝试写操作：
   - `POST /api/department`（新增部门）
   - `PUT /api/department`（更新部门）
   - `DELETE /api/department/{id}`（删除部门）

**预期结果：**
- [ ] 所有 POST/PUT/DELETE 请求返回 403 状态码
- [ ] 响应体包含：
  ```json
  {
    "code": 403,
    "message": "FORBIDDEN",
    "data": null
  }
  ```
- [ ] 前端显示"FORBIDDEN"或"权限不足"提示

### 5.3 ADMIN 角色写操作（允许）

**测试步骤：**
1. 使用 ADMIN 角色用户登录
2. 执行写操作：
   - `POST /api/department`（新增部门）
   - `PUT /api/department`（更新部门）
   - `DELETE /api/department/{id}`（删除部门）

**预期结果：**
- [ ] 所有 POST/PUT/DELETE 请求返回 200 状态码
- [ ] 操作成功执行（数据已创建/更新/删除）
- [ ] 返回成功提示

### 5.4 ADMIN 角色读操作（允许）

**测试步骤：**
1. 使用 ADMIN 角色用户登录
2. 访问读接口（同 5.1）

**预期结果：**
- [ ] 所有 GET 请求返回 200 状态码
- [ ] 正常返回数据列表

---

## 六、路由守卫验收

### 6.1 无 Token 访问非登录页

**测试步骤：**
1. 清除 localStorage 中的 `token`
2. 直接访问 `/dashboard` 或 `/user` 等页面

**预期结果：**
- [ ] 自动跳转到 `/login` 页面
- [ ] 不显示目标页面内容

### 6.2 有 Token 访问页面

**测试步骤：**
1. 登录成功后，访问各个页面：
   - `/dashboard`
   - `/user`
   - `/department`
   - `/position`
   - `/employee`

**预期结果：**
- [ ] 所有页面正常显示，不跳转到登录页
- [ ] 页面数据正常加载

### 6.3 登录页放行

**测试步骤：**
1. 清除 localStorage 中的 `token`
2. 直接访问 `/login` 页面

**预期结果：**
- [ ] 登录页正常显示
- [ ] 不跳转，不报错

---

## 七、常见问题排查

### 问题 1：Token 过期后仍能访问接口

**症状：** 登录后长时间未操作，token 已过期，但前端仍能访问接口

**排查步骤：**
1. 检查后端 `TokenUtil` 中 token 生成与存储是否正常（当前为随机字符串 token，不是 JWT）
2. 检查前端请求拦截器是否正确添加 `Authorization` 头
3. 检查后端拦截器是否正确校验 token

**处理：**
- 确认 token 校验逻辑：`TokenUtil.getUserId(token)` 返回 null 时应返回 401
- 确认前端 401 处理：应清除 token 并跳转登录页

---

### 问题 2：用户角色为空导致 403

**症状：** 登录成功，但访问接口时返回 403 FORBIDDEN

**排查步骤：**
1. 检查数据库中 `sys_user_role` 表是否有该用户的角色关联
2. 检查 `sys_role` 表中角色数据是否存在
3. 检查后端拦截器中角色查询逻辑

**处理：**
- 确认用户角色关联：`sys_user_role` 表中 `user_id` 和 `role_id` 是否正确
- 确认角色编码：`sys_role` 表中 `code` 字段应为 `ADMIN` 或 `USER`（区分大小写）

---

### 问题 3：拦截器放行路径错误

**症状：** 登录接口被拦截，或健康检查接口被拦截

**排查步骤：**
1. 检查 `AuthInterceptor` 中的放行路径配置
2. 检查 `WebMvcConfig` 中的拦截器注册配置

**处理：**
- 确认放行路径：`/auth/login` 和 `/actuator/**` 应被放行
- 确认拦截器注册：`excludePathPatterns` 应包含登录和健康检查路径

---

### 问题 4：前端路由守卫不生效

**症状：** 无 token 时仍能访问非登录页

**排查步骤：**
1. 检查 `router/index.js` 中路由守卫是否正确注册
2. 检查 localStorage 中 token 是否被正确清除
3. 检查浏览器控制台是否有 JavaScript 错误

**处理：**
- 确认路由守卫：`router.beforeEach` 应正确判断 token 并跳转
- 确认 token 键名：应为 `token`（区分大小写）。如 localStorage 中仍存在历史键 HRMS_TOKEN，可一并清理

---

### 问题 5：401 响应后前端未跳转

**症状：** 接口返回 401，但前端未自动跳转到登录页

**排查步骤：**
1. 检查 `request.js` 中响应拦截器的 401 处理逻辑
2. 检查 router 是否正确导入
3. 检查浏览器控制台是否有错误

**处理：**
- 确认 401 处理：响应拦截器中应检测 `error.response.status === 401`
- 确认跳转逻辑：应调用 `router.push('/login')`
- 确认 token 清除：应调用 `localStorage.removeItem('token')`，并兼容清理 HRMS_TOKEN（如存在）

---

## 八、验收完成标准

**所有验收项通过标准：**
- [x] 登录接口成功/失败场景全部通过
- [x] Token 注入验收通过
- [x] 401 行为验收通过
- [x] 角色鉴权验收通过（USER 读允许、写 403；ADMIN 读写都允许）
- [x] 路由守卫验收通过
- [x] 常见问题排查方法已记录

**验收结论：**
- [x] 通过
- [ ] 不通过（问题记录：________________）

---

**验收完成日期：** 2026-01-17  
**验收人签名：** qinyilin
