# HRMS Core V2.2 验收清单

## 版本信息
- **版本号**：V2.2
- **验收日期**：2026-01-17
- **验收人**：qinyilin

## 功能验收项

### 登录与角色识别
- [x] ADMIN 用户登录后正确识别角色
- [x] USER 用户登录后正确识别角色
- [x] 角色信息正确保存到 localStorage.userRoleCode
- [x] 切换账号后角色信息立即更新

### 菜单级权限
- [x] 菜单基于后端 /auth/menu 接口动态生成
- [x] ADMIN 用户显示完整菜单
- [x] USER 用户仅显示有权限的菜单项
- [x] 菜单项根据用户角色正确过滤

### 路由级权限拦截
- [x] USER 访问 /department 自动跳转到 /403
- [x] USER 访问 /position 自动跳转到 /403
- [x] USER 访问 /user 自动跳转到 /403
- [x] USER 访问 /employee 正常访问（允许 ADMIN/USER）
- [x] ADMIN 正常访问所有路由
- [x] 路由守卫基于 route.meta.roles 和 localStorage.userRoleCode

### 页面级权限控制
- [x] Employee 页面：ADMIN 显示新增/编辑/删除，USER 显示查看
- [x] Department 页面：ADMIN 显示新增/编辑/删除，USER 显示查看
- [x] Position 页面：ADMIN 显示新增/编辑/删除，USER 显示查看
- [x] User 页面：ADMIN 显示新增/编辑/授权/删除，USER 显示查看
- [x] 写操作按钮基于 canWrite 权限控制

### Employee 页面只读模式
- [x] USER 点击"查看"打开弹窗
- [x] 弹窗标题显示"查看员工"
- [x] 所有表单字段 disabled（不可编辑）
- [x] 弹窗 footer 只显示"关闭"按钮
- [x] ADMIN 新增/编辑功能正常

### Department / Position / User 页面只读模式
- [x] Department 页面：USER 查看模式正常工作
- [x] Position 页面：USER 查看模式正常工作
- [x] User 页面：USER 查看模式正常工作
- [x] 所有页面表单字段在 view 模式下 disabled
- [x] 所有页面弹窗 footer 根据 dialogMode 正确显示

### 写操作兜底
- [x] 前端 handleSubmit 函数包含权限兜底检查
- [x] 403 响应统一显示"无权限操作"提示
- [x] 401 响应清 token 并跳转登录页
- [x] 写操作触发时明确提示，不静默失败

### 权限工具统一
- [x] 使用 usePermission() 统一管理权限
- [x] 所有页面不再直接读取 localStorage.userRoleCode
- [x] canWrite 计算属性正确反映写权限
- [x] 权限工具支持 refreshRole() 刷新角色

## 验收结论

- [x] **通过**

## 验收签名

- **验收人**：qinyilin
- **完成日期**：2026-01-17
