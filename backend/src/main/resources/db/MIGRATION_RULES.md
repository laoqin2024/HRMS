# Flyway 数据库迁移规则（强制执行）

## 📋 规则概述

本项目使用 **Flyway** 进行数据库版本管理。所有数据库结构变更必须通过 Flyway 迁移脚本完成。

---

## ✅ 允许的迁移文件格式

### 1. 版本迁移（Versioned Migration）

**格式：**
```
V{version}__{description}.sql
```

**示例：**
- `V1__user_employee_fields.sql`
- `V2_1__auth_tables.sql`
- `V3_0_5__employee_status_to_int.sql`

**版本号规则：**
- 使用数字和下划线：`V1`, `V2`, `V2_1`, `V3_0_1`
- 必须递增，不能跳跃或重复
- 使用 `__`（双下划线）分隔版本号和描述

### 2. 可重复迁移（Repeatable Migration）

**格式：**
```
R__{description}.sql
```

**示例：**
- `R__views.sql`
- `R__stored_procedures.sql`

**特点：**
- 每次 checksum 变化时重新执行
- 用于视图、存储过程、函数等

---

## ❌ 禁止的文件格式

以下格式严禁使用，Flyway 不会识别：

- ❌ `migration_v1_20260116.sql`
- ❌ `migration_v2_0_auth.sql`
- ❌ `schema.sql`
- ❌ `20260123_update.sql`（日期命名）
- ❌ `ddl.sql`
- ❌ 任何不符合 `V{version}__{desc}.sql` 或 `R__{desc}.sql` 的格式

**处理方式：**
- 这些文件已移动到 `db/migration_archive/` 归档目录
- 不会被 Flyway 执行
- 仅供历史参考

---

## 🔒 已执行迁移的保护规则

### 禁止修改已执行的迁移文件

**原因：** Flyway 使用 checksum 校验文件完整性

**禁止操作：**
- ❌ 修改文件内容
- ❌ 重命名文件
- ❌ 删除文件
- ❌ 调整文件顺序

**违规后果：**
```
Migration checksum mismatch for migration version X.X.X
```

**正确做法：**
- ✅ 创建新的更高版本迁移文件
- ✅ 在新迁移中修复问题

**示例：**
```
错误：修改 V3_0_4__employee_emergency_contact.sql
正确：创建 V3_0_5__fix_emergency_contact.sql
```

---

## 📝 新增迁移标准流程

### 步骤 1：确定版本号

查看当前最大版本号：
```bash
ls backend/src/main/resources/db/migration/ | grep "^V" | sort -V | tail -1
```

输出示例：`V3_0_4__employee_emergency_contact.sql`

下一个版本：`V3_0_5`

### 步骤 2：创建迁移文件

```bash
# 文件名格式：V{version}__{description}.sql
# 位置：backend/src/main/resources/db/migration/
touch backend/src/main/resources/db/migration/V3_0_5__your_feature.sql
```

### 步骤 3：编写迁移脚本（幂等性）

**模板：**
```sql
-- HRMS Core 数据库迁移脚本 V3.0.5 (2026-01-23)
-- 功能：添加 xxx 字段
-- 说明：本脚本可重复执行（幂等性）

USE hrms_db;

SET @dbname = DATABASE();
SET @tablename = 'sys_employee';
SET @columnname = 'new_field';
SET @columndefinition = 'VARCHAR(100) NULL COMMENT ''新字段''';
SET @afterColumn = 'existing_field';

-- 检查字段是否存在，不存在则添加
SET @preparedStatement = (SELECT IF(
    (
        SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = @dbname 
          AND TABLE_NAME = @tablename 
          AND COLUMN_NAME = @columnname
    ) = 0,
    CONCAT('ALTER TABLE ', @tablename, ' ADD COLUMN ', @columnname, ' ', @columndefinition, ' AFTER ', @afterColumn),
    'SELECT ''Column already exists'' AS result'
));

PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;

-- 迁移完成
SELECT 'Migration V3.0.5 completed: new_field added (idempotent).' AS result;
```

