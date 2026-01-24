# HRMS 枚举/字典可复制模板

**版本**: V1.0  
**发布日期**: 2026-01-23  
**使用说明**: 新增枚举字段时，复制对应模板并替换占位符

---

## 占位符说明

| 占位符 | 说明 | 示例 |
|-------|------|------|
| `{FIELD_NAME}` | 字段名（下划线命名） | `marital_status` |
| `{fieldName}` | 字段名（驼峰命名） | `maritalStatus` |
| `{FieldName}` | 字段名（帕斯卡命名） | `MaritalStatus` |
| `{FIELD_LABEL}` | 字段中文名 | `婚姻状况` |
| `{VERSION}` | Flyway 版本号 | `3_0_7` |
| `{ENUM_VALUES}` | 枚举值定义 | `0-未知，1-未婚，2-已婚` |
| `{MAX_CODE}` | 最大 code 值 | `4` |

---

## 模板 1: 数据库迁移脚本

**文件名**: `backend/src/main/resources/db/migration/V{VERSION}__add_{FIELD_NAME}.sql`

```sql
-- HRMS Core 数据库迁移脚本 V{VERSION} (YYYY-MM-DD)
-- 功能：新增 {FIELD_LABEL} 字段
-- 字段：{FIELD_NAME} TINYINT
-- 枚举值：{ENUM_VALUES}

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
  'SELECT ''[V{VERSION}] table sys_employee exists'' AS result',
  'SELECT ''[V{VERSION}] table sys_employee NOT FOUND, skip migration'' AS result'
));
PREPARE s0 FROM @stmt; EXECUTE s0; DEALLOCATE PREPARE s0;

-- ============================================
-- 第二步：添加列（如果不存在）
-- ============================================
SET @col := '{FIELD_NAME}';
SET @colExists := (
  SELECT COUNT(1)
  FROM INFORMATION_SCHEMA.COLUMNS
  WHERE TABLE_SCHEMA=@db AND TABLE_NAME=@table AND COLUMN_NAME=@col
);

SET @stmt := (SELECT IF(
  @tableExists=1 AND @colExists=0,
  CONCAT('ALTER TABLE `', @table, '` ADD COLUMN `{FIELD_NAME}` TINYINT NOT NULL DEFAULT 0 COMMENT ''{FIELD_LABEL}：{ENUM_VALUES}'''),
  'SELECT ''[V{VERSION}] column {FIELD_NAME} exists'' AS result'
));
PREPARE s1 FROM @stmt; EXECUTE s1; DEALLOCATE PREPARE s1;

-- ============================================
-- 第三步：清洗历史数据（如果有 VARCHAR 遗留）
-- ============================================
-- 说明：如果字段原本是 VARCHAR 存储中文，需要映射到 code
-- 如果是新字段，此步骤会跳过（因为所有值都是默认值 0）

SET @stmt := (SELECT IF(
  @tableExists=1 AND @colExists=1,
  CONCAT(
    'UPDATE `', @table, '` SET `{FIELD_NAME}` = CASE\n',
    '  WHEN CAST(`{FIELD_NAME}` AS CHAR) IN (''选项1'',''1'') THEN 1\n',
    '  WHEN CAST(`{FIELD_NAME}` AS CHAR) IN (''选项2'',''2'') THEN 2\n',
    '  WHEN CAST(`{FIELD_NAME}` AS CHAR) IN (''选项3'',''3'') THEN 3\n',
    '  WHEN CAST(`{FIELD_NAME}` AS CHAR) IS NULL OR CAST(`{FIELD_NAME}` AS CHAR) IN ('''',''未知'',''0'') THEN 0\n',
    '  ELSE 0\n',
    'END\n',
    'WHERE CAST(`{FIELD_NAME}` AS CHAR) IS NULL\n',
    '   OR CAST(`{FIELD_NAME}` AS CHAR) NOT REGEXP ''^(0|1|2|3|4)$'''
  ),
  'SELECT ''[V{VERSION}] skip {FIELD_NAME} cleanup (no column)'' AS result'
));
PREPARE s2 FROM @stmt; EXECUTE s2; DEALLOCATE PREPARE s2;

-- ============================================
-- 第四步：统一字段类型（幂等）
-- ============================================
SET @stmt := (SELECT IF(
  @tableExists=1,
  CONCAT('ALTER TABLE `', @table, '` MODIFY COLUMN `{FIELD_NAME}` TINYINT NOT NULL DEFAULT 0 COMMENT ''{FIELD_LABEL}：{ENUM_VALUES}'''),
  'SELECT ''[V{VERSION}] skip ALTER (table not found)'' AS result'
));
PREPARE s3 FROM @stmt; EXECUTE s3; DEALLOCATE PREPARE s3;

-- ============================================
-- 第五步：验证数据完整性
-- ============================================
SELECT 
    '{FIELD_NAME}' AS field_name,
    COUNT(*) AS illegal_count,
    'Expected: 0' AS expected
FROM sys_employee 
WHERE {FIELD_NAME} NOT IN (0, 1, 2, 3, 4);  -- 根据实际枚举值调整

-- ============================================
-- 迁移完成
-- ============================================
SELECT 'Migration V{VERSION} completed: {FIELD_NAME} added.' AS result;
```

