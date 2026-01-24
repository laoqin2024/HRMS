# HRMS 开发人工卡点 Checklist（不写测试版）

## 🔴 核心原则

**一条铁律：任何改动，只要跨过一层（DB / 后端 / 前端），必须人工验证一次"完整链路"**

完整链路 = 提交 → 入库 → 再查出来 → 再打开编辑 → 再保存

---

## 卡点 0：数据库迁移卡（Flyway）

### ✅ 执行前检查

- [ ] 确认迁移文件命名符合规范：`V{版本号}__{描述}.sql`（例如：`V3.0.7__add_employee_status.sql`）
- [ ] 确认版本号递增且未被占用
- [ ] 确认迁移文件放置在 `backend/src/main/resources/db/migration/` 目录
- [ ] 使用以下命令检查已执行的迁移版本：

```sql
SELECT version, description, installed_on, success 
FROM flyway_schema_history 
ORDER BY installed_rank DESC 
LIMIT 10;
```

### ⚠️ 强制规则

- [ ] **禁止修改已执行的迁移文件**（`flyway_schema_history` 中已有记录的版本）
- [ ] **只能新增版本迁移**来修正问题
- [ ] 新增字段必须设置合理的默认值（避免 NULL 引发的空值问题）
- [ ] 枚举字段必须使用 `TINYINT` 类型，不得使用 `VARCHAR` 存储中文

### 📋 迁移内容检查

- [ ] DDL 语句：表结构变更已 review
- [ ] DML 语句：数据修正逻辑已验证（特别是 UPDATE/DELETE）
- [ ] 默认值设置：新增字段的默认值符合业务规则
- [ ] 索引优化：高频查询字段已添加索引

### 🔍 执行后验证

- [ ] 启动应用，确认迁移自动执行成功
- [ ] 检查日志中是否有 Flyway 错误信息
- [ ] 执行以下命令确认迁移记录已写入：

```sql
SELECT * FROM flyway_schema_history WHERE version = '当前版本号';
```

- [ ] 使用 `SHOW CREATE TABLE 表名;` 确认表结构符合预期

---

## 卡点 1：字段级收敛卡（最重要）

### 1️⃣ 字段命名唯一性检查

- [ ] **确认同一含义只有一个对外字段名**
- [ ] 检查 Entity、VO、前端是否存在字段名分叉（例如：`deptId` vs `departmentId`）
- [ ] 检查接口 JSON 输出，确认同一含义只出现一个字段

#### ❌ 禁止模式

- [ ] 同时存在 `deptId` 和 `departmentId`
- [ ] 同时存在 `idCard` 和 `idCardNo`
- [ ] 同时存在 `status` 和 `statusCode`（注意：`status` + `statusName` 是允许的）

#### ✅ 正确模式

- [ ] Entity/DB：使用统一字段名（例如：`deptId`）
- [ ] VO：输出 `code` 字段 + 对应的 `Name` 字段（例如：`deptId` + `deptName`）
- [ ] 前端：只认 VO 中的字段名

### 2️⃣ 枚举字段三层一致性检查

- [ ] **数据库层**：枚举字段使用 `TINYINT` 类型
- [ ] **后端层**：Entity 使用 `Integer` 类型
- [ ] **前端层**：接收/提交 `Number` 类型
- [ ] **展示层**：使用 `xxxName` 字段显示中文（例如：`statusName`）

#### ❌ 永远禁止

- [ ] 数据库存储中文枚举值
- [ ] 后端使用 `String` 类型接收枚举（例如：`String status`）
- [ ] 前端提交字符串 `"1"` 或 `NaN`

#### 🔍 验证方法

- [ ] 检查数据库字段定义：`SHOW CREATE TABLE 表名;`
- [ ] 检查 Entity 字段类型：确认为 `Integer`
- [ ] 检查前端提交 payload：使用浏览器 Network 面板查看请求体
- [ ] 检查接口返回 JSON：确认枚举值为数字类型

### 3️⃣ 空值规则检查

