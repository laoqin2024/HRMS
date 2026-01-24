-- HRMS Core 数据库迁移脚本 V3.0.5 (2026-01-23)
-- 功能：统一员工枚举字段（gender/employment_type/status）为 TINYINT 类型，并清洗历史数据
-- 设计目标：
-- 1) Flyway 可执行（不依赖 USE 语句；使用当前连接的 DATABASE()）
-- 2) 幂等：可重复执行；若列已存在且类型已正确，重复执行不会报错
-- 3) 先清洗数据，再改字段类型，避免 VARCHAR -> TINYINT 转换失败

SET @db := DATABASE();
SET @table := 'sys_employee';

-- ============
-- 0. 基础检查
-- ============
SET @tableExists := (
  SELECT COUNT(1)
  FROM INFORMATION_SCHEMA.TABLES
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = @table
);

SET @stmt := (SELECT IF(
  @tableExists = 1,
  'SELECT ''[V3.0.5] table sys_employee exists'' AS result',
  'SELECT ''[V3.0.5] table sys_employee NOT FOUND, skip migration'' AS result'
));
PREPARE s0 FROM @stmt; EXECUTE s0; DEALLOCATE PREPARE s0;

-- 若表不存在，后续所有语句都应跳过（通过动态 SQL 控制）

-- ============================================
-- 1) 若缺列则补列（尽量不影响现有系统）
--    注意：如果你的 sys_employee 一定存在这些列，这部分也不会造成副作用
-- ============================================

-- 1.1 gender
SET @col := 'gender';
SET @colExists := (
  SELECT COUNT(1)
  FROM INFORMATION_SCHEMA.COLUMNS
  WHERE TABLE_SCHEMA=@db AND TABLE_NAME=@table AND COLUMN_NAME=@col
);
SET @stmt := (SELECT IF(
  @tableExists=1 AND @colExists=0,
  CONCAT('ALTER TABLE `', @table, '` ADD COLUMN `gender` TINYINT NOT NULL DEFAULT 0 COMMENT ''性别：0-未知，1-男，2-女'''),
  'SELECT ''[V3.0.5] column gender exists'' AS result'
));
PREPARE s1 FROM @stmt; EXECUTE s1; DEALLOCATE PREPARE s1;

-- 1.2 employment_type
SET @col := 'employment_type';
SET @colExists := (
  SELECT COUNT(1)
  FROM INFORMATION_SCHEMA.COLUMNS
  WHERE TABLE_SCHEMA=@db AND TABLE_NAME=@table AND COLUMN_NAME=@col
);
SET @stmt := (SELECT IF(
  @tableExists=1 AND @colExists=0,
  CONCAT('ALTER TABLE `', @table, '` ADD COLUMN `employment_type` TINYINT NOT NULL DEFAULT 1 COMMENT ''用工类型：1-全职，2-兼职，3-实习，4-外包，5-劳务派遣'''),
  'SELECT ''[V3.0.5] column employment_type exists'' AS result'
));
PREPARE s2 FROM @stmt; EXECUTE s2; DEALLOCATE PREPARE s2;

-- 1.3 status
SET @col := 'status';
SET @colExists := (
  SELECT COUNT(1)
  FROM INFORMATION_SCHEMA.COLUMNS
  WHERE TABLE_SCHEMA=@db AND TABLE_NAME=@table AND COLUMN_NAME=@col
);
SET @stmt := (SELECT IF(
  @tableExists=1 AND @colExists=0,
  CONCAT('ALTER TABLE `', @table, '` ADD COLUMN `status` TINYINT NOT NULL DEFAULT 1 COMMENT ''员工状态：1-在职，2-试用，3-停薪留职，4-离职'''),
  'SELECT ''[V3.0.5] column status exists'' AS result'
));
PREPARE s3 FROM @stmt; EXECUTE s3; DEALLOCATE PREPARE s3;

-- ============================================
-- 2) 数据清洗（无论原列是 VARCHAR/INT/TINYINT，都尽量归一为 0/1..）
--    说明：用动态 SQL 以便在表/列不存在时安全跳过
-- ============================================

-- 2.1 gender 清洗：0未知 1男 2女
SET @stmt := (SELECT IF(
  @tableExists=1 AND (SELECT COUNT(1) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME=@table AND COLUMN_NAME='gender')=1,
  CONCAT(
    'UPDATE `', @table, '`\n',
    'SET `gender` = CASE\n',
    '  WHEN CAST(`gender` AS CHAR) IN (''男'',''1'') THEN 1\n',
    '  WHEN CAST(`gender` AS CHAR) IN (''女'',''2'') THEN 2\n',
    '  WHEN CAST(`gender` AS CHAR) IS NULL OR CAST(`gender` AS CHAR) IN (''未知'',''0'','''') THEN 0\n',
    '  ELSE 0\n',
    'END\n',
    'WHERE CAST(`gender` AS CHAR) IS NULL\n',
    '   OR CAST(`gender` AS CHAR) NOT REGEXP ''^(0|1|2)$'''
  ),
  'SELECT ''[V3.0.5] skip gender cleanup (no column)'' AS result'
));
PREPARE s4 FROM @stmt; EXECUTE s4; DEALLOCATE PREPARE s4;

