# HRMS Core V2.3 验收清单

## 版本信息
- **版本号**：V2.3
- **验收日期**：2026-01-17
- **验收人**：qinyilin

## 功能验收项

### V2.3-1 字段级权限（Employee）
- [x] USER 查看员工弹窗仅显示：姓名、部门、岗位
- [x] USER 查看员工弹窗不显示：手机号、员工编号、状态
- [x] ADMIN 查看/编辑员工弹窗字段完整显示
- [x] `canViewField` 已集成到 `usePermission()` 返回对象
- [x] 字段可见性通过 `shouldShowField` 函数控制
- [x] 查看模式下字段正确隐藏（使用 `v-if`）

### V2.3-2 列表级危险入口收敛（四页面）
- [x] Employee 页面：顶部"新增员工"按钮 USER 不显示
- [x] Employee 页面：操作列"编辑""删除"按钮 USER 不显示
- [x] Employee 页面：操作列仅保留"查看"按钮（USER）
- [x] Department 页面：顶部"新增部门"按钮 USER 不显示
- [x] Department 页面：操作列"编辑""删除"按钮 USER 不显示
- [x] Department 页面：操作列仅保留"查看"按钮（USER）
- [x] Position 页面：顶部"新增岗位"按钮 USER 不显示
- [x] Position 页面：操作列"编辑""删除"按钮 USER 不显示
- [x] Position 页面：操作列仅保留"查看"按钮（USER）
- [x] User 页面：顶部"新增用户"按钮 USER 不显示
- [x] User 页面：操作列"编辑""授权""删除"按钮 USER 不显示
- [x] User 页面：操作列仅保留"查看"按钮（USER）
- [x] 所有页面已移除 disabled 按钮和 tooltip（完全隐藏）

### V2.3-3 canOperate 语义化权限
- [x] `canOperate(opKey)` 已集成到 `usePermission()` 返回对象
- [x] Employee 页面按钮与兜底逻辑已迁移为 `canOperate('employee:*')`
- [x] Department 页面按钮与兜底逻辑已迁移为 `canOperate('department:*')`
- [x] Position 页面按钮与兜底逻辑已迁移为 `canOperate('position:*')`
- [x] User 页面按钮与兜底逻辑已迁移为 `canOperate('user:*')`
- [x] User 页面授权操作使用 `canOperate('user:assignRole')`
- [x] opKey 命名统一：`module:action` 格式
- [x] `handleSubmit` 根据 `isEdit` 动态判断 `create` 或 `edit` 操作
- [x] 所有写操作函数内部包含 `canOperate` 兜底检查

### V2.3-4 权限一致性护栏（仅开发环境）
- [x] `canOperate(opKey)` 包含格式校验（"module:action" 格式）
- [x] `canOperate(opKey)` 包含 action 白名单校验（create/edit/delete/view/assignRole）
- [x] 开发环境下 invalid opKey 会输出 `console.warn('[perm] invalid opKey:', opKey)`
- [x] `request.js` 开发环境下 403 会输出 `console.warn('[http 403]', method, url)`
- [x] 401 用户可见行为不变：提示"登录过期，请重新登录"，清除 token，跳转登录页
- [x] 403 用户可见行为不变：提示"无权限操作"，不跳转
- [x] 生产环境不输出任何诊断日志（不影响用户体验）

## 验收结论

- [x] **通过**

## 验收签名

- **验收人**：qinyilin
- **完成日期**：2026-01-17
