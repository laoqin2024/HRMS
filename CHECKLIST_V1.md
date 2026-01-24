# HRMS Core V1 版本验收清单

## 1. 环境检查

- [ ] Java 版本：17
  ```bash
  java -version
  ```
- [ ] 后端端口：8080（检查是否被占用）
  ```bash
  lsof -i :8080
  ```
- [ ] 前端端口：3000（检查是否被占用）
  ```bash
  lsof -i :3000
  ```
- [ ] MySQL 可连接
  ```bash
  mysql -u root -p
  ```
- [ ] 数据库 `hrms_db` 存在
  ```sql
  SHOW DATABASES LIKE 'hrms_db';
  ```

## 2. 后端启动检查

- [ ] 启动成功关键日志
  - 查找：`Tomcat started on port(s): 8080`
  - 或：`Started HrmsCoreApplication`
- [ ] 健康检查（可选）
  - 访问：`http://localhost:8080/api/user/list`
  - 预期：返回 JSON 格式数据

## 3. 前端启动检查

- [ ] 页面能打开
  - 访问：`http://localhost:3000`
  - 预期：显示登录页或首页
- [ ] 无控制台红错
  - 打开浏览器开发者工具（F12）
  - Console 标签无红色错误
- [ ] `/api` 代理正常
  - Network 标签查看请求
  - 请求路径：`/api/xxx`
  - 状态码：200（成功）或 4xx/5xx（需排查）

## 4. 模块验收

### 4.1 Department（部门管理）

- [ ] **列表查询**
  - 访问：`http://localhost:3000/department`
  - 预期：显示部门列表表格
- [ ] **新增部门**
  - 点击"新增部门"按钮
  - 填写：部门名称（必填）、状态
  - 提交后列表刷新
- [ ] **编辑部门**
  - 点击某行的"编辑"按钮
  - 表单回显数据
  - 修改后提交，列表刷新
- [ ] **删除部门**
  - 点击某行的"删除"按钮
  - 二次确认后删除
  - 列表刷新（逻辑删除，数据不显示）

### 4.2 Position（岗位管理）

- [ ] **列表查询**
  - 访问：`http://localhost:3000/position`
  - 预期：显示岗位列表，部门显示名称（非ID）
- [ ] **新增岗位**
  - 点击"新增岗位"按钮
  - 填写：岗位名称（必填）、所属部门（下拉选择）、状态
  - 提交后列表刷新
- [ ] **编辑岗位**
  - 点击某行的"编辑"按钮
  - 表单回显数据
  - 修改后提交，列表刷新
- [ ] **删除岗位**
  - 点击某行的"删除"按钮
  - 二次确认后删除
  - 列表刷新（逻辑删除）

### 4.3 Employee（员工管理）

- [ ] **列表查询**
  - 访问：`http://localhost:3000/employee`
  - 预期：显示员工列表，部门/岗位显示名称（非ID）
- [ ] **新增员工**
  - 点击"新增员工"按钮
  - 填写：员工编号、姓名（必填）、部门（下拉）、岗位（下拉）、手机号、状态
  - 提交后列表刷新
- [ ] **编辑员工**
  - 点击某行的"编辑"按钮
  - 表单回显数据
  - 修改后提交，列表刷新
- [ ] **删除员工**
  - 点击某行的"删除"按钮
  - 二次确认后删除
  - 列表刷新（物理删除）

### 4.4 User（用户管理）

- [ ] **列表查询**
  - 访问：`http://localhost:3000/user`
  - 预期：显示用户列表表格
- [ ] **新增用户**
  - 点击"新增用户"按钮
  - 填写：用户名（必填）、密码（必填）、真实姓名、邮箱、手机号、状态（默认启用）
  - 提交后列表刷新
- [ ] **编辑用户**
  - 点击某行的"编辑"按钮
  - 表单回显数据（密码为空，可选填）
  - 修改后提交，列表刷新
- [ ] **删除用户**
  - 点击某行的"删除"按钮
  - 二次确认后删除
  - 列表刷新（物理删除）

## 5. 常见问题快速定位

### Unknown column 'xxx' in 'field list'
- **原因**：实体字段与数据库表字段不一致
- **处理**：执行对应的 migration 脚本补齐字段
- **位置**：`backend/src/main/resources/db/migration_*.sql`

### 端口占用（Address already in use）
- **原因**：8080 或 3000 端口被占用
- **处理**：
  ```bash
  # 查找占用进程
  lsof -i :8080
  # 杀死进程
  kill -9 <PID>
  ```

### 数据库连接失败（Public Key Retrieval）
- **原因**：MySQL 8.0 认证问题
- **处理**：检查 `application.yml` 中 URL 是否包含 `allowPublicKeyRetrieval=true`

### 404 接口不存在
- **原因**：接口路径错误或代理配置问题
- **处理**：
  - 检查后端 `@RequestMapping` 路径
  - 检查前端 `vite.config.js` 代理配置
  - 检查后端 `context-path: /api`

### MapperScan 误改导致 BindingException
- **原因**：`@MapperScan("com.hrms.core")` 扫描范围过大
- **处理**：必须使用精确包路径：
  ```java
  @MapperScan({
    "com.hrms.core.auth.mapper",
    "com.hrms.core.department.mapper",
    "com.hrms.core.position.mapper",
    "com.hrms.core.employee.mapper"
  })
  ```
- **禁止**：`@MapperScan("com.hrms.core")`

---

**验收完成标准**：所有模块的 CRUD 功能均可正常使用，无报错。
