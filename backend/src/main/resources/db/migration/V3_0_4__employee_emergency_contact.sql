-- HRMS Core 数据库迁移脚本 V3.0.4 (2026-01-22)
-- 功能：为 sys_employee 表添加紧急联系人姓名和电话字段
-- 说明：补齐紧急联系人信息字段

USE hrms_db;

SET @dbname = DATABASE();
SET @tablename = 'sys_employee';

-- 添加 emergency_contact_name 字段（紧急联系人姓名）
SET @columnname = 'emergency_contact_name';
SET @columndefinition = 'VARCHAR(64) NULL COMMENT ''紧急联系人姓名''';
SET @afterColumn = 'mailing_address';

SET @preparedStatement = (SELECT IF(
    (
        SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = @dbname 
          AND TABLE_NAME = @tablename 
          AND COLUMN_NAME = @columnname
    ) = 0,
    CONCAT('ALTER TABLE ', @tablename, ' ADD COLUMN ', @columnname, ' ', @columndefinition, ' AFTER ', @afterColumn),
    'SELECT ''Column emergency_contact_name already exists'' AS result'
));

PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;

-- 添加 emergency_contact_phone 字段（紧急联系人电话）
SET @columnname = 'emergency_contact_phone';
SET @columndefinition = 'VARCHAR(32) NULL COMMENT ''紧急联系人电话''';
SET @afterColumn = 'emergency_contact_name';

SET @preparedStatement = (SELECT IF(
    (
        SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = @dbname 
          AND TABLE_NAME = @tablename 
          AND COLUMN_NAME = @columnname
    ) = 0,
    CONCAT('ALTER TABLE ', @tablename, ' ADD COLUMN ', @columnname, ' ', @columndefinition, ' AFTER ', @afterColumn),
    'SELECT ''Column emergency_contact_phone already exists'' AS result'
));

PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;

-- 迁移完成
SELECT 'Migration V3.0.4 completed: sys_employee emergency contact fields (emergency_contact_name, emergency_contact_phone) added (idempotent).' AS result;