**关键原则：**
- ✅ 使用 `IF NOT EXISTS` 或动态 SQL 确保幂等性
- ✅ 添加清晰的注释（版本号、日期、功能）
- ✅ 使用 `USE hrms_db;` 明确数据库
- ✅ 最后输出成功消息

### 步骤 4：同步更新 Java Entity

```java
// Employee.java
@TableField("new_field")
private String newField;
```

### 步骤 5：前端字段透传（如需要）

```java
// EmployeeVO.java
private String newField;
```

```javascript
// index.vue
formData.newField = row.newField || ''
payload.newField = formData.newField
```

### 步骤 6：本地验证

```bash
cd backend
mvn spring-boot:run
```

**查看日志：**
```
Flyway Community Edition 9.x.x by Redgate
Successfully validated X migrations
Migrating schema `hrms_db` to version "3.0.5 - your feature"
Successfully applied 1 migration to schema `hrms_db`
```

---

## 🔍 验证方式

### 1. 查看 flyway_schema_history 表

```sql
USE hrms_db;

SELECT 
    installed_rank,
    version,
    description,
    script,
    installed_on,
    execution_time,
    success
FROM flyway_schema_history
ORDER BY installed_rank DESC
LIMIT 10;
```

**验证点：**
- ✅ 所有迁移的 `success = 1`
- ✅ `installed_rank` 连续递增
- ✅ 版本号符合预期

### 2. 查看启动日志

**成功标志：**
```
Successfully validated X migrations (execution time 00:00.015s)
Current version of schema `hrms_db`: 3.0.5
Successfully applied 1 migration to schema `hrms_db` (execution time 00:00.123s)
```

### 3. 验证数据库结构

```sql
-- 检查字段是否存在
SHOW COLUMNS FROM sys_employee LIKE 'new_field';

-- 检查表结构
DESC sys_employee;
```

---

## 🚨 常见场景与规范

### 场景 1：添加字段

```sql
ALTER TABLE sys_employee 
  ADD COLUMN nickname VARCHAR(50) NULL COMMENT '昵称' AFTER name;
```

**幂等性写法：** 使用上述模板中的动态 SQL

### 场景 2：修改字段类型

```sql
ALTER TABLE sys_employee 
  MODIFY COLUMN status INT NULL COMMENT '员工状态：1-在职，2-试用，3-停薪留职，4-离职';
```

**注意：** 修改类型前先做数据迁移

### 场景 3：重命名字段

```sql
ALTER TABLE sys_position 
  CHANGE COLUMN dept_id department_id BIGINT COMMENT '部门ID';
```

### 场景 4：创建表

```sql
CREATE TABLE IF NOT EXISTS sys_new_table (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    name VARCHAR(100) NOT NULL COMMENT '名称',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='新表';
```

### 场景 5：数据迁移

```sql
-- 将旧状态值转换为新状态值
UPDATE sys_employee SET status = 1 WHERE status = '在职';
UPDATE sys_employee SET status = 4 WHERE status = '离职';
```

---

## ⚠️ 重要注意事项

### 1. 版本号管理
- ✅ 版本号必须递增
- ✅ 多人协作时协调版本号，避免冲突
- ✅ 已执行的迁移不能修改

### 2. 幂等性
- ✅ 所有迁移脚本必须支持重复执行
- ✅ 使用 `IF NOT EXISTS`、`IF EXISTS` 等条件判断
- ✅ 避免 `DROP TABLE` 等破坏性操作

### 3. 团队协作
- ✅ 合并 PR 前必须本地跑通迁移
- ✅ 提交前检查 `flyway_schema_history` 表
- ✅ 拉取代码后重启应用自动应用迁移

### 4. 生产环境
- ✅ 迁移前备份数据库
- ✅ 在测试环境先验证
- ✅ 避免大批量数据迁移（考虑分批）

---

## 🛠️ 故障排查

### 问题 1：Checksum 校验失败

