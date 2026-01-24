# HRMS Core V2.3 发布说明

## 版本信息
- **版本号**：V2.3
- **发布日期**：2026-01-17
- **版本定位**：权限体验精细化 + 权限工程护栏版本

## 核心更新内容

### 字段级权限（V2.3-1）
- **Employee 页面字段级可见性控制**
  - USER 用户查看员工时仅显示：姓名、部门、岗位
  - USER 用户查看员工时不显示：手机号、员工编号、状态
  - ADMIN 用户查看/编辑时字段完整显示
  - 通过 `canViewField(fieldKey)` 实现字段级权限判断
  - 查看模式下不可见字段直接隐藏（`v-if`），不渲染 DOM

### 列表级危险入口收敛（V2.3-2）
- **四页面统一收敛写操作入口**
  - Employee / Department / Position / User 四个列表页面
  - 顶部"新增"按钮：USER 用户完全隐藏（不再显示 disabled 按钮）
  - 操作列写操作按钮：USER 用户完全隐藏（编辑/删除/授权）
  - 操作列仅保留"查看"按钮供 USER 用户使用
  - 所有写操作入口基于 canOperate(opKey) 控制（canWrite 仅用于兼容旧逻辑）

### canOperate 语义化权限（V2.3-3）
- **统一权限表达方式**
  - 新增 `canOperate(opKey)` 方法，语义化表达具体操作权限
  - opKey 格式：`module:action`（如 `employee:create`、`user:assignRole`）
  - 四页面所有按钮与兜底逻辑迁移为 `canOperate` 判断
  - 支持的操作类型：`create`、`edit`、`delete`、`view`、`assignRole`
  - 权限规则：ADMIN 允许所有操作，USER 仅允许 `*:view` 操作
  - 保留 `canWrite` 以兼容现有代码（表单字段 disabled 等）

### 开发环境权限护栏（V2.3-4）
- **权限一致性保护**
  - `canOperate(opKey)` 格式校验：检查 "module:action" 格式
  - `canOperate(opKey)` action 白名单校验：仅允许预定义操作类型
  - 开发环境下 invalid opKey 输出 `console.warn` 告警
  - `request.js` 开发环境下 403 响应输出诊断日志（method + url）
  - 生产环境不输出任何日志，不影响用户体验

## 权限设计说明

### 当前权限模型
- **单角色模型**：每个用户仅有一个角色（ADMIN 或 USER）
- **角色类型**：ADMIN（管理员）、USER（普通用户）
- **权限规则**：
  - ADMIN：允许所有操作（create/edit/delete/view/assignRole）
  - USER：仅允许查看操作（view）

### 权限控制层次
- **前端体验控制**：
  - 菜单显示：基于后端 `/auth/menu` 接口
  - 路由拦截：基于 `route.meta.roles`
  - 按钮显示：基于 `canOperate(opKey)`
  - 字段可见：基于 `canViewField(fieldKey)`
- **后端最终兜底**：
  - 所有写操作接口检查用户角色
  - 403（无权限）、401（未认证）响应码
  - 前端兜底检查确保安全

### 权限工具统一
- **usePermission()** 提供统一权限接口：
  - `roleCode`：当前用户角色代码
  - `isAdmin`：是否为管理员
  - `canWrite`：是否有写权限（兼容旧代码）
  - `canOperate(opKey)`：具体操作权限判断
  - `canViewField(fieldKey)`：字段可见性判断
  - `refreshRole()`：刷新角色信息

## 兼容性说明

### 完全兼容 V2.2
- 所有 V2.2 功能保持不变
- 菜单动态生成逻辑兼容
- 登录流程无变更
- 路由守卫逻辑无变更

### 后端接口无变更
- 所有 API 接口保持 V2.2 版本不变
- 请求/响应格式无变更
- 数据库结构无变更

### 前端升级平滑
- 权限工具化不影响现有功能
- `canWrite` 保留以兼容表单字段 disabled
- 操作列按钮独立显示，不再使用嵌套条件

## 已知限制

### 当前未实现功能
- **细粒度权限表**：当前未实现权限配置后台，权限规则硬编码
- **多角色叠加**：当前为单角色模型，不支持用户同时拥有多个角色
- **角色继承**：当前不支持角色层级和权限继承
- **动态权限配置**：当前权限规则在代码中定义，不支持运行时配置

### 技术债务
- **JWT Token**：当前使用随机字符串 token，计划在后续版本考虑 JWT
- **权限缓存**：当前权限信息存储在 localStorage，未实现服务端权限缓存
- **权限审计**：当前未实现权限操作日志记录

## 升级建议

### 从 V2.2 升级到 V2.3
1. 无需修改后端代码
2. 前端代码已自动适配权限工具
3. 建议清除浏览器缓存后重新登录
4. 开发环境下可查看控制台权限诊断日志

### 后续版本规划
- V2.4：考虑引入 JWT Token
- V2.5：考虑实现细粒度权限配置
- V2.6：考虑实现多角色支持
