# HRMS 数据库脚本说明

本目录用于维护 HRMS 项目的数据库结构。

----------------------------------

## 文件类型说明

### 1️⃣ schema.sql
- 用于全新环境
- 包含所有核心表的 CREATE TABLE
- 可直接 DROP + CREATE

### 2️⃣ migration_xxx.sql
- 用于已有环境
- 只做字段补齐 / 结构调整
- 必须可重复执行

----------------------------------

## 推荐执行顺序

### 全新环境
1. 创建数据库 hrms_db
2. 执行 schema.sql
3. （可选）执行初始化数据脚本

### 已有环境
1. 确认当前表结构
2. 执行最新 migration_xxx.sql
3. 重启后端服务

---

## 强制规则

- 实体字段变化 → 必须有 migration
- 禁止通过删实体字段解决 Unknown column
- 禁止在生产环境使用 DROP TABLE

---

## 常见错误处理

### Unknown column xxx
说明：实体字段 > 表字段  
处理：补字段（ALTER TABLE）

### Table doesn't exist
说明：未执行 schema.sql  
处理：创建表

---

数据库结构是系统稳定的基础，请优先保证一致性。