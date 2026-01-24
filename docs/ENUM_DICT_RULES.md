# HRMS 枚举/字典工程规范

**版本**: V1.0  
**发布日期**: 2026-01-23  
**适用范围**: 所有涉及枚举/字典的业务字段（性别、状态、类型等）

---

## 一、统一术语

| 术语 | 类型 | 说明 | 示例 |
|-----|------|------|------|
| **code** | Integer/TINYINT | 枚举值的数字编码，数据库存储和传输使用 | `1` (男), `2` (女) |
| **label** / **name** | String | 枚举值的中文名称，仅用于前端显示 | `"男"`, `"女"` |
| **options** | Array | 前端下拉选项数组 | `[{value:1, label:'男'}, {value:2, label:'女'}]` |
| **\*Name 字段** | String | VO 中的派生字段，后端注入 label | `genderName: "男"` |

**核心原则**: 
- 数据库和 API 传输**只用 code**（Integer）
- 中文 label **只在前端显示层**出现
- 后端 VO 可提供 `*Name` 字段作为便利，但前端必须有兜底 `labelOf` 逻辑

---

## 二、三层工程规范

### 2.1 数据库层（Database）

#### 规则 1: 字段类型必须为 TINYINT

```sql
-- ✅ 正确
ALTER TABLE sys_employee 
ADD COLUMN gender TINYINT NOT NULL DEFAULT 0 COMMENT '性别：0-未知，1-男，2-女';

-- ❌ 错误
ALTER TABLE sys_employee 
ADD COLUMN gender VARCHAR(10) DEFAULT '未知';  -- 禁止存储中文
```

#### 规则 2: 历史数据清洗必须在类型转换前完成

```sql
-- 步骤 1: 先清洗数据（VARCHAR → code）
UPDATE sys_employee 
SET gender = CASE
  WHEN CAST(gender AS CHAR) IN ('男','1') THEN 1
  WHEN CAST(gender AS CHAR) IN ('女','2') THEN 2
  ELSE 0
END
WHERE CAST(gender AS CHAR) NOT REGEXP '^(0|1|2)$';

-- 步骤 2: 再改字段类型
ALTER TABLE sys_employee 
MODIFY COLUMN gender TINYINT NOT NULL DEFAULT 0;
```

#### 规则 3: 迁移脚本必须幂等

- 使用动态 SQL 检查列是否存在
- 使用 `IF NOT EXISTS` 或 `INFORMATION_SCHEMA` 判断
- 重复执行不报错

#### 规则 4: 禁止使用 `USE database_name`

- Flyway 已连接到目标数据库，使用 `DATABASE()` 获取当前库名
- 避免跨库操作风险

---

### 2.2 后端层（Backend）

#### 规则 5: Entity 字段类型必须为 Integer

```java
// ✅ 正确
@Data
@TableName("sys_employee")
public class Employee {
    @TableField("gender")
    private Integer gender;  // 对应 DB 的 TINYINT
    
    @TableField("employment_type")
    private Integer employmentType;
    
    private Integer status;
}

// ❌ 错误
private String gender;  // 禁止使用 String
```

#### 规则 6: 统一枚举类必须提供 labelOf 方法

```java
// ✅ 正确：单一事实来源
public class EmployeeEnums {
    public enum Gender {
        UNKNOWN(0, "未知"),
        MALE(1, "男"),
        FEMALE(2, "女");
        
        private final int code;
        private final String label;
        
        // 构造器、getter 省略...
        
        public static String labelOf(Integer code) {
            if (code == null) return "未知";
            for (Gender g : values()) {
                if (g.code == code) return g.label;
            }
            return "未知";
        }
    }
}
```

#### 规则 7: VO 必须同时提供 code 和 *Name 字段

```java
// ✅ 正确
@Data
public class EmployeeVO {
    private Integer gender;           // code（前端可用于回显选中）
    private String genderName;        // label（前端优先显示）
    
    private Integer employmentType;
    private String employmentTypeName;
    
    private Integer status;
    private String statusName;
}
```

#### 规则 8: Service 层必须注入 *Name 字段

```java
// ✅ 正确
private EmployeeVO convertToVO(Employee employee) {
    EmployeeVO vo = new EmployeeVO();
    BeanUtils.copyProperties(employee, vo);
    
    // 注入枚举 label
    vo.setGenderName(EmployeeEnums.Gender.labelOf(employee.getGender()));
    vo.setEmploymentTypeName(EmployeeEnums.EmploymentType.labelOf(employee.getEmploymentType()));
    vo.setStatusName(EmployeeEnums.EmployeeStatus.labelOf(employee.getStatus()));
    
    return vo;
}
```