- [ ] **统一规则**：前端空值 → `null` → 数据库默认值兜底
- [ ] 前端使用 `toNumberOrNull` 处理数字字段
- [ ] 数据库字段设置合理的 `DEFAULT` 值
- [ ] 禁止使用空字符串 `""` 表示空值

#### 📋 空值处理检查清单

- [ ] 前端表单：空输入转换为 `null`
- [ ] 后端接收：允许 `null` 值
- [ ] 数据库插入：`null` 值触发默认值
- [ ] 数据库查询：使用 `COALESCE` 或 `IFNULL` 处理可能的 `NULL`

---

## 卡点 2：接口输出卡（5 分钟能查完）

### 动作 1：查看真实接口 JSON

- [ ] 使用浏览器 Network 面板查看接口响应
- [ ] 或使用 Postman/curl 直接调用接口
- [ ] 记录接口返回的所有字段名

### 动作 2：接口字段合理性检查

对每个字段，回答以下 3 个问题：

- [ ] **这个字段前端真的需要吗？**（避免冗余字段）
- [ ] **如果半年后我再看，我能分清字段含义吗？**（避免歧义命名）
- [ ] **新人接手会不会继续往上叠加类似字段？**（避免字段膨胀）

#### ⚠️ 收敛规则

- [ ] 只要有一个问题回答"不确定" → **必须收敛**
- [ ] 删除冗余字段或合并同义字段
- [ ] 更新 VO 类，确保只保留必要字段
- [ ] 更新 Service 层的字段映射逻辑

### 动作 3：字段映射显式化检查

- [ ] **禁止依赖 BeanUtils 自动拷贝**产生的隐式字段
- [ ] Service 层必须显式调用 `vo.setXxx()` 设置每个字段
- [ ] 检查是否存在"意外输出"的字段（Entity 有但 VO 不应该有的字段）

#### 🔍 验证方法

```sql
-- 示例：检查员工接口输出
-- 调用 GET /api/employee/list 或 GET /api/employee/{id}
-- 确认返回 JSON 中：
-- ✅ 只有 departmentId（或 deptId，取决于项目标准）
-- ❌ 不应同时出现 deptId 和 departmentId
```

---

## 卡点 3：前端 Payload 卡

### 提交前检查

- [ ] 打开浏览器开发者工具 → Network 面板
- [ ] 执行新增/编辑操作
- [ ] 查看请求体（Request Payload）

### Payload 内容检查

- [ ] **枚举字段**：确认为数字类型（例如：`"status": 1`），不是字符串 `"1"`
- [ ] **空值字段**：确认为 `null`，不是空字符串 `""`
- [ ] **ID 字段**：确认为数字类型，不是字符串
- [ ] **日期字段**：确认格式统一（例如：`YYYY-MM-DD`）

#### ❌ 常见错误

- [ ] 提交 `"status": "1"` 而不是 `"status": 1`
- [ ] 提交 `"deptId": ""` 而不是 `"deptId": null`
- [ ] 提交 `NaN` 或 `undefined`

#### 🔧 修正方法

- [ ] 使用 `toNumberOrNull` 处理数字字段
- [ ] 使用 `|| null` 处理可能的空字符串
- [ ] 在表单提交前统一清洗数据

---

## 卡点 4：最小链路回归卡（不懂测试也能做）

### 完整链路验证（7 步法）

以员工模块为例（其他模块照抄）：

- [ ] **步骤 1**：新增员工（填写所有必填字段）
- [ ] **步骤 2**：刷新列表（确认新增的员工出现在列表中）
- [ ] **步骤 3**：点击"编辑"按钮
- [ ] **步骤 4**：确认下拉框选中正确（特别是部门、状态等枚举字段）
- [ ] **步骤 5**：修改一个字段（例如：修改姓名或状态）
- [ ] **步骤 6**：点击"保存"
- [ ] **步骤 7**：再次刷新列表，确认修改已生效

### ✅ 通过标准

- [ ] 7 步全部无报错
- [ ] 数据保存正确
- [ ] 下拉框回显正确
- [ ] 列表展示正确

### ⚠️ 常见问题排查

