# HRMS V3.0.5 枚举收敛改造 - 发布验收文档

**版本：** V3.0.5  
**发布日期：** 2026-01-23  
**改造类型：** 数据库结构变更 + 后端枚举统一 + 前端字典收敛  
**影响范围：** 员工管理模块（性别/用工类型/员工状态）

---

## 📋 改造目标

统一员工枚举字段（gender/employment_type/status）的存储、传输、显示，消除 String/Integer 类型冲突，建立单一事实来源。

**核心原则：**
- 数据库只存 code（TINYINT）
- 后端统一枚举定义 + label 输出
- 前端统一字典渲染 + 类型强制

---

## 🔒 Flyway 变更策略（重要）

### V3.0.5 迁移文件状态

**文件名：** `V3_0_5__employee_enum_normalize.sql`  
**状态：** ✅ **已冻结（FROZEN）**  
**Checksum：** 由 Flyway 自动计算并记录

### 冻结规则

从本次发布起，**V3.0.5 迁移文件内容不得修改**，原因：
1. Flyway 通过 checksum 校验文件完整性
2. 修改已执行的迁移会导致 `Migration checksum mismatch` 错误
3. 团队成员拉取代码后会启动失败

### 后续变更策略

如需补丁或修正，必须：
- ✅ 创建新版本迁移：`V3_0_6__employee_enum_finalize.sql`
- ✅ 在新迁移中执行补充 SQL
- ❌ 禁止修改 V3.0.5 文件内容

### 紧急回滚（仅测试环境）

```sql
-- 删除迁移记录（仅开发/测试环境）
DELETE FROM flyway_schema_history WHERE version = '3.0.5';

-- 回滚字段类型（不推荐）
ALTER TABLE sys_employee MODIFY COLUMN gender VARCHAR(10) NULL;
ALTER TABLE sys_employee MODIFY COLUMN employment_type VARCHAR(20) NULL;
ALTER TABLE sys_employee MODIFY COLUMN status VARCHAR(20) NULL;
```

**生产环境：** 严禁回滚，只能通过 V3.0.6+ 增量修复

---

## 📁 修改/新增文件清单

### 一、数据库迁移（Flyway）

| 文件 | 动作 | 说明 |
|------|------|------|
| `backend/src/main/resources/db/migration/V3_0_5__employee_enum_normalize.sql` | 🆕 新增 | 数据清洗 + 字段类型转换为 TINYINT |

**迁移内容：**
1. 数据清洗：将中文/字符串转换为数字 code
2. 字段类型转换：gender/employment_type/status → TINYINT NOT NULL
3. 幂等性保证：检查字段类型，已转换则跳过

### 二、后端改造

| 文件 | 动作 | 说明 |
|------|------|------|
| `backend/src/main/java/com/hrms/core/common/enums/EmployeeEnums.java` | 🆕 新增 | 统一枚举定义（Gender/EmploymentType/EmployeeStatus） |
| `backend/src/main/java/com/hrms/core/employee/entity/Employee.java` | ✏️ 修改 | gender/status: String → Integer |
| `backend/src/main/java/com/hrms/core/employee/dto/EmployeeVO.java` | ✏️ 修改 | 添加 genderName/employmentTypeName/statusName (String)；code 字段统一为 Integer |
| `backend/src/main/java/com/hrms/core/employee/service/impl/EmployeeServiceImpl.java` | ✏️ 修改 | convertToVO() 注入枚举 label |
| `backend/src/main/java/com/hrms/core/employeeevent/service/impl/EmployeeEventServiceImpl.java` | ✏️ 修改 | status 类型从 String 改为 Integer |

### 三、前端改造

| 文件 | 动作 | 说明 |
|------|------|------|
| `frontend/src/constants/employeeEnums.js` | 🆕 新增 | 统一枚举常量 + labelOf 工具函数 |
| `frontend/src/views/employee/index.vue` | ✏️ 修改 | 使用统一枚举；表格优先显示 *Name；payload 强制 Number |

---

## 🔧 关键代码片段

### 1. 后端枚举定义（EmployeeEnums.java）

