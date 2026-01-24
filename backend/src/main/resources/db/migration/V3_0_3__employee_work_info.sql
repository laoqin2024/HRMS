-- HRMS Core 数据库迁移脚本 V3.0.3 (2026-01-22)
-- 功能：为 sys_employee 表添加工作信息字段（supervisor_id, employment_type, work_location）
-- 说明：补齐工作信息字段，支持完整的员工管理

USE hrms_db;

SET @dbname = DATABASE();
SET @tablename = 'sys_employee';

-- 添加 supervisor_id 字段（直属上级）
SET @columnname = 'supervisor_id';
SET @columndefinition = 'BIGINT NULL COMMENT ''直属上级ID''';
SET @afterColumn = 'position_id';

SET @preparedStatement = (SELECT IF(
    (
        SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = @dbname 
          AND TABLE_NAME = @tablename 
          AND COLUMN_NAME = @columnname
    ) = 0,
    CONCAT('ALTER TABLE ', @tablename, ' ADD COLUMN ', @columnname, ' ', @columndefinition, ' AFTER ', @afterColumn),
    'SELECT ''Column supervisor_id already exists'' AS result'
));

PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;

-- 添加 employment_type 字段（用工类型）
SET @columnname = 'employment_type';
SET @columndefinition = 'TINYINT NULL COMMENT ''用工类型：1-全职，2-兼职，3-实习，4-外包，5-劳务''';
SET @afterColumn = 'hire_date';

SET @preparedStatement = (SELECT IF(
    (
        SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = @dbname 
          AND TABLE_NAME = @tablename 
          AND COLUMN_NAME = @columnname
    ) = 0,
    CONCAT('ALTER TABLE ', @tablename, ' ADD COLUMN ', @columnname, ' ', @columndefinition, ' AFTER ', @afterColumn),
    'SELECT ''Column employment_type already exists'' AS result'
));

PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;

-- 添加 work_location 字段（工作地点）
SET @columnname = 'work_location';
SET @columndefinition = 'VARCHAR(100) NULL COMMENT ''工作地点''';
SET @afterColumn = 'status';

SET @preparedStatement = (SELECT IF(
    (
        SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = @dbname 
          AND TABLE_NAME = @tablename 
          AND COLUMN_NAME = @columnname
    ) = 0,
    CONCAT('ALTER TABLE ', @tablename, ' ADD COLUMN ', @columnname, ' ', @columndefinition, ' AFTER ', @afterColumn),
    'SELECT ''Column work_location already exists'' AS result'
));

PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;

-- 迁移完成
SELECT 'Migration V3.0.3 completed: sys_employee work info fields (supervisor_id, employment_type, work_location) added (idempotent).' AS result;