---

## 模板 2: 后端枚举类

**文件**: `backend/src/main/java/com/hrms/core/common/enums/EmployeeEnums.java`（追加）

```java
/**
 * {FIELD_LABEL}枚举
 */
public enum {FieldName} {
    UNKNOWN(0, "未知"),
    OPTION_1(1, "选项1"),
    OPTION_2(2, "选项2"),
    OPTION_3(3, "选项3"),
    OPTION_4(4, "选项4");
    
    private final int code;
    private final String label;
    
    {FieldName}(int code, String label) {
        this.code = code;
        this.label = label;
    }
    
    public int getCode() {
        return code;
    }
    
    public String getLabel() {
        return label;
    }
    
    /**
     * 根据 code 获取枚举
     */
    public static {FieldName} fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        for ({FieldName} item : values()) {
            if (item.code == code) {
                return item;
            }
        }
        return null;
    }
    
    /**
     * 根据 code 获取 label
     */
    public static String labelOf(Integer code) {
        if (code == null) {
            return "未知";
        }
        {FieldName} item = fromCode(code);
        return item != null ? item.label : "未知";
    }
}
```

---

## 模板 3: Entity 字段

**文件**: `backend/src/main/java/com/hrms/core/employee/entity/Employee.java`（追加）

```java
@TableField("{FIELD_NAME}")
private Integer {fieldName};
```

---

## 模板 4: VO 字段

**文件**: `backend/src/main/java/com/hrms/core/employee/dto/EmployeeVO.java`（追加）

```java
private Integer {fieldName};
private String {fieldName}Name;  // {FIELD_LABEL}名称
```

---

## 模板 5: Service 注入 label

**文件**: `backend/src/main/java/com/hrms/core/employee/service/impl/EmployeeServiceImpl.java`

在 `convertToVO` 方法中追加：

```java
// 注入 {FIELD_LABEL} label
vo.set{FieldName}Name(EmployeeEnums.{FieldName}.labelOf(employee.get{FieldName}()));
```

---

## 模板 6: DTO 字段

**文件**: `backend/src/main/java/com/hrms/core/employee/dto/EmployeeSaveRequest.java`（追加）

```java
private Integer {fieldName};
```

---

## 模板 7: Controller 校验

**文件**: `backend/src/main/java/com/hrms/core/employee/controller/EmployeeController.java`

在 `validateEnumFields` 方法中追加：

```java
// 校验 {fieldName}（非空时必须在 0..{MAX_CODE} 范围内）
if (request.get{FieldName}() != null) {
    if (request.get{FieldName}() < 0 || request.get{FieldName}() > {MAX_CODE}) {
        return "{FIELD_LABEL}字段非法：必须为 0(未知)、1(选项1)、2(选项2)、3(选项3) 或 4(选项4)";
    }
}
```

---

## 模板 8: 前端枚举常量

**文件**: `frontend/src/constants/employeeEnums.js`（追加）

```javascript
// {FIELD_LABEL}选项
export const {FIELD_NAME}_OPTIONS = [
  { value: 0, label: '未知' },
  { value: 1, label: '选项1' },
  { value: 2, label: '选项2' },
  { value: 3, label: '选项3' },
  { value: 4, label: '选项4' }
]

/**
 * {FIELD_LABEL} label 映射
 */
export function {fieldName}Label(value) {
  return labelOf({FIELD_NAME}_OPTIONS, value, '未知')
}
```

---

## 模板 9: 前端表格列

**文件**: `frontend/src/views/employee/index.vue`（追加）

```vue
<el-table-column label="{FIELD_LABEL}" prop="{fieldName}Name" />
```

---

## 模板 10: 前端表单下拉

**文件**: `frontend/src/views/employee/index.vue`（追加）