```java
package com.hrms.core.common.enums;

public class EmployeeEnums {
    
    /**
     * 性别枚举
     * code: 0-未知, 1-男, 2-女
     */
    public enum Gender {
        UNKNOWN(0, "未知"),
        MALE(1, "男"),
        FEMALE(2, "女");
        
        private final int code;
        private final String label;
        
        // 根据 code 获取 label（null 安全）
        public static String labelOf(Integer code) {
            if (code == null) return "未知";
            Gender gender = fromCode(code);
            return gender != null ? gender.label : "未知";
        }
    }
    
    /**
     * 用工类型枚举
     * code: 1-全职, 2-兼职, 3-实习, 4-外包, 5-劳务派遣
     */
    public enum EmploymentType {
        FULL_TIME(1, "全职"),
        PART_TIME(2, "兼职"),
        INTERN(3, "实习"),
        OUTSOURCING(4, "外包"),
        LABOR_DISPATCH(5, "劳务派遣");
        
        public static String labelOf(Integer code) {
            if (code == null) return "未知";
            EmploymentType type = fromCode(code);
            return type != null ? type.label : "未知";
        }
    }
    
    /**
     * 员工状态枚举
     * code: 1-在职, 2-试用, 3-停薪留职, 4-离职
     */
    public enum EmployeeStatus {
        ON_JOB(1, "在职"),
        PROBATION(2, "试用"),
        UNPAID_LEAVE(3, "停薪留职"),
        RESIGNED(4, "离职");
        
        public static String labelOf(Integer code) {
            if (code == null) return "未知";
            EmployeeStatus status = fromCode(code);
            return status != null ? status.label : "未知";
        }
    }
}
```

### 2. 实体类型定义（Employee.java）

```java
@Data
@TableName("sys_employee")
public class Employee {
    // 性别：0-未知，1-男，2-女（对应 DB TINYINT）
    private Integer gender;
    
    // 用工类型：1-全职，2-兼职，3-实习，4-外包，5-劳务派遣（对应 DB TINYINT）
    @TableField("employment_type")
    private Integer employmentType;
    
    // 员工状态：1-在职，2-试用，3-停薪留职，4-离职（对应 DB TINYINT）
    private Integer status;
}
```

### 3. VO 字段定义（EmployeeVO.java）

```java
@Data
public class EmployeeVO {
    // code 字段（Integer，与 DB 一致）
    private Integer gender;
    private Integer employmentType;
    private Integer status;
    
    // label 字段（String，由后端注入）
    private String genderName;
    private String employmentTypeName;
    private String statusName;
}
```

**说明：** code 字段为 Integer，label 字段为 String，避免"EmployeeVO 类型统一为 Integer"的歧义

### 4. VO 注入 label（EmployeeServiceImpl.java）

```java
private EmployeeVO convertToVO(Employee employee) {
    EmployeeVO vo = new EmployeeVO();
    BeanUtils.copyProperties(employee, vo);
    
    // 兼容前端字段：departmentId
    vo.setDepartmentId(employee.getDeptId());
    
    // 计算 age（派生字段）
    if (employee.getBirthDate() != null) {
        LocalDate birthDate = employee.getBirthDate();
        LocalDate now = LocalDate.now();
        vo.setAge(Period.between(birthDate, now).getYears());
    }
    
    // 注入枚举 label（新增）
    vo.setGenderName(EmployeeEnums.Gender.labelOf(employee.getGender()));
    vo.setEmploymentTypeName(EmployeeEnums.EmploymentType.labelOf(employee.getEmploymentType()));
    vo.setStatusName(EmployeeEnums.EmployeeStatus.labelOf(employee.getStatus()));
    
    return vo;
}
```

### 5. 前端统一枚举（employeeEnums.js）