**错误信息：**
```
Migration checksum mismatch for migration version 3.0.4
```

**原因：** 已执行的迁移文件被修改

**解决方案（仅开发环境）：**
```sql
-- 方案 1：修复 checksum
UPDATE flyway_schema_history 
SET checksum = NULL 
WHERE version = '3.0.4';

-- 方案 2：删除记录重新执行
DELETE FROM flyway_schema_history WHERE version = '3.0.4';
```

**生产环境：** 严禁修改，必须回滚代码

### 问题 2：迁移失败

**错误信息：**
```
Migration V3_0_5__xxx.sql failed
```

**解决方案：**
1. 查看错误日志定位 SQL 问题
2. 修复 SQL 语法错误
3. 删除失败记录：
```sql
DELETE FROM flyway_schema_history WHERE version = '3.0.5' AND success = 0;
```
4. 重新启动应用

### 问题 3：版本冲突

**场景：** 多人同时创建了 V3_0_5

**解决方案：**
1. 协商版本号，一人改为 V3_0_6
2. 提交前检查远程仓库最新版本

---

## 📁 目录结构

```
backend/src/main/resources/db/
├── migration/                    # Flyway 迁移目录（仅此目录有效）
│   ├── V1__user_employee_fields.sql
│   ├── V2__department_deleted.sql
│   ├── V2_1__auth_tables.sql
│   ├── V2_2__position_fields.sql
│   ├── V2_3__department_name_fix.sql
│   ├── V2_4__position_name_fix.sql
│   ├── V2_5__employee_address_fields.sql
│   ├── V2_6__employee_education_fields.sql
│   ├── V3_0_1__employee_event.sql
│   ├── V3_0_2__employee_resign_date.sql
│   ├── V3_0_3__employee_work_info.sql
│   └── V3_0_4__employee_emergency_contact.sql
├── migration_archive/            # 归档目录（不执行）
│   └── schema.sql                # 初始化脚本（已废弃）
├── MIGRATION_README.md           # 详细使用文档
└── MIGRATION_RULES.md            # 本规则文件
```

---

## 🔒 Flyway 配置（application.yml）

```yaml
spring:
  flyway:
    enabled: true                    # 启用 Flyway
    locations: classpath:db/migration # 迁移脚本位置（固定）
    baseline-on-migrate: true        # 已有数据库时自动基线化
    baseline-version: 1              # 基线版本号
    validate-on-migrate: true        # 迁移前验证（强制）
    out-of-order: false              # 禁止乱序执行
    clean-disabled: true             # 禁用 clean（生产安全）
```

**配置说明：**
- `locations` 固定为 `classpath:db/migration`，不得修改
- `validate-on-migrate: true` 强制校验，防止文件被篡改
- `clean-disabled: true` 禁用危险操作

---

## 📚 相关文档

- **详细使用文档：** `backend/src/main/resources/db/MIGRATION_README.md`
- **验证清单：** `backend/FLYWAY_VERIFICATION.md`
- **项目规则：** `PROJECT_RULES.md` - "数据库迁移规则"章节
- **Flyway 官方文档：** https://flywaydb.org/documentation/

---

## 🎯 强制规则总结

| 规则 | 说明 |
|------|------|
| ✅ **仅允许 V/R 格式** | `V{version}__{desc}.sql` 或 `R__{desc}.sql` |
| ❌ **禁止非标准命名** | `migration_*.sql`、日期命名等 |
| ❌ **禁止修改已执行迁移** | 会导致 checksum mismatch |
| ✅ **版本号必须递增** | V1 → V2 → V2_1 → V3_0_1 |
| ✅ **必须支持幂等性** | 使用 `IF NOT EXISTS` 等条件判断 |
| ✅ **合并前本地验证** | 查看 `flyway_schema_history` 表 |
| ❌ **禁止直接修改数据库** | 所有变更必须通过迁移脚本 |

---

**违反上述规则的方案一律视为无效！**

---

**最后更新：** 2026-01-23  
**维护者：** HRMS 开发团队
