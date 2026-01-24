# Flyway 启动验证清单

## ✅ 验证步骤

### 1. 检查依赖是否添加成功

```bash
cd backend
mvn dependency:tree | grep flyway
```

**预期输出：**
```
[INFO] +- org.flywaydb:flyway-core:jar:9.x.x:compile
[INFO] +- org.flywaydb:flyway-mysql:jar:9.x.x:compile
```

---

### 2. 启动后端应用

```bash
cd backend
mvn clean spring-boot:run
```

**查看启动日志，寻找 Flyway 相关输出：**

```
Flyway Community Edition 9.x.x by Redgate
Database: jdbc:mysql://localhost:3306/hrms_db (MySQL 8.0)
Successfully validated 12 migrations (execution time 00:00.015s)
Current version of schema `hrms_db`: 3.0.4
Migrating schema `hrms_db` to version "3.0.4 - employee emergency contact"
Successfully applied 1 migration to schema `hrms_db` (execution time 00:00.123s)
```

**关键信息：**
- ✅ `Successfully validated X migrations` - 迁移文件验证成功
- ✅ `Current version of schema` - 当前数据库版本
- ✅ `Successfully applied X migration` - 成功应用迁移

---

### 3. 检查 flyway_schema_history 表

连接数据库执行：

```sql
USE hrms_db;

-- 查看迁移历史
SELECT 
    installed_rank,
    version,
    description,
    type,
    script,
    installed_on,
    execution_time,
    success
FROM flyway_schema_history
ORDER BY installed_rank DESC
LIMIT 10;
```

**预期输出：**
```
| installed_rank | version | description                  | type | script                                    | installed_on        | execution_time | success |
|----------------|---------|------------------------------|------|-------------------------------------------|---------------------|----------------|---------|
| 12             | 3.0.4   | employee emergency contact   | SQL  | V3_0_4__employee_emergency_contact.sql    | 2026-01-23 08:56:00 | 98             | 1       |
| 11             | 3.0.3   | employee work info           | SQL  | V3_0_3__employee_work_info.sql            | 2026-01-22 14:53:00 | 156            | 1       |
| 10             | 3.0.2   | employee resign date         | SQL  | V3_0_2__employee_resign_date.sql          | 2026-01-22 14:08:00 | 87             | 1       |
| 9              | 3.0.1   | employee event               | SQL  | V3_0_1__employee_event.sql                | 2026-01-22 13:57:00 | 123            | 1       |
| 8              | 2.6     | employee education fields    | SQL  | V2_6__employee_education_fields.sql       | 2026-01-22 13:24:00 | 234            | 1       |
| 7              | 2.5     | employee address fields      | SQL  | V2_5__employee_address_fields.sql         | 2026-01-19 16:39:00 | 456            | 1       |
| 6              | 2.4     | position name fix            | SQL  | V2_4__position_name_fix.sql               | 2026-01-17 09:43:00 | 67             | 1       |
| 5              | 2.3     | department name fix          | SQL  | V2_3__department_name_fix.sql             | 2026-01-17 09:32:00 | 54             | 1       |
| 4              | 2.2     | position fields              | SQL  | V2_2__position_fields.sql                 | 2026-01-17 09:03:00 | 89             | 1       |
| 3              | 2.1     | auth tables                  | SQL  | V2_1__auth_tables.sql                     | 2026-01-17 10:23:00 | 234            | 1       |
```

**验证点：**
- ✅ 所有迁移的 `success` 列为 `1`
- ✅ `installed_rank` 连续递增
- ✅ 版本号符合预期

---

### 4. 验证数据库结构

检查最新迁移是否生效：

```sql
-- 检查 emergency_contact_name 和 emergency_contact_phone 字段是否存在
SHOW COLUMNS FROM sys_employee LIKE 'emergency_contact%';
```

**预期输出：**
```
| Field                      | Type         | Null | Key | Default | Extra |
|----------------------------|--------------|------|-----|---------|-------|
| emergency_contact_name     | varchar(64)  | YES  |     | NULL    |       |
| emergency_contact_phone    | varchar(32)  | YES  |     | NULL    |       |
| emergency_contact_address  | varchar(255) | YES  |     | NULL    |       |
```

---

### 5. 测试 API 接口

```bash
# 测试员工列表接口
curl http://localhost:8080/api/employee/list
```

**预期结果：**
- ✅ 返回 200 状态码
- ✅ 响应包含员工数据
- ✅ 无 500 错误

---

## ❌ 常见问题排查

### 问题 1：启动时没有 Flyway 日志

**可能原因：**
- Flyway 依赖未添加
- `spring.flyway.enabled` 未设置为 `true`

**解决方案：**
1. 检查 `pom.xml` 是否包含 Flyway 依赖
2. 检查 `application.yml` 中 `spring.flyway.enabled: true`
3. 重新编译：`mvn clean install`

---

### 问题 2：Flyway 报错 "Found non-empty schema"

**错误信息：**
```
Found non-empty schema(s) `hrms_db` but no schema history table. 
Use baseline() or set baselineOnMigrate to true to initialize the schema history table.
```

**原因：** 数据库已有表，但没有 `flyway_schema_history` 表

**解决方案：**
已在 `application.yml` 中配置 `baseline-on-migrate: true`，重启应用即可自动创建基线。

---

### 问题 3：Checksum 校验失败

**错误信息：**
```
Migration checksum mismatch for migration version 3.0.4
```

**原因：** 已执行的迁移文件被修改

**解决方案（仅开发环境）：**
```sql
-- 删除失败的迁移记录
DELETE FROM flyway_schema_history WHERE version = '3.0.4';

-- 或修复 checksum
UPDATE flyway_schema_history SET checksum = NULL WHERE version = '3.0.4';
```

然后重启应用。

---

### 问题 4：迁移文件未被识别

**可能原因：**
- 文件命名不符合 Flyway 规范
- 文件不在 `db/migration` 目录

**解决方案：**
1. 检查文件名是否符合 `V{version}__{desc}.sql` 格式
2. 确认文件在 `backend/src/main/resources/db/migration/` 目录
3. 检查 `application.yml` 中 `locations: classpath:db/migration`

---

## 📊 验证成功标志

当以下所有条件满足时，Flyway 启用成功：

- ✅ 启动日志出现 Flyway 相关信息
- ✅ `flyway_schema_history` 表存在且有记录
- ✅ 所有迁移的 `success = 1`
- ✅ 数据库结构与迁移脚本一致
- ✅ API 接口正常返回 200

---

## 🎯 下一步

Flyway 启用成功后：

1. ✅ 所有数据库变更必须通过迁移脚本
2. ✅ 新增字段时创建新的 V{version} 迁移文件
3. ✅ 提交代码前确保迁移在本地验证通过
4. ✅ 团队成员拉取代码后自动应用迁移

---

**验证完成日期：** _____________  
**验证人：** _____________  
**备注：** _____________
