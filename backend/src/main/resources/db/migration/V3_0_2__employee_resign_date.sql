-- HRMS Core 数据库迁移脚本 V3.0.2 (2026-01-22)
-- 功能：为 sys_employee 表添加 resign_date 字段
-- 说明：补齐离职日期字段，支持离职事件完整记录

USE hrms_db;

-- 检查字段是否已存在，避免重复添加
SET @dbname = DATABASE();
SET @tablename = 'sys_employee';
SET @columnname = 'resign_date';
SET @columndefinition = 'DATE NULL COMMENT ''离职日期''';
SET @afterColumn = 'status';

SET @preparedStatement = (SELECT IF(
    (
        SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = @dbname 
          AND TABLE_NAME = @tablename 
          AND COLUMN_NAME = @columnname
    ) = 0,
    CONCAT('ALTER TABLE ', @tablename, ' ADD COLUMN ', @columnname, ' ', @columndefinition, ' AFTER ', @afterColumn),
    'SELECT ''Column resign_date already exists'' AS result'
));

PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;

-- 迁移完成
SELECT 'Migration V3.0.2 completed: sys_employee.resign_date field added (idempotent).' AS result;