```javascript
// 性别选项
export const GENDER_OPTIONS = [
  { value: 0, label: '未知' },
  { value: 1, label: '男' },
  { value: 2, label: '女' }
]

// 用工类型选项
export const EMPLOYMENT_TYPE_OPTIONS = [
  { value: 1, label: '全职' },
  { value: 2, label: '兼职' },
  { value: 3, label: '实习' },
  { value: 4, label: '外包' },
  { value: 5, label: '劳务派遣' }
]

// 员工状态选项
export const EMPLOYEE_STATUS_OPTIONS = [
  { value: 1, label: '在职' },
  { value: 2, label: '试用' },
  { value: 3, label: '停薪留职' },
  { value: 4, label: '离职' }
]

/**
 * 根据 value 获取 label（兼容 string/number/null）
 */
export function labelOf(options, value, fallback = '-') {
  if (value === null || value === undefined || value === '') {
    return fallback
  }
  
  // 统一转换为 Number 进行匹配
  const numValue = Number(value)
  if (isNaN(numValue)) {
    return fallback
  }
  
  const option = options.find(opt => opt.value === numValue)
  return option ? option.label : fallback
}
```

### 6. 前端表格渲染（index.vue）

```vue
<!-- 性别列：优先显示后端 genderName，兜底使用 labelOf -->
<el-table-column label="性别" width="90">
  <template #default="scope">
    {{ scope.row.genderName || labelOf(genderOptions, scope.row.gender) }}
  </template>
</el-table-column>

<!-- 用工类型列 -->
<el-table-column label="用工类型" width="110">
  <template #default="scope">
    {{ scope.row.employmentTypeName || labelOf(employmentTypeOptions, scope.row.employmentType) }}
  </template>
</el-table-column>

<!-- 状态列 -->
<el-table-column prop="status" label="状态" width="100">
  <template #default="scope">
    {{ scope.row.statusName || labelOf(statusOptions, scope.row.status) }}
  </template>
</el-table-column>
```

### 7. 前端 payload 提交（index.vue）

```javascript
const buildPayload = () => {
  const payload = {
    // 强制转换为 Number（或 null）
    gender: formData.gender == null ? null : Number(formData.gender),
    employmentType: formData.employmentType == null ? null : Number(formData.employmentType),
    status: formData.status == null ? null : Number(formData.status),
    // ... 其他字段
  }
  
  return payload
}
```

**关键点：** 提交 code（Number），不提交 label（String）

---

## ✅ 验收步骤（必须逐项通过）

### 步骤 1：Flyway 迁移验证

```bash
cd backend
mvn spring-boot:run
```

**查看启动日志：**
```
Flyway Community Edition 9.x.x by Redgate
Database: jdbc:mysql://localhost:3306/hrms_db (MySQL 8.0)
Successfully validated 13 migrations (execution time 00:00.015s)
Current version of schema `hrms_db`: 3.0.5
Successfully applied 1 migration to schema `hrms_db` (execution time 00:00.123s)
```

**验证点：**
- ✅ 无 checksum mismatch 错误
- ✅ 成功应用 1 个迁移（V3.0.5）

**检查迁移记录：**
```sql
USE hrms_db;

SELECT 
    installed_rank,
    version,
    description,
    script,
    installed_on,
    execution_time,
    success
FROM flyway_schema_history
WHERE version = '3.0.5';
```

**预期输出：**
```
| installed_rank | version | description              | script                                  | installed_on        | execution_time | success |
|----------------|---------|--------------------------|----------------------------------------|---------------------|----------------|---------|
| 13             | 3.0.5   | employee enum normalize  | V3_0_5__employee_enum_normalize.sql    | 2026-01-23 10:32:00 | 234            | 1       |
```

**验收标准：**
- ✅ `success = 1`
- ✅ `version = '3.0.5'`

---

### 步骤 2：数据库字段类型验证

```sql
USE hrms_db;

-- 检查字段类型
SHOW COLUMNS FROM sys_employee WHERE Field IN ('gender', 'employment_type', 'status');
```

**预期输出：**
```
| Field            | Type    | Null | Key | Default | Extra |
|------------------|---------|------|-----|---------|-------|
| gender           | tinyint | NO   |     | 0       |       |
| employment_type  | tinyint | NO   |     | 1       |       |
| status           | tinyint | NO   |     | 1       |       |
```

**验收标准：**
- ✅ 三个字段类型均为 `tinyint`
- ✅ `Null = NO`（NOT NULL 约束）
- ✅ 有默认值

---

### 步骤 3：数据完整性验证（非法值统计）