#### 规则 9: 入参 DTO 必须使用 Integer 类型

```java
// ✅ 正确
@Data
public class EmployeeSaveRequest {
    private Integer gender;           // 禁止 String
    private Integer employmentType;
    private Integer status;
}
```

#### 规则 10: Controller 必须校验枚举范围

```java
// ✅ 正确
private String validateEnumFields(EmployeeSaveRequest request) {
    if (request.getGender() != null) {
        if (request.getGender() < 0 || request.getGender() > 2) {
            return "性别字段非法：必须为 0(未知)、1(男) 或 2(女)";
        }
    }
    return null;  // 校验通过
}

@PostMapping
public Result<String> save(@RequestBody EmployeeSaveRequest request) {
    String error = validateEnumFields(request);
    if (error != null) {
        return Result.error(400, error);  // 返回 400，不抛异常
    }
    // ...
}
```

---

### 2.3 前端层（Frontend）

#### 规则 11: 统一枚举常量文件

```javascript
// ✅ 正确：frontend/src/constants/employeeEnums.js
export const GENDER_OPTIONS = [
  { value: 0, label: '未知' },
  { value: 1, label: '男' },
  { value: 2, label: '女' }
]

export const EMPLOYMENT_TYPE_OPTIONS = [
  { value: 1, label: '全职' },
  { value: 2, label: '兼职' },
  { value: 3, label: '实习' },
  { value: 4, label: '外包' },
  { value: 5, label: '劳务派遣' }
]
```

#### 规则 12: 表格列优先显示后端 *Name 字段

```vue
<!-- ✅ 正确 -->
<el-table-column label="性别" prop="genderName" />
<el-table-column label="用工类型" prop="employmentTypeName" />
<el-table-column label="状态" prop="statusName" />

<!-- ❌ 错误：直接显示 code -->
<el-table-column label="性别" prop="gender" />
```

#### 规则 13: 下拉框使用统一 options

```vue
<!-- ✅ 正确 -->
<script setup>
import { GENDER_OPTIONS, EMPLOYMENT_TYPE_OPTIONS } from '@/constants/employeeEnums'
</script>

<el-select v-model="form.gender">
  <el-option 
    v-for="item in GENDER_OPTIONS" 
    :key="item.value" 
    :label="item.label" 
    :value="item.value" 
  />
</el-select>
```

#### 规则 14: 提交前必须转换为 Number 并防止 NaN

```javascript
// ✅ 正确：使用 toNumberOrNull 工具
import { toNumberOrNull } from '@/utils/dict'

const buildPayload = () => {
  return {
    ...form,
    gender: toNumberOrNull(form.gender),
    employmentType: toNumberOrNull(form.employmentType),
    status: toNumberOrNull(form.status)
  }
}

// ❌ 错误：直接提交可能产生 NaN
const buildPayload = () => {
  return {
    ...form,
    gender: Number(form.gender)  // 空字符串 → NaN
  }
}
```

#### 规则 15: 编辑回显必须转换为 Number

```javascript
// ✅ 正确
const fillForm = (employee) => {
  form.value = {
    ...employee,
    gender: toNumberOrNull(employee.gender),
    employmentType: toNumberOrNull(employee.employmentType),
    status: toNumberOrNull(employee.status)
  }
}
```

---

## 三、新增枚举字段标准流程

### 场景：新增"婚姻状况 marital_status"字段

#### 步骤 1: 数据库迁移（Flyway）

**文件**: `backend/src/main/resources/db/migration/V3_0_7__add_marital_status.sql`

