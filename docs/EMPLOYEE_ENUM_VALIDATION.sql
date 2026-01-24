-- 员工模块数据库字段类型验证 SQL
-- 执行此 SQL 验证所有枚举字段类型是否为 TINYINT

-- 1. 检查枚举字段类型
SELECT 
    COLUMN_NAME AS field_name,
    COLUMN_TYPE AS field_type,
    IS_NULLABLE AS nullable,
    COLUMN_DEFAULT AS default_value,
    COLUMN_COMMENT AS comment,
    CASE 
        WHEN COLUMN_TYPE = 'tinyint' THEN '✅ 通过'
        ELSE '❌ 不通过'
    END AS status
FROM INFORMATION_SCHEMA.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME = 'sys_employee'
  AND COLUMN_NAME IN ('gender', 'employment_type', 'status', 'education', 'marital_status')
ORDER BY FIELD(COLUMN_NAME, 'gender', 'employment_type', 'status', 'education', 'marital_status');

-- 预期输出：
-- field_name       | field_type | nullable | default_value | comment                          | status
-- gender           | tinyint    | NO       | 0             | 性别：0-未知，1-男，2-女          | ✅ 通过
-- employment_type  | tinyint    | NO       | 1             | 用工类型：1-全职，2-兼职...       | ✅ 通过
-- status           | tinyint    | NO       | 1             | 员工状态：1-在职，2-试用...       | ✅ 通过
-- education        | tinyint    | NO       | 0             | 学历：0-未知，1-初中及以下...     | ✅ 通过
-- marital_status   | tinyint    | NO       | 0             | 婚姻状况：0-未知，1-未婚...       | ✅ 通过

-- 2. 检查紧急联系人字段是否存在
SELECT 
    COLUMN_NAME AS field_name,
    COLUMN_TYPE AS field_type,
    IS_NULLABLE AS nullable,
    CASE 
        WHEN COLUMN_NAME IS NOT NULL THEN '✅ 存在'
        ELSE '❌ 不存在'
    END AS status
FROM INFORMATION_SCHEMA.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME = 'sys_employee'
  AND COLUMN_NAME IN ('emergency_contact_name', 'emergency_contact_phone', 'emergency_contact_address')
ORDER BY FIELD(COLUMN_NAME, 'emergency_contact_name', 'emergency_contact_phone', 'emergency_contact_address');

-- 预期输出：
-- field_name                | field_type    | nullable | status
-- emergency_contact_name    | varchar(100)  | YES      | ✅ 存在
-- emergency_contact_phone   | varchar(20)   | YES      | ✅ 存在
-- emergency_contact_address | varchar(255)  | YES      | ✅ 存在

-- 3. 检查 age 字段是否存在（应该不存在，因为是计算字段）
SELECT 
    COLUMN_NAME AS field_name,
    CASE 
        WHEN COLUMN_NAME IS NULL THEN '✅ 通过（age 不应入库）'
        ELSE '❌ 不通过（age 不应入库）'
    END AS status
FROM INFORMATION_SCHEMA.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME = 'sys_employee'
  AND COLUMN_NAME = 'age';

-- 预期输出：空结果集（表示 age 字段不存在，符合预期）

-- 4. 检查非法枚举值（应全部为 0）
SELECT 
    'gender' AS field_name,
    COUNT(*) AS illegal_count,
    CASE WHEN COUNT(*) = 0 THEN '✅ 通过' ELSE '❌ 不通过' END AS status
FROM sys_employee 
WHERE gender NOT IN (0, 1, 2)
UNION ALL
SELECT 
    'employment_type',
    COUNT(*),
    CASE WHEN COUNT(*) = 0 THEN '✅ 通过' ELSE '❌ 不通过' END
FROM sys_employee 
WHERE employment_type NOT IN (1, 2, 3, 4, 5)
UNION ALL
SELECT 
    'status',
    COUNT(*),
    CASE WHEN COUNT(*) = 0 THEN '✅ 通过' ELSE '❌ 不通过' END
FROM sys_employee 
WHERE status NOT IN (1, 2, 3, 4)
UNION ALL
SELECT 
    'education',
    COUNT(*),
    CASE WHEN COUNT(*) = 0 THEN '✅ 通过' ELSE '❌ 不通过' END
FROM sys_employee 
WHERE education NOT IN (0, 1, 2, 3, 4, 5, 6)
UNION ALL
SELECT 
    'marital_status',
    COUNT(*),
    CASE WHEN COUNT(*) = 0 THEN '✅ 通过' ELSE '❌ 不通过' END
FROM sys_employee 
WHERE marital_status NOT IN (0, 1, 2, 3, 4);

-- 预期输出：
-- field_name       | illegal_count | status
-- gender           | 0             | ✅ 通过
-- employment_type  | 0             | ✅ 通过
-- status           | 0             | ✅ 通过
-- education        | 0             | ✅ 通过
-- marital_status   | 0             | ✅ 通过
