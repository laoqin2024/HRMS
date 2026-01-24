-- HRMS Core 数据库迁移脚本 V3.0.7 (2026-01-23)
-- 功能：education 和 marital_status 枚举收敛（VARCHAR → TINYINT）
-- 说明：按照 V3.0.5 同样规范，先清洗数据再改类型

SET @db := DATABASE();
SET @table := 'sys_employee';

-- ============================================
-- 第一步：检查表是否存在
-- ============================================
SET @tableExists := (
  SELECT COUNT(1)
  FROM INFORMATION_SCHEMA.TABLES
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = @table
);

SET @stmt := (SELECT IF(
  @tableExists = 1,
  'SELECT ''[V3.0.7] table sys_employee exists'' AS result',
  'SELECT ''[V3.0.7] table sys_employee NOT FOUND, skip migration'' AS result'
));
PREPARE s0 FROM @stmt; EXECUTE s0; DEALLOCATE PREPARE s0;

-- ============================================
-- 第二步：处理 education 字段
-- ============================================

-- 2.1 添加列（如果不存在）
SET @col := 'education';
SET @colExists := (
  SELECT COUNT(1)
  FROM INFORMATION_SCHEMA.COLUMNS
  WHERE TABLE_SCHEMA=@db AND TABLE_NAME=@table AND COLUMN_NAME=@col
);

SET @stmt := (SELECT IF(
  @tableExists=1 AND @colExists=0,
  CONCAT('ALTER TABLE `', @table, '` ADD COLUMN `education` TINYINT NOT NULL DEFAULT 0 COMMENT ''学历：0-未知，1-初中及以下，2-高中/中专，3-大专，4-本科，5-硕士，6-博士'''),
  'SELECT ''[V3.0.7] column education exists'' AS result'
));
PREPARE s1 FROM @stmt; EXECUTE s1; DEALLOCATE PREPARE s1;

-- 2.2 清洗 education 数据（VARCHAR → code）
SET @stmt := (SELECT IF(
  @tableExists=1 AND @colExists=1,
  CONCAT(
    'UPDATE `', @table, '` SET `education` = CASE\n',
    '  WHEN CAST(`education` AS CHAR) IN (''初中'',''初中及以下'',''1'') THEN 1\n',
    '  WHEN CAST(`education` AS CHAR) IN (''高中'',''中专'',''高中/中专'',''2'') THEN 2\n',
    '  WHEN CAST(`education` AS CHAR) IN (''大专'',''3'') THEN 3\n',
    '  WHEN CAST(`education` AS CHAR) IN (''本科'',''4'') THEN 4\n',
    '  WHEN CAST(`education` AS CHAR) IN (''硕士'',''研究生'',''5'') THEN 5\n',
    '  WHEN CAST(`education` AS CHAR) IN (''博士'',''6'') THEN 6\n',
    '  WHEN CAST(`education` AS CHAR) IS NULL OR CAST(`education` AS CHAR) IN ('''',''未知'',''0'') THEN 0\n',
    '  ELSE 0\n',
    'END\n',
    'WHERE CAST(`education` AS CHAR) IS NULL\n',
    '   OR CAST(`education` AS CHAR) NOT REGEXP ''^(0|1|2|3|4|5|6)$'''
  ),
  'SELECT ''[V3.0.7] skip education cleanup (no column)'' AS result'
));
PREPARE s2 FROM @stmt; EXECUTE s2; DEALLOCATE PREPARE s2;

-- 2.3 统一字段类型
SET @stmt := (SELECT IF(
  @tableExists=1,
  CONCAT('ALTER TABLE `', @table, '` MODIFY COLUMN `education` TINYINT NOT NULL DEFAULT 0 COMMENT ''学历：0-未知，1-初中及以下，2-高中/中专，3-大专，4-本科，5-硕士，6-博士'''),
  'SELECT ''[V3.0.7] skip education modify'' AS result'
));
PREPARE s3 FROM @stmt; EXECUTE s3; DEALLOCATE PREPARE s3;

-- ============================================
-- 第三步：处理 marital_status 字段
-- ============================================

-- 3.1 添加列（如果不存在）
SET @col := 'marital_status';
SET @colExists := (
  SELECT COUNT(1)
  FROM INFORMATION_SCHEMA.COLUMNS
  WHERE TABLE_SCHEMA=@db AND TABLE_NAME=@table AND COLUMN_NAME=@col
);

SET @stmt := (SELECT IF(
  @tableExists=1 AND @colExists=0,
  CONCAT('ALTER TABLE `', @table, '` ADD COLUMN `marital_status` TINYINT NOT NULL DEFAULT 0 COMMENT ''婚姻状况：0-未知，1-未婚，2-已婚，3-离异，4-丧偶'''),
  'SELECT ''[V3.0.7] column marital_status exists'' AS result'
));
PREPARE s4 FROM @stmt; EXECUTE s4; DEALLOCATE PREPARE s4;

-- 3.2 清洗 marital_status 数据（VARCHAR → code）
SET @stmt := (SELECT IF(
  @tableExists=1 AND @colExists=1,
  CONCAT(
    'UPDATE `', @table, '` SET `marital_status` = CASE\n',
    '  WHEN CAST(`marital_status` AS CHAR) IN (''未婚'',''1'') THEN 1\n',
    '  WHEN CAST(`marital_status` AS CHAR) IN (''已婚'',''2'') THEN 2\n',
    '  WHEN CAST(`marital_status` AS CHAR) IN (''离异'',''离婚'',''3'') THEN 3\n',
    '  WHEN CAST(`marital_status` AS CHAR) IN (''丧偶'',''4'') THEN 4\n',
    '  WHEN CAST(`marital_status` AS CHAR) IS NULL OR CAST(`marital_status` AS CHAR) IN ('''',''未知'',''0'') THEN 0\n',
    '  ELSE 0\n',
    'END\n',
    'WHERE CAST(`marital_status` AS CHAR) IS NULL\n',
    '   OR CAST(`marital_status` AS CHAR) NOT REGEXP ''^(0|1|2|3|4)$'''
  ),
  'SELECT ''[V3.0.7] skip marital_status cleanup (no column)'' AS result'
));
PREPARE s5 FROM @stmt; EXECUTE s5; DEALLOCATE PREPARE s5;

-- 3.3 统一字段类型
SET @stmt := (SELECT IF(
  @tableExists=1,
  CONCAT('ALTER TABLE `', @table, '` MODIFY COLUMN `marital_status` TINYINT NOT NULL DEFAULT 0 COMMENT ''婚姻状况：0-未知，1-未婚，2-已婚，3-离异，4-丧偶'''),
  'SELECT ''[V3.0.7] skip marital_status modify'' AS result'
));
PREPARE s6 FROM @stmt; EXECUTE s6; DEALLOCATE PREPARE s6;

-- ============================================
-- 第四步：验证数据完整性
-- ============================================

-- 统计非法 education 值（预期：0）
SELECT 
    'education' AS field_name,
    COUNT(*) AS illegal_count,
    'Expected: 0' AS expected
FROM sys_employee 
WHERE education NOT IN (0, 1, 2, 3, 4, 5, 6);

-- 统计非法 marital_status 值（预期：0）
SELECT 
    'marital_status' AS field_name,
    COUNT(*) AS illegal_count,
    'Expected: 0' AS expected
FROM sys_employee 
WHERE marital_status NOT IN (0, 1, 2, 3, 4);

-- ============================================
-- 迁移完成
-- ============================================
SELECT 'Migration V3.0.7 completed: education and marital_status normalized to TINYINT with data cleanup (idempotent).' AS result;