```sql
-- 1. 检查表是否存在
SET @db := DATABASE();
SET @table := 'sys_employee';
SET @tableExists := (
  SELECT COUNT(1) FROM INFORMATION_SCHEMA.TABLES 
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = @table
);

-- 2. 添加列（如果不存在）
SET @col := 'marital_status';
SET @colExists := (
  SELECT COUNT(1) FROM INFORMATION_SCHEMA.COLUMNS
  WHERE TABLE_SCHEMA=@db AND TABLE_NAME=@table AND COLUMN_NAME=@col
);
SET @stmt := (SELECT IF(
  @tableExists=1 AND @colExists=0,
  CONCAT('ALTER TABLE `', @table, '` ADD COLUMN `marital_status` TINYINT NOT NULL DEFAULT 0 COMMENT ''婚姻状况：0-未知，1-未婚，2-已婚，3-离异，4-丧偶'''),
  'SELECT ''column marital_status exists'' AS result'
));
PREPARE s1 FROM @stmt; EXECUTE s1; DEALLOCATE PREPARE s1;

-- 3. 清洗历史数据（如果有 VARCHAR 遗留）
SET @stmt := (SELECT IF(
  @tableExists=1 AND @colExists=1,
  CONCAT(
    'UPDATE `', @table, '` SET `marital_status` = CASE ',
    'WHEN CAST(`marital_status` AS CHAR) IN (''未婚'',''1'') THEN 1 ',
    'WHEN CAST(`marital_status` AS CHAR) IN (''已婚'',''2'') THEN 2 ',
    'WHEN CAST(`marital_status` AS CHAR) IN (''离异'',''3'') THEN 3 ',
    'WHEN CAST(`marital_status` AS CHAR) IN (''丧偶'',''4'') THEN 4 ',
    'ELSE 0 END ',
    'WHERE CAST(`marital_status` AS CHAR) NOT REGEXP ''^(0|1|2|3|4)$'''
  ),
  'SELECT ''skip cleanup'' AS result'
));
PREPARE s2 FROM @stmt; EXECUTE s2; DEALLOCATE PREPARE s2;

-- 4. 统一字段类型
SET @stmt := (SELECT IF(
  @tableExists=1,
  CONCAT('ALTER TABLE `', @table, '` MODIFY COLUMN `marital_status` TINYINT NOT NULL DEFAULT 0 COMMENT ''婚姻状况：0-未知，1-未婚，2-已婚，3-离异，4-丧偶'''),
  'SELECT ''skip modify'' AS result'
));
PREPARE s3 FROM @stmt; EXECUTE s3; DEALLOCATE PREPARE s3;

SELECT 'Migration V3.0.7 completed: marital_status added.' AS result;
```

#### 步骤 2: 后端枚举类

**文件**: `backend/src/main/java/com/hrms/core/common/enums/EmployeeEnums.java`（追加）

```java
/**
 * 婚姻状况枚举
 */
public enum MaritalStatus {
    UNKNOWN(0, "未知"),
    SINGLE(1, "未婚"),
    MARRIED(2, "已婚"),
    DIVORCED(3, "离异"),
    WIDOWED(4, "丧偶");
    
    private final int code;
    private final String label;
    
    MaritalStatus(int code, String label) {
        this.code = code;
        this.label = label;
    }
    
    public int getCode() {
        return code;
    }
    
    public String getLabel() {
        return label;
    }
    
    public static MaritalStatus fromCode(Integer code) {
        if (code == null) return null;
        for (MaritalStatus status : values()) {
            if (status.code == code) return status;
        }
        return null;
    }
    
    public static String labelOf(Integer code) {
        if (code == null) return "未知";
        MaritalStatus status = fromCode(code);
        return status != null ? status.label : "未知";
    }
}
```

#### 步骤 3: Entity 增加字段

**文件**: `backend/src/main/java/com/hrms/core/employee/entity/Employee.java`

```java
@TableField("marital_status")
private Integer maritalStatus;
```

#### 步骤 4: VO 增加 code + name 字段

**文件**: `backend/src/main/java/com/hrms/core/employee/dto/EmployeeVO.java`

```java
private Integer maritalStatus;
private String maritalStatusName;
```

#### 步骤 5: Service 注入 label

**文件**: `backend/src/main/java/com/hrms/core/employee/service/impl/EmployeeServiceImpl.java`

```java
private EmployeeVO convertToVO(Employee employee) {
    // ... 现有代码 ...
    
    // 新增注入
    vo.setMaritalStatusName(EmployeeEnums.MaritalStatus.labelOf(employee.getMaritalStatus()));
    
    return vo;
}
```

#### 步骤 6: DTO 增加字段

**文件**: `backend/src/main/java/com/hrms/core/employee/dto/EmployeeSaveRequest.java`

```java
private Integer maritalStatus;
```

#### 步骤 7: Controller 增加校验

**文件**: `backend/src/main/java/com/hrms/core/employee/controller/EmployeeController.java`