```vue
<script setup>
import { {FIELD_NAME}_OPTIONS } from '@/constants/employeeEnums'
</script>

<el-form-item label="{FIELD_LABEL}" prop="{fieldName}">
  <el-select v-model="form.{fieldName}" clearable>
    <el-option 
      v-for="item in {FIELD_NAME}_OPTIONS" 
      :key="item.value" 
      :label="item.label" 
      :value="item.value" 
    />
  </el-select>
</el-form-item>
```

---

## 模板 11: 前端 buildPayload

**文件**: `frontend/src/views/employee/index.vue`

在 `buildPayload` 方法中追加：

```javascript
import { toNumberOrNull } from '@/utils/dict'

const buildPayload = () => {
  return {
    ...form,
    {fieldName}: toNumberOrNull(form.{fieldName})
  }
}
```

---

## 模板 12: 前端 fillForm

**文件**: `frontend/src/views/employee/index.vue`

在 `fillForm` 方法中追加：

```javascript
import { toNumberOrNull } from '@/utils/dict'

const fillForm = (employee) => {
  form.value = {
    ...employee,
    {fieldName}: toNumberOrNull(employee.{fieldName})
  }
}
```

---

## 模板 13: 验收 SQL

```sql
-- 1. 检查字段类型
SHOW COLUMNS FROM sys_employee LIKE '{FIELD_NAME}';
-- 预期：Type=tinyint, Null=NO, Default=0

-- 2. 检查非法值
SELECT COUNT(*) FROM sys_employee WHERE {FIELD_NAME} NOT IN (0, 1, 2, 3, 4);
-- 预期：0

-- 3. 检查 NULL 值
SELECT COUNT(*) FROM sys_employee WHERE {FIELD_NAME} IS NULL;
-- 预期：0

-- 4. 查看数据分布
SELECT {FIELD_NAME}, COUNT(*) AS count 
FROM sys_employee 
GROUP BY {FIELD_NAME} 
ORDER BY {FIELD_NAME};
```

---

## 模板 14: 验收接口测试

```bash
# 1. 列表接口（检查 *Name 字段）
curl -X GET http://localhost:8080/api/employee/list \
  -H "Authorization: Bearer YOUR_TOKEN" \
  | jq '.[0] | {{fieldName}, {fieldName}Name}'

# 预期输出：
# {
#   "{fieldName}": 1,
#   "{fieldName}Name": "选项1"
# }

# 2. 新增接口（合法值）
curl -X POST http://localhost:8080/api/employee \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_TOKEN" \
  -d '{
    "name": "测试员工",
    "{fieldName}": 1
  }'

# 预期：{"code": 200, "message": "保存成功"}

# 3. 新增接口（非法值）
curl -X POST http://localhost:8080/api/employee \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_TOKEN" \
  -d '{
    "name": "测试员工",
    "{fieldName}": 99
  }'

# 预期：{"code": 400, "message": "{FIELD_LABEL}字段非法：..."}
```

---

## 完整示例：新增"学历 education_level"字段

### 占位符替换表

| 占位符 | 替换值 |
|-------|--------|
| `{FIELD_NAME}` | `education_level` |
| `{fieldName}` | `educationLevel` |
| `{FieldName}` | `EducationLevel` |
| `{FIELD_LABEL}` | `学历` |
| `{VERSION}` | `3_0_8` |
| `{ENUM_VALUES}` | `0-未知，1-初中及以下，2-高中/中专，3-大专，4-本科，5-硕士，6-博士` |
| `{MAX_CODE}` | `6` |

### 1. 数据库迁移

**文件**: `backend/src/main/resources/db/migration/V3_0_8__add_education_level.sql`

