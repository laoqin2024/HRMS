# 数据库迁移规范（Flyway）

## 📋 概述

本项目使用 **Flyway** 进行数据库版本管理和迁移。所有数据库结构变更必须通过迁移脚本完成，严禁直接修改数据库。

---

## 🚀 Flyway 配置

### 依赖（已配置）
```xml
<dependency>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-core</artifactId>
</dependency>
<dependency>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-mysql</artifactId>
</dependency>
```

### 配置文件（application.yml）
```yaml
spring:
  flyway:
    enabled: true                    # 启用 Flyway
    locations: classpath:db/migration # 迁移脚本位置
    baseline-on-migrate: true        # 已有数据库时自动基线化
    baseline-version: 1              # 基线版本号
    validate-on-migrate: true        # 迁移前验证
    out-of-order: false              # 禁止乱序执行
    clean-disabled: true             # 禁用 clean（生产安全）
```

---

## 📁 迁移文件命名规则

### ✅ 标准格式（必须遵守）

#### 1. 版本迁移（Versioned Migration）
```
V{version}__{description}.sql
```

**示例：**
- `V1__user_employee_fields.sql` - 初始字段补齐
- `V2_1__auth_tables.sql` - 认证表
- `V3_0_2__employee_resign_date.sql` - 员工离职日期字段
- `V3_0_4__employee_emergency_contact.sql` - 紧急联系人字段

**版本号规则：**
- 主版本：`V1`, `V2`, `V3`
- 次版本：`V2_1`, `V2_2`, `V2_3`
- 修订版本：`V3_0_1`, `V3_0_2`, `V3_0_3`
- **必须递增**，不能重复
- 使用 `_` 分隔版本号，使用 `__`（双下划线）分隔版本号和描述

#### 2. 可重复迁移（Repeatable Migration）
```
R__{description}.sql
```

**示例：**
- `R__views.sql` - 视图定义
- `R__stored_procedures.sql` - 存储过程

**特点：**
- 每次 checksum 变化时重新执行
- 用于视图、存储过程、函数等可重复执行的对象

---

## ❌ 禁止的命名格式

**以下格式已废弃，严禁使用：**
- ❌ `migration_v1_20260116.sql`
- ❌ `migration_v2_0_auth.sql`
- ❌ `schema.sql`（初始化脚本应拆分为 V1 迁移）
- ❌ 任何不符合 `V{version}__{desc}.sql` 或 `R__{desc}.sql` 的格式

---

## 📝 新增迁移步骤

### 1. 确定版本号
查看 `db/migration` 目录，找到最新版本号并递增：
```bash
ls backend/src/main/resources/db/migration/ | grep "^V" | sort -V | tail -1
# 输出：V3_0_4__employee_emergency_contact.sql
# 下一个版本：V3_0_5
```

### 2. 创建迁移文件
```bash
# 在 backend/src/main/resources/db/migration/ 目录下创建
touch V3_0_5__your_feature_description.sql
```

### 3. 编写迁移脚本

**模板（幂等性）：**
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
- ✅ 添加清晰的注释说明功能
- ✅ 使用 `USE hrms_db;` 明确数据库
- ✅ 最后输出成功消息

### 4. 本地验证

#### 方式 1：启动应用验证
```bash
cd backend
mvn spring-boot:run
```

**查看日志：**
```
Flyway Community Edition 9.x.x by Redgate
Database: jdbc:mysql://localhost:3306/hrms_db (MySQL 8.0)
Successfully validated 12 migrations (execution time 00:00.015s)
Current version of schema `hrms_db`: 3.0.4
Migrating schema `hrms_db` to version "3.0.5 - your feature description"
Successfully applied 1 migration to schema `hrms_db` (execution time 00:00.123s)
```

#### 方式 2：查看 flyway_schema_history 表
```sql
SELECT * FROM flyway_schema_history ORDER BY installed_rank DESC LIMIT 5;
```

**输出示例：**
```
| installed_rank | version | description                  | type | script                                    | checksum    | installed_by | installed_on        | execution_time | success |
|----------------|---------|------------------------------|------|-------------------------------------------|-------------|--------------|---------------------|----------------|---------|
| 12             | 3.0.5   | your feature description     | SQL  | V3_0_5__your_feature_description.sql      | 1234567890  | root         | 2026-01-23 10:00:00 | 123            | 1       |
| 11             | 3.0.4   | employee emergency contact   | SQL  | V3_0_4__employee_emergency_contact.sql    | 987654321   | root         | 2026-01-22 16:15:00 | 98             | 1       |
```

---

## 🔍 常见场景

### 添加字段
```sql
ALTER TABLE sys_employee 
  ADD COLUMN new_field VARCHAR(100) NULL COMMENT '新字段' AFTER existing_field;
```

### 修改字段类型
```sql
ALTER TABLE sys_employee 
  MODIFY COLUMN status INT NULL COMMENT '员工状态：1-在职，2-试用，3-停薪留职，4-离职';
```

### 重命名字段
```sql
ALTER TABLE sys_position 
  CHANGE COLUMN dept_id department_id BIGINT COMMENT '部门ID';
```

### 创建表
```sql
CREATE TABLE IF NOT EXISTS sys_new_table (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    name VARCHAR(100) NOT NULL COMMENT '名称',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='新表';
```

### 数据迁移
```sql
-- 将旧状态值转换为新状态值
UPDATE sys_employee SET status = 1 WHERE status = '在职';
UPDATE sys_employee SET status = 4 WHERE status = '离职';
```

---

## ⚠️ 注意事项

### 1. 版本号管理
- ✅ 版本号必须递增，不能跳跃
- ✅ 已执行的迁移不能修改（checksum 会校验失败）
- ✅ 如需修复，创建新的迁移脚本

### 2. 幂等性
- ✅ 所有迁移脚本必须支持重复执行
- ✅ 使用 `IF NOT EXISTS`、`IF EXISTS` 等条件判断
- ✅ 避免 `DROP TABLE` 等破坏性操作

### 3. 团队协作
- ✅ 合并 PR 前必须本地跑通迁移
- ✅ 多人同时开发时协调版本号
- ✅ 提交前检查 `flyway_schema_history` 表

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

**解决方案：**
```sql
-- 方案 1：修复 checksum（仅开发环境）
UPDATE flyway_schema_history 
SET checksum = NULL 
WHERE version = '3.0.4';

-- 方案 2：删除记录重新执行（仅开发环境）
DELETE FROM flyway_schema_history WHERE version = '3.0.4';
```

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

## 📚 参考资料

- [Flyway 官方文档](https://flywaydb.org/documentation/)
- [Flyway 命名规范](https://flywaydb.org/documentation/concepts/migrations#naming)
- [MySQL 迁移最佳实践](https://flywaydb.org/documentation/database/mysql)

---

## 🔒 项目规则（强制）

**所有开发人员必须遵守：**

1. ✅ 数据库变更必须通过 Flyway 迁移脚本
2. ✅ 迁移文件只能使用 `V{version}__{desc}.sql` 或 `R__{desc}.sql` 格式
3. ✅ 禁止直接修改数据库结构
4. ✅ 禁止修改已执行的迁移文件
5. ✅ 合并 PR 前必须本地验证迁移成功
6. ✅ 生产环境迁移前必须备份数据库

**违反规则将导致：**
- ❌ 数据库版本混乱
- ❌ 团队协作冲突
- ❌ 生产环境故障

---

**最后更新：** 2026-01-23  
**维护者：** HRMS 开发团队
