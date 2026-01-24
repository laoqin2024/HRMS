-- HRMS Core 数据库迁移脚本 v3 (2026-01-16)
-- 功能：为 sys_position 表添加缺失字段
-- 说明：本脚本可重复执行，如果字段已存在则跳过

USE hrms_db;

-- ============================================
-- 补齐 sys_position 表字段
-- ============================================

SET @dbname = DATABASE();
SET @tablename = 'sys_position';

-- 添加 department_id 字段（如果不存在）
SET @columnname = 'department_id';
SET @preparedStatement = (SELECT IF(
    (
        SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
        WHERE
            (TABLE_SCHEMA = @dbname)
            AND (TABLE_NAME = @tablename)
            AND (COLUMN_NAME = @columnname)
    ) > 0,
    'SELECT 1',
    CONCAT('ALTER TABLE ', @tablename, ' ADD COLUMN ', @columnname, ' BIGINT COMMENT ''部门ID''')
));
PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;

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
SELECT 'Migration v3 completed: department_id and deleted fields added to sys_position or already exist.' AS result;