-- 2.2 employment_type 清洗：1..5（默认 1 全职）
SET @stmt := (SELECT IF(
  @tableExists=1 AND (SELECT COUNT(1) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME=@table AND COLUMN_NAME='employment_type')=1,
  CONCAT(
    'UPDATE `', @table, '`\n',
    'SET `employment_type` = CASE\n',
    '  WHEN CAST(`employment_type` AS CHAR) IN (''全职'',''1'') THEN 1\n',
    '  WHEN CAST(`employment_type` AS CHAR) IN (''兼职'',''2'') THEN 2\n',
    '  WHEN CAST(`employment_type` AS CHAR) IN (''实习'',''3'') THEN 3\n',
    '  WHEN CAST(`employment_type` AS CHAR) IN (''外包'',''4'') THEN 4\n',
    '  WHEN CAST(`employment_type` AS CHAR) IN (''劳务派遣'',''劳务'',''5'') THEN 5\n',
    '  WHEN CAST(`employment_type` AS CHAR) IS NULL OR CAST(`employment_type` AS CHAR) IN ('''',''未知'',''0'') THEN 1\n',
    '  ELSE 1\n',
    'END\n',
    'WHERE CAST(`employment_type` AS CHAR) IS NULL\n',
    '   OR CAST(`employment_type` AS CHAR) NOT REGEXP ''^(1|2|3|4|5)$'''
  ),
  'SELECT ''[V3.0.5] skip employment_type cleanup (no column)'' AS result'
));
PREPARE s5 FROM @stmt; EXECUTE s5; DEALLOCATE PREPARE s5;

-- 2.3 status 清洗：1..4（默认 1 在职）
SET @stmt := (SELECT IF(
  @tableExists=1 AND (SELECT COUNT(1) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME=@table AND COLUMN_NAME='status')=1,
  CONCAT(
    'UPDATE `', @table, '`\n',
    'SET `status` = CASE\n',
    '  WHEN CAST(`status` AS CHAR) IN (''在职'',''1'') THEN 1\n',
    '  WHEN CAST(`status` AS CHAR) IN (''试用'',''2'') THEN 2\n',
    '  WHEN CAST(`status` AS CHAR) IN (''停薪留职'',''3'') THEN 3\n',
    '  WHEN CAST(`status` AS CHAR) IN (''离职'',''4'') THEN 4\n',
    '  WHEN CAST(`status` AS CHAR) IS NULL OR CAST(`status` AS CHAR) IN ('''',''未知'',''0'') THEN 1\n',
    '  ELSE 1\n',
    'END\n',
    'WHERE CAST(`status` AS CHAR) IS NULL\n',
    '   OR CAST(`status` AS CHAR) NOT REGEXP ''^(1|2|3|4)$'''
  ),
  'SELECT ''[V3.0.5] skip status cleanup (no column)'' AS result'
));
PREPARE s6 FROM @stmt; EXECUTE s6; DEALLOCATE PREPARE s6;

-- ============================================
-- 3) 统一字段类型（重复执行安全；已是 TINYINT 也可重复 MODIFY）
--    注意：此处不再依赖 INFORMATION_SCHEMA 判断类型，直接 MODIFY 更稳更直观
-- ============================================

SET @stmt := (SELECT IF(
  @tableExists=1,
  CONCAT(
    'ALTER TABLE `', @table, '`\n',
    '  MODIFY COLUMN `gender` TINYINT NOT NULL DEFAULT 0 COMMENT ''性别：0-未知，1-男，2-女'',\n',
    '  MODIFY COLUMN `employment_type` TINYINT NOT NULL DEFAULT 1 COMMENT ''用工类型：1-全职，2-兼职，3-实习，4-外包，5-劳务派遣'',\n',
    '  MODIFY COLUMN `status` TINYINT NOT NULL DEFAULT 1 COMMENT ''员工状态：1-在职，2-试用，3-停薪留职，4-离职'''
  ),
  'SELECT ''[V3.0.5] skip ALTER (table not found)'' AS result'
));
PREPARE s7 FROM @stmt; EXECUTE s7; DEALLOCATE PREPARE s7;

-- ============================================
-- 4) 完成提示
-- ============================================
SELECT '[V3.0.5] completed: gender/employment_type/status normalized to TINYINT with data cleanup.' AS result;