```sql
-- HRMS Core 数据库迁移脚本 V3.0.8 (2026-01-23)
-- 功能：新增学历字段
-- 字段：education_level TINYINT
-- 枚举值：0-未知，1-初中及以下，2-高中/中专，3-大专，4-本科，5-硕士，6-博士

SET @db := DATABASE();
SET @table := 'sys_employee';

SET @tableExists := (
  SELECT COUNT(1)
  FROM INFORMATION_SCHEMA.TABLES
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = @table
);

SET @col := 'education_level';
SET @colExists := (
  SELECT COUNT(1)
  FROM INFORMATION_SCHEMA.COLUMNS
  WHERE TABLE_SCHEMA=@db AND TABLE_NAME=@table AND COLUMN_NAME=@col
);

SET @stmt := (SELECT IF(
  @tableExists=1 AND @colExists=0,
  CONCAT('ALTER TABLE `', @table, '` ADD COLUMN `education_level` TINYINT NOT NULL DEFAULT 0 COMMENT ''学历：0-未知，1-初中及以下，2-高中/中专，3-大专，4-本科，5-硕士，6-博士'''),
  'SELECT ''column education_level exists'' AS result'
));
PREPARE s1 FROM @stmt; EXECUTE s1; DEALLOCATE PREPARE s1;

-- 清洗历史数据（如果有 VARCHAR 遗留）
SET @stmt := (SELECT IF(
  @tableExists=1 AND @colExists=1,
  CONCAT(
    'UPDATE `', @table, '` SET `education_level` = CASE\n',
    '  WHEN CAST(`education_level` AS CHAR) IN (''初中'',''初中及以下'',''1'') THEN 1\n',
    '  WHEN CAST(`education_level` AS CHAR) IN (''高中'',''中专'',''高中/中专'',''2'') THEN 2\n',
    '  WHEN CAST(`education_level` AS CHAR) IN (''大专'',''3'') THEN 3\n',
    '  WHEN CAST(`education_level` AS CHAR) IN (''本科'',''4'') THEN 4\n',
    '  WHEN CAST(`education_level` AS CHAR) IN (''硕士'',''研究生'',''5'') THEN 5\n',
    '  WHEN CAST(`education_level` AS CHAR) IN (''博士'',''6'') THEN 6\n',
    '  ELSE 0\n',
    'END\n',
    'WHERE CAST(`education_level` AS CHAR) NOT REGEXP ''^(0|1|2|3|4|5|6)$'''
  ),
  'SELECT ''skip cleanup'' AS result'
));
PREPARE s2 FROM @stmt; EXECUTE s2; DEALLOCATE PREPARE s2;

SET @stmt := (SELECT IF(
  @tableExists=1,
  CONCAT('ALTER TABLE `', @table, '` MODIFY COLUMN `education_level` TINYINT NOT NULL DEFAULT 0 COMMENT ''学历：0-未知，1-初中及以下，2-高中/中专，3-大专，4-本科，5-硕士，6-博士'''),
  'SELECT ''skip modify'' AS result'
));
PREPARE s3 FROM @stmt; EXECUTE s3; DEALLOCATE PREPARE s3;

SELECT 'Migration V3.0.8 completed: education_level added.' AS result;
```

### 2. 后端枚举类

```java
/**
 * 学历枚举
 */
public enum EducationLevel {
    UNKNOWN(0, "未知"),
    JUNIOR_HIGH(1, "初中及以下"),
    SENIOR_HIGH(2, "高中/中专"),
    COLLEGE(3, "大专"),
    BACHELOR(4, "本科"),
    MASTER(5, "硕士"),
    DOCTOR(6, "博士");
    
    private final int code;
    private final String label;
    
    EducationLevel(int code, String label) {
        this.code = code;
        this.label = label;
    }
    
    public int getCode() {
        return code;
    }
    
    public String getLabel() {
        return label;
    }
    
    public static EducationLevel fromCode(Integer code) {
        if (code == null) return null;
        for (EducationLevel level : values()) {
            if (level.code == code) return level;
        }
        return null;
    }
    
    public static String labelOf(Integer code) {
        if (code == null) return "未知";
        EducationLevel level = fromCode(code);
        return level != null ? level.label : "未知";
    }
}
```

### 3. 前端常量

```javascript
// 学历选项
export const EDUCATION_LEVEL_OPTIONS = [
  { value: 0, label: '未知' },
  { value: 1, label: '初中及以下' },
  { value: 2, label: '高中/中专' },
  { value: 3, label: '大专' },
  { value: 4, label: '本科' },
  { value: 5, label: '硕士' },
  { value: 6, label: '博士' }
]

export function educationLevelLabel(value) {
  return labelOf(EDUCATION_LEVEL_OPTIONS, value, '未知')
}
```

---

## 快速检查清单

新增枚举字段时，按以下清单逐项检查：

- [ ] 数据库迁移文件命名符合 Flyway 规范
- [ ] 迁移脚本幂等（可重复执行）
- [ ] 字段类型为 TINYINT NOT NULL DEFAULT 0
- [ ] 后端枚举类提供 `labelOf` 方法
- [ ] Entity 字段类型为 Integer
- [ ] VO 同时包含 code 和 *Name 字段
- [ ] Service 注入 *Name 字段
- [ ] DTO 字段类型为 Integer
- [ ] Controller 校验枚举范围
- [ ] 前端常量统一管理
- [ ] 表格列显示 *Name 字段
- [ ] 下拉框使用统一 options
- [ ] buildPayload 使用 toNumberOrNull
- [ ] fillForm 使用 toNumberOrNull
- [ ] 验收 SQL 全部通过

---

**文档维护**: 后端架构师  
**最后更新**: 2026-01-23
