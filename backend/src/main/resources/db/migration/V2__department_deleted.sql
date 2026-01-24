-- HRMS Core 数据库迁移脚本 v2 (2026-01-16)
-- 功能：为 sys_department 表添加 deleted 字段（逻辑删除）
-- 说明：本脚本可重复执行，如果字段已存在则跳过

USE hrms_db;

-- ============================================
-- 补齐 sys_department 表字段
-- ============================================

SET @dbname = DATABASE();
SET @tablename = 'sys_department';

-- 添加 deleted 字段（如果不存在）
SET @columnname = 'deleted';
SET @preparedStatement = (SELECT IF(
    (
        SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
        WHERE
            (TABLE_SCHEMA = @dbname)
            AND (TABLE_NAME = @tablename)
            AND (COLUMN_NAME = @columnname)
    ) > 0,
    'SELECT 1',
    CONCAT('ALTER TABLE ', @tablename, ' ADD COLUMN ', @columnname, ' INT DEFAULT 0 COMMENT ''逻辑删除：0-未删除，1-已删除''')
));
PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;

-- 迁移完成
SELECT 'Migration v2 completed: deleted field added to sys_department or already exists.' AS result;