```sql
USE hrms_db;

-- 1. 检查非法 gender 值
SELECT COUNT(*) AS illegal_gender_count
FROM sys_employee 
WHERE gender NOT IN (0, 1, 2);

-- 2. 检查非法 employment_type 值
SELECT COUNT(*) AS illegal_employment_type_count
FROM sys_employee 
WHERE employment_type NOT IN (1, 2, 3, 4, 5);

-- 3. 检查非法 status 值
SELECT COUNT(*) AS illegal_status_count
FROM sys_employee 
WHERE status NOT IN (1, 2, 3, 4);
```

**预期输出：**
```
| illegal_gender_count | illegal_employment_type_count | illegal_status_count |
|----------------------|-------------------------------|----------------------|
| 0                    | 0                             | 0                    |
```

**验收标准：**
- ✅ 三个统计结果均为 `0`
- ✅ 无脏数据

**补充验证（数据分布）：**
```sql
-- 查看数据分布
SELECT gender, COUNT(*) AS count FROM sys_employee GROUP BY gender;
SELECT employment_type, COUNT(*) AS count FROM sys_employee GROUP BY employment_type;
SELECT status, COUNT(*) AS count FROM sys_employee GROUP BY status;

-- 查看前 5 条数据
SELECT id, name, gender, employment_type, status FROM sys_employee LIMIT 5;
```

---

### 步骤 4：后端 API 响应验证

```bash
curl http://localhost:8080/api/employee/list
```

**预期响应结构：**
```json
{
  "code": 200,
  "message": "操作成功",
  "data": [
    {
      "id": 1,
      "employeeNo": "EMP001",
      "name": "张三",
      "gender": 1,
      "genderName": "男",
      "employmentType": 1,
      "employmentTypeName": "全职",
      "status": 1,
      "statusName": "在职",
      "age": 30,
      "departmentId": 2,
      "positionId": 5,
      ...
    }
  ]
}
```

**验收标准：**
- ✅ `gender`/`employmentType`/`status` 为数字（Integer）
- ✅ `genderName`/`employmentTypeName`/`statusName` 为中文（String）
- ✅ 无 500 错误
- ✅ 响应时间正常（< 500ms）

---

### 步骤 5：前端列表显示验证

访问：`http://localhost:5173/employee`（或实际前端地址）

**验收标准：**
- ✅ 性别列显示"男/女/未知"（中文）
- ✅ 用工类型列显示"全职/兼职/实习/外包/劳务派遣"（中文）
- ✅ 状态列显示"在职/试用/停薪留职/离职"（中文）
- ✅ 无显示为数字（0/1/2）的情况
- ✅ 空值显示为"-"

---

### 步骤 6：前端新增/编辑验证

#### 6.1 新增员工

1. 点击"新增员工"按钮
2. 填写表单：
   - 性别：选择"男"
   - 用工类型：选择"全职"
   - 员工状态：选择"在职"
3. 点击"确定"保存

**验收标准：**
- ✅ 下拉框显示中文选项
- ✅ 保存成功（无 500 错误）
- ✅ 刷新列表，新增数据显示正确

#### 6.2 Network Payload 验证

打开浏览器开发者工具（F12）→ Network 标签页

**Request Payload：**
```json
{
  "employeeNo": "EMP999",
  "name": "测试员工",
  "gender": 1,           // ✅ Number 类型
  "employmentType": 1,   // ✅ Number 类型
  "status": 1,           // ✅ Number 类型
  "departmentId": 2,
  "positionId": 5,
  ...
}
```

**验收标准：**
- ✅ `gender`/`employmentType`/`status` 为数字（不带引号）
- ✅ 不包含 `genderName`/`employmentTypeName`/`statusName` 字段
- ✅ null 值正确传递（不是字符串 "null"）

#### 6.3 编辑回显验证

1. 点击某条记录的"编辑"按钮
2. 查看表单回填

**验收标准：**
- ✅ 性别下拉框正确选中（如"男"）
- ✅ 用工类型下拉框正确选中（如"全职"）
- ✅ 员工状态下拉框正确选中（如"在职"）
- ✅ 无"未选中"或显示数字的情况

---

### 步骤 7：异常场景验证

#### 7.1 空值处理