如果某一步失败，检查：

- [ ] **步骤 2 失败**：检查新增接口、数据库插入逻辑
- [ ] **步骤 4 失败**：检查编辑接口、字段映射、前端回显逻辑
- [ ] **步骤 6 失败**：检查更新接口、前端 payload、后端校验逻辑
- [ ] **步骤 7 失败**：检查列表查询接口、数据库更新是否生效

---

## 卡点 5：权限刷新卡

### 权限变更后必做

- [ ] **清除浏览器缓存**（或使用无痕模式）
- [ ] **重新登录**（确保获取最新 token）
- [ ] **刷新页面**（确保前端路由和菜单更新）

### 权限相关改动检查

- [ ] 新增菜单：确认权限表已插入对应记录
- [ ] 新增按钮：确认权限代码已配置
- [ ] 角色分配：确认角色-权限关联表已更新

### 🔍 验证方法

```sql
-- 检查权限表
SELECT * FROM sys_permission WHERE code = '新增的权限代码';

-- 检查角色-权限关联
SELECT r.name, p.name, p.code 
FROM sys_role r
JOIN sys_role_permission rp ON r.id = rp.role_id
JOIN sys_permission p ON rp.permission_id = p.id
WHERE r.id = 当前角色ID;
```

### ⚠️ 常见问题

- [ ] 权限已配置但前端看不到 → 检查是否重新登录
- [ ] 按钮不显示 → 检查前端权限指令（例如：`v-permission`）
- [ ] 接口 403 → 检查后端权限注解（例如：`@PreAuthorize`）

---

## 卡点 6：日志定位卡

### 开发时日志检查

- [ ] **启动日志**：确认 Flyway 迁移执行成功
- [ ] **SQL 日志**：确认 MyBatis 执行的 SQL 语句正确
- [ ] **异常日志**：确认没有未捕获的异常

### 日志配置检查

- [ ] 开发环境：`logging.level.com.hrms=DEBUG`
- [ ] MyBatis SQL 日志：`logging.level.com.hrms.*.mapper=DEBUG`
- [ ] 确认日志输出到控制台和文件

### 🔍 关键日志检查点

#### Flyway 迁移日志

```
Migrating schema `hrms` to version "3.0.7 - add employee status"
Successfully applied 1 migration to schema `hrms`
```

#### MyBatis SQL 日志

```
==>  Preparing: INSERT INTO employee (...) VALUES (...)
==> Parameters: 张三(String), 1(Integer), ...
<==    Updates: 1
```

#### 异常日志

- [ ] 检查是否有 `ERROR` 级别日志
- [ ] 检查是否有 `NullPointerException`
- [ ] 检查是否有 `DataIntegrityViolationException`（数据完整性错误）

### 📋 日志排查清单

- [ ] 接口调用失败 → 查看 Controller 层日志
- [ ] 数据保存失败 → 查看 Service 层和 Mapper 层日志
- [ ] 数据查询异常 → 查看 SQL 日志和参数绑定
- [ ] 启动失败 → 查看 Spring Boot 启动日志和 Flyway 日志

---

## 📚 相关文档

- [API 字段命名规范](./API_FIELD_NAMING_RULES.md)
- [枚举字典规范](./ENUM_DICT_RULES.md)
- [员工模块枚举收敛验收](./ENUM_CONVERGENCE_ACCEPTANCE.md)
- [员工部门字段验收](./EMPLOYEE_DEPT_FIELD_ACCEPTANCE.md)

---

## 💡 开发时脑内提醒

> **现在多输出一个字段，是在给未来挖坑**  
> **现在多删一个字段，是在帮未来省时间**

---

## 🎯 使用建议

1. **每次提交前**：至少过一遍"卡点 1"和"卡点 2"
2. **每次改数据库**：必须过"卡点 0"
3. **每次改接口**：必须过"卡点 2"和"卡点 4"
4. **每次改权限**：必须过"卡点 5"
5. **遇到问题时**：先过"卡点 6"查日志

---

**最后一句话：这些卡点不是为了增加工作量，而是为了减少返工时间。**