```java
private String validateEnumFields(EmployeeSaveRequest request) {
    // ... 现有校验 ...
    
    // 新增校验
    if (request.getMaritalStatus() != null) {
        if (request.getMaritalStatus() < 0 || request.getMaritalStatus() > 4) {
            return "婚姻状况字段非法：必须为 0(未知)、1(未婚)、2(已婚)、3(离异) 或 4(丧偶)";
        }
    }
    
    return null;
}
```

#### 步骤 8: 前端常量

**文件**: `frontend/src/constants/employeeEnums.js`（追加）

```javascript
export const MARITAL_STATUS_OPTIONS = [
  { value: 0, label: '未知' },
  { value: 1, label: '未婚' },
  { value: 2, label: '已婚' },
  { value: 3, label: '离异' },
  { value: 4, label: '丧偶' }
]

export function maritalStatusLabel(value) {
  return labelOf(MARITAL_STATUS_OPTIONS, value, '未知')
}
```

#### 步骤 9: 前端表单

**文件**: `frontend/src/views/employee/index.vue`

```vue
<!-- 表格列 -->
<el-table-column label="婚姻状况" prop="maritalStatusName" />

<!-- 表单下拉 -->
<el-form-item label="婚姻状况" prop="maritalStatus">
  <el-select v-model="form.maritalStatus">
    <el-option 
      v-for="item in MARITAL_STATUS_OPTIONS" 
      :key="item.value" 
      :label="item.label" 
      :value="item.value" 
    />
  </el-select>
</el-form-item>

<!-- buildPayload -->
const buildPayload = () => {
  return {
    ...form,
    maritalStatus: toNumberOrNull(form.maritalStatus)
  }
}

<!-- fillForm -->
const fillForm = (employee) => {
  form.value = {
    ...employee,
    maritalStatus: toNumberOrNull(employee.maritalStatus)
  }
}
```

#### 步骤 10: 验收

```bash
# 1. 重启后端，检查 Flyway 执行
grep "Migrating schema.*to version \"3.0.7\"" logs/application.log

# 2. 数据库验证
SHOW COLUMNS FROM sys_employee LIKE 'marital_status';
# 预期：Type=tinyint

# 3. 接口验证
curl http://localhost:8080/api/employee/list | jq '.[0] | {maritalStatus, maritalStatusName}'
# 预期：{"maritalStatus": 2, "maritalStatusName": "已婚"}

# 4. 前端验证
# - 列表显示"已婚"（不显示数字 2）
# - 编辑表单下拉正确选中
# - Network payload 中 maritalStatus 为 number（非 NaN）
```

---

## 四、常见坑与防线

### 坑 1: VARCHAR → TINYINT 直接转换失败

**现象**: `ALTER TABLE MODIFY COLUMN` 报错 `Incorrect integer value`

**原因**: 数据库中存在中文值（如"男"、"女"）无法转换为 TINYINT

**防线**: 
- ✅ 先用 `UPDATE ... SET ... CASE` 清洗数据
- ✅ 再执行 `ALTER TABLE MODIFY COLUMN`

---

### 坑 2: 空字符串提交导致 NaN

**现象**: 前端提交 `gender: ""` → 后端收到 `gender: null`，但前端 `Number("")` 产生 `NaN`

**原因**: `Number("")` 返回 `0`，但 `Number(undefined)` 返回 `NaN`

**防线**:
- ✅ 使用 `toNumberOrNull` 工具：空字符串 → `null`
- ✅ 后端 DTO 使用 `Integer`（可为 null）

---

### 坑 3: 编辑回显下拉框未选中

**现象**: 编辑员工时，性别下拉显示空白（未选中）

**原因**: 后端返回 `gender: 1`（Number），但前端 `v-model` 绑定了 `"1"`（String）

**防线**:
- ✅ `fillForm` 时强制转换：`gender: toNumberOrNull(employee.gender)`
- ✅ `el-option` 的 `:value` 必须是 Number

---

### 坑 4: Flyway checksum 校验失败

**现象**: 重启应用报错 `Migration checksum mismatch`

**原因**: 已执行的迁移文件被修改（哪怕只改了注释）

**防线**:
- ✅ 已执行迁移文件标记为 FROZEN，禁止修改
- ✅ 补丁用新版本号（V3_0_6、V3_0_7...）
- ✅ 测试环境可用 `flyway repair` 修复（生产环境禁止）

---

### 坑 5: 动态 SQL 中 CONCAT 拼接错误