编辑员工，将性别/用工类型/状态清空（如果允许），保存后：
- ✅ 后端接收 null 值
- ✅ 数据库使用默认值（gender=0, employmentType=1, status=1）
- ✅ 前端显示"未知"或默认选项

#### 7.2 旧数据兼容

如果数据库中存在旧数据（迁移前的记录）：
- ✅ V3.0.5 迁移已清洗所有脏数据
- ✅ 中文值已转换为数字 code
- ✅ 前端正常显示

---

## 📊 验收通过标准（ALL PASS）

| 验收项 | 标准 | 状态 |
|--------|------|------|
| Flyway 迁移成功 | `flyway_schema_history` 中 `version=3.0.5`, `success=1` | ⬜ |
| 字段类型正确 | `SHOW COLUMNS` 显示 `tinyint` | ⬜ |
| 无非法值 | 三个 COUNT SQL 均为 0 | ⬜ |
| API 响应正确 | `/api/employee/list` 包含 *Name 字段 | ⬜ |
| 前端列表显示 | 三列显示中文，无数字 | ⬜ |
| 前端 payload | Network 显示三个字段为 Number | ⬜ |
| 编辑回显 | 下拉框正确选中 | ⬜ |
| 空值处理 | 显示"未知"或默认值 | ⬜ |

**验收结论：** ⬜ 通过 / ⬜ 不通过

---

## 🚨 已知问题与限制

### 1. 迁移不可逆

V3.0.5 迁移将字段类型从 VARCHAR 改为 TINYINT，**不可直接回滚**。

**影响：**
- 旧版本代码（使用 String 类型）无法兼容新数据库
- 回滚需要同时回滚代码和数据库

**建议：**
- 在测试环境充分验证后再发布生产
- 保留数据库备份

### 2. 枚举值扩展

如需新增枚举值（如新增用工类型"派遣"），需要：
1. 修改 `EmployeeEnums.java`
2. 修改 `employeeEnums.js`
3. 无需数据库迁移（TINYINT 支持 0-255）

### 3. 历史数据

V3.0.5 迁移已清洗所有历史数据，但如果存在：
- 外部系统导入的数据
- 手动修改的数据

需要重新执行数据清洗 SQL（通过 V3.0.6+ 迁移）

---

## 🔐 V3.0.5 冻结声明

**正式声明：**

从 2026-01-23 起，**V3.0.5 迁移文件已冻结（FROZEN）**，任何人不得修改其内容。

**冻结范围：**
- ✅ 文件名：`V3_0_5__employee_enum_normalize.sql`
- ✅ 文件内容：所有 SQL 语句
- ✅ 文件位置：`backend/src/main/resources/db/migration/`

**违规后果：**
- ❌ Flyway checksum mismatch 错误
- ❌ 团队成员启动失败
- ❌ 生产环境部署失败

**正确做法：**
- ✅ 创建新版本迁移：`V3_0_6__employee_enum_finalize.sql`
- ✅ 在新迁移中执行补充 SQL
- ✅ 提交 PR 前本地验证

**紧急情况：**
- 仅测试环境可删除 `flyway_schema_history` 记录后重新执行
- 生产环境严禁回滚，只能通过增量迁移修复

---

## 📚 相关文档

- **Flyway 迁移规则：** `backend/src/main/resources/db/MIGRATION_RULES.md`
- **详细使用文档：** `backend/src/main/resources/db/MIGRATION_README.md`
- **验证清单：** `backend/FLYWAY_VERIFICATION.md`
- **项目规则：** `PROJECT_RULES.md` - "数据库迁移规则"章节

---

## 🎯 后续优化建议（非必须）

1. **字典接口**（可选）
   - 创建 `/api/dict/employee` 接口
   - 前端从后端动态获取枚举选项
   - 避免前后端枚举定义不一致

2. **枚举扩展**（可选）
   - 学历（education）
   - 婚姻状况（maritalStatus）
   - 统一收敛到枚举类

3. **国际化支持**（可选）
   - 枚举 label 支持多语言
   - 前端根据语言切换显示

---

**发布验收官签字：** _______________  
**日期：** 2026-01-23  
**版本：** V3.0.5
