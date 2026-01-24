-- HRMS Core 数据库迁移脚本 v4 (2026-01-17)
-- 功能：修复 sys_department 表的字段问题
-- 说明：本脚本可重复执行，如果字段已不存在则跳过

USE hrms_db;

-- ============================================
-- 修复 sys_department 表字段
-- ============================================

SET @dbname = DATABASE();
SET @tablename = 'sys_department';

-- 如果存在 name 字段且与 dept_name 重复，删除 name 字段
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

-- 迁移完成
SELECT 'Migration v4 completed: name field removed from sys_department if it existed.' AS result;