**现象**: 动态 SQL 执行报语法错误

**原因**: `CONCAT` 中字符串未正确转义，或换行符导致 SQL 断裂

**防线**:
- ✅ 使用 `\n` 拼接多行 SQL
- ✅ 字符串中的单引号用 `''` 转义
- ✅ 先在 MySQL 客户端测试 SQL，再放入动态语句

---

### 坑 6: NULL 值未处理导致默认值失效

**现象**: 数据库字段设置了 `DEFAULT 0`，但查询结果仍有 `NULL`

**原因**: 历史数据已存在 `NULL`，`DEFAULT` 只对新插入行生效

**防线**:
- ✅ 迁移脚本中增加 `UPDATE ... SET field = 0 WHERE field IS NULL`
- ✅ V3.0.6 兜底脚本专门处理 NULL 值

---

### 坑 7: 前端 labelOf 未兜底导致显示 undefined

**现象**: 表格列显示 `undefined` 或空白

**原因**: 后端未返回 `*Name` 字段，前端也未用 `labelOf` 兜底

**防线**:
- ✅ 后端 VO 必须注入 `*Name` 字段
- ✅ 前端表格列优先用 `prop="genderName"`
- ✅ 如果后端未提供，前端用 `:formatter="row => genderLabel(row.gender)"`

---

### 坑 8: Controller 校验抛异常导致 500 错误

**现象**: 提交非法枚举值返回 500 错误，前端无法显示具体错误信息

**原因**: Controller 抛出 `IllegalArgumentException`，被全局异常处理器捕获返回 500

**防线**:
- ✅ Controller 校验返回 `Result.error(400, message)`，不抛异常
- ✅ 前端 `request.js` 拦截器能正确显示 `res.message`

---

### 坑 9: Service 层重复代码（每个枚举都写一遍 labelOf）

**现象**: `convertToVO` 中大量重复代码

**原因**: 每个枚举字段都手动调用 `EmployeeEnums.*.labelOf`

**防线**:
- ✅ 使用 `EnumLabelUtil` 统一注入（见下文工具类）
- ✅ 或使用反射 + 注解自动注入（高级方案，本项目暂不引入）

---

### 坑 10: 前端 options 分散在多个文件

**现象**: 员工页面、部门页面、报表页面各自定义 `GENDER_OPTIONS`

**原因**: 未统一管理枚举常量

**防线**:
- ✅ 所有枚举常量放在 `frontend/src/constants/` 目录
- ✅ 各页面统一 `import { GENDER_OPTIONS } from '@/constants/employeeEnums'`

---

## 五、工程质量检查清单

### 数据库层

- [ ] 字段类型为 TINYINT（不是 VARCHAR/INT）
- [ ] 迁移脚本幂等（可重复执行）
- [ ] 历史数据已清洗（无中文/非法值）
- [ ] NULL 值已处理（设置默认值）
- [ ] 迁移文件命名符合 Flyway 规范（`V{major}_{minor}_{patch}__{description}.sql`）
- [ ] 已执行迁移文件未修改（checksum 一致）

### 后端层

- [ ] Entity 字段类型为 Integer
- [ ] 枚举类提供 `labelOf(Integer code)` 方法
- [ ] VO 同时包含 code 和 *Name 字段
- [ ] Service 层 `convertToVO` 注入 *Name
- [ ] DTO 字段类型为 Integer
- [ ] Controller 校验枚举范围并返回 400 错误
- [ ] 无硬编码中文字符串（所有 label 来自枚举类）

### 前端层

- [ ] 枚举常量统一管理（`constants/` 目录）
- [ ] 表格列优先显示 `*Name` 字段
- [ ] 下拉框使用统一 options
- [ ] 提交前使用 `toNumberOrNull` 转换
- [ ] 编辑回显使用 `toNumberOrNull` 转换
- [ ] 提供 `labelOf` 兜底逻辑
- [ ] Network payload 中枚举字段为 number（非 NaN/string）

---

## 六、参考文档

- [Flyway 迁移规则](../backend/src/main/resources/db/MIGRATION_RULES.md)
- [枚举/字典模板](./ENUM_DICT_TEMPLATE.md)
- [V3.0.5/V3.0.6 工程收口报告](../RELEASE_V3_0_6_FINAL_CONVERGENCE.md)

---

**文档维护**: 后端架构师  
**最后更新**: 2026-01-23
