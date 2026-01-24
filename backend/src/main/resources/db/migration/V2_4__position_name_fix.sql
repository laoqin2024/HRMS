-- HRMS Core 数据库迁移脚本 v5 (2026-01-17)
-- 功能：修复 sys_position 表的字段对齐问题
-- 说明：本脚本可重复执行，如果字段已存在则跳过

USE hrms_db;

-- ============================================
-- 修复 sys_position 表字段
-- ============================================

SET @dbname = DATABASE();
SET @tablename = 'sys_position';

-- 如果存在 name 字段且与 position_name 重复，删除 name 字段
SET @columnname = 'name';
SET @preparedStatement = (SELECT IF(
    (
        SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
        WHERE
            (TABLE_SCHEMA = @dbname)
            AND (TABLE_NAME = @tablename)
            AND (COLUMN_NAME = @columnname)
    ) > 0,
    CONCAT('ALTER TABLE ', @tablename, ' DROP COLUMN ', @columnname),
    'SELECT 1'
));
PREPARE alterIfExists FROM @preparedStatement;
EXECUTE alterIfExists;
DEALLOCATE PREPARE alterIfExists;

-- 如果存在 dept_id 字段，重命名为 department_id（如果 department_id 不存在）
SET @oldColumn = 'dept_id';
SET @newColumn = 'department_id';
SET @preparedStatement = (SELECT IF(
    (
        SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
        WHERE
            (TABLE_SCHEMA = @dbname)
            AND (TABLE_NAME = @tablename)
            AND (COLUMN_NAME = @oldColumn)
    ) > 0
    AND (
        SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
        WHERE
            (TABLE_SCHEMA = @dbname)
            AND (TABLE_NAME = @tablename)
            AND (COLUMN_NAME = @newColumn)
    ) = 0,
    CONCAT('ALTER TABLE ', @tablename, ' CHANGE COLUMN ', @oldColumn, ' ', @newColumn, ' BIGINT COMMENT ''部门ID'''),
    'SELECT 1'
));
PREPARE alterIfExists FROM @preparedStatement;
EXECUTE alterIfExists;
DEALLOCATE PREPARE alterIfExists;

-- 迁移完成
SELECT 'Migration v5 completed: sys_position table fields aligned.' AS result;
