-- HRMS Core 数据库迁移脚本 v8 (2026-01-20)
-- 功能：为 sys_employee 添加学历相关字段（education, marital_status, 毕业院校、毕业时间、专业）
-- 说明：本脚本可重复执行，如果字段已存在则跳过

USE hrms_db;

SET @dbname = DATABASE();
SET @tablename = 'sys_employee';

-- 添加 education 字段（学历）
SET @columnname = 'education';
SET @columndefinition = 'VARCHAR(20) NULL COMMENT ''学历''';
SET @afterColumn = 'status';
SET @preparedStatement = (SELECT IF(
    (
        SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = @tablename AND COLUMN_NAME = @columnname
    ) = 0,
    CONCAT('ALTER TABLE ', @tablename, ' ADD COLUMN ', @columnname, ' ', @columndefinition, ' AFTER ', @afterColumn),
    'SELECT 1'
));
PREPARE alterIfExists FROM @preparedStatement;
EXECUTE alterIfExists;
DEALLOCATE PREPARE alterIfExists;

-- 添加 marital_status 字段（婚姻状况）
SET @columnname = 'marital_status';
SET @columndefinition = 'VARCHAR(20) NULL COMMENT ''婚姻状况''';
SET @afterColumn = 'education';
SET @preparedStatement = (SELECT IF(
    (
        SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = @tablename AND COLUMN_NAME = @columnname
    ) = 0,
    CONCAT('ALTER TABLE ', @tablename, ' ADD COLUMN ', @columnname, ' ', @columndefinition, ' AFTER ', @afterColumn),
    'SELECT 1'
));
PREPARE alterIfExists FROM @preparedStatement;
EXECUTE alterIfExists;
DEALLOCATE PREPARE alterIfExists;

-- 添加 graduation_school 字段（毕业院校）
SET @columnname = 'graduation_school';
SET @columndefinition = 'VARCHAR(100) NULL COMMENT ''毕业院校''';
SET @afterColumn = 'marital_status';
SET @preparedStatement = (SELECT IF(
    (
        SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = @tablename AND COLUMN_NAME = @columnname
    ) = 0,
    CONCAT('ALTER TABLE ', @tablename, ' ADD COLUMN ', @columnname, ' ', @columndefinition, ' AFTER ', @afterColumn),
    'SELECT 1'
));
PREPARE alterIfExists FROM @preparedStatement;
EXECUTE alterIfExists;
DEALLOCATE PREPARE alterIfExists;

-- 添加 graduation_date 字段（毕业时间）
SET @columnname = 'graduation_date';
SET @columndefinition = 'DATE NULL COMMENT ''毕业时间''';
SET @afterColumn = 'graduation_school';
SET @preparedStatement = (SELECT IF(
    (
        SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = @tablename AND COLUMN_NAME = @columnname
    ) = 0,
    CONCAT('ALTER TABLE ', @tablename, ' ADD COLUMN ', @columnname, ' ', @columndefinition, ' AFTER ', @afterColumn),
    'SELECT 1'
));
PREPARE alterIfExists FROM @preparedStatement;
EXECUTE alterIfExists;
DEALLOCATE PREPARE alterIfExists;

-- 添加 major 字段（专业）
SET @columnname = 'major';
SET @columndefinition = 'VARCHAR(100) NULL COMMENT ''专业''';
SET @afterColumn = 'graduation_date';
SET @preparedStatement = (SELECT IF(
    (
        SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = @tablename AND COLUMN_NAME = @columnname
    ) = 0,
    CONCAT('ALTER TABLE ', @tablename, ' ADD COLUMN ', @columnname, ' ', @columndefinition, ' AFTER ', @afterColumn),
    'SELECT 1'
));
PREPARE alterIfExists FROM @preparedStatement;
EXECUTE alterIfExists;
DEALLOCATE PREPARE alterIfExists;

-- 迁移完成
SELECT 'Migration v8 completed: sys_employee education fields (education, marital_status, graduation_school, graduation_date, major) added (idempotent).' AS result;
