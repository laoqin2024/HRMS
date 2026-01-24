-- HRMS Core 数据库迁移脚本 V3.0.6 (2026-01-23)
-- 功能：枚举字段兜底修正 - 清理非法值和 NULL 值
-- 说明：本脚本为 V3.0.5 的增量补充，确保数据完整性

-- ============================================
-- 第一步：修正非法值和 NULL 值
-- ============================================

-- 1. 修正 gender 字段（不在 0,1,2 范围或为 NULL 的设为 0）
UPDATE sys_employee 
SET gender = 0
WHERE gender IS NULL OR gender NOT IN (0, 1, 2);

-- 2. 修正 employment_type 字段（不在 1,2,3,4,5 范围或为 NULL 的设为 1）
UPDATE sys_employee 
SET employment_type = 1
WHERE employment_type IS NULL OR employment_type NOT IN (1, 2, 3, 4, 5);

-- 3. 修正 status 字段（不在 1,2,3,4 范围或为 NULL 的设为 1）
UPDATE sys_employee 
SET status = 1
WHERE status IS NULL OR status NOT IN (1, 2, 3, 4);

-- ============================================
-- 第二步：验证数据完整性（统计非法值）
-- ============================================

-- 统计非法 gender 值（预期：0）
SELECT 
    'gender' AS field_name,
    COUNT(*) AS illegal_count,
    'Expected: 0' AS expected
FROM sys_employee 
WHERE gender NOT IN (0, 1, 2);

-- 统计非法 employment_type 值（预期：0）
SELECT 
    'employment_type' AS field_name,
    COUNT(*) AS illegal_count,
    'Expected: 0' AS expected
FROM sys_employee 
WHERE employment_type NOT IN (1, 2, 3, 4, 5);

-- 统计非法 status 值（预期：0）
SELECT 
    'status' AS field_name,
    COUNT(*) AS illegal_count,
    'Expected: 0' AS expected
FROM sys_employee 
WHERE status NOT IN (1, 2, 3, 4);

-- ============================================
-- 迁移完成
-- ============================================
SELECT 'Migration V3.0.6 completed: Employee enum fields finalized - all illegal values cleaned (idempotent).' AS result;
