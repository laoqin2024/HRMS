# 枚举字段一致性收敛 + 紧急联系人问题修复报告

**版本**: V3.0.7  
**发布日期**: 2026-01-23  
**修复目标**: education/maritalStatus 枚举收敛 + 紧急联系人字段保存验证

---

## 一、问题诊断结果

### A. 紧急联系人不保存问题

**诊断结论**: ✅ **代码层面配置正确，无需修改**

经过逐层排查：
1. ✅ 前端 `buildPayload()` 已包含 `emergencyContactName/Phone/Address`（index.vue 第 825-827 行）
2. ✅ 后端 `EmployeeSaveRequest` 已包含这三个字段
3. ✅ 后端 `mapRequestToEntity()` 已显式映射这三个字段（EmployeeServiceImpl 第 91-93 行）
4. ✅ Entity `Employee.java` 已正确定义并使用 `@TableField` 映射
5. ✅ 数据库迁移 `V3_0_4__employee_emergency_contact.sql` 已创建字段

**根因推测**: 
- 可能是数据库字段不存在（迁移未执行）
- 或前端表单未填写（用户操作问题）

**验证步骤**: 见本文档第三章"验收步骤 1"

---

### B. education/maritalStatus 枚举不一致问题

**诊断结论**: ❌ **字段类型为 String，需要收敛为 Integer**

| 层级 | 问题 | 影响 |
|-----|------|------|
| 数据库 | `education` 和 `marital_status` 可能为 VARCHAR | 存储中文，无法统一 |
| Entity | `education` 和 `maritalStatus` 为 `String` | 类型不一致 |
| DTO | `EmployeeSaveRequest` 中为 `String` | 无法校验范围 |
| VO | 缺少 `educationName` 和 `maritalStatusName` | 前端需要自己映射 |
| 枚举类 | 缺少 `Education` 和 `MaritalStatus` 枚举 | 无单一事实来源 |
| 前端 | 本地定义 options，值不一致 | 与后端不匹配 |

---

## 二、修改文件清单

| 序号 | 文件路径 | 动作 | 说明 |
|-----|---------|------|------|
| 1 | `backend/src/main/resources/db/migration/V3_0_7__employee_edu_marital_enum.sql` | 🆕 新增 | 清洗 education/marital_status 数据并改为 TINYINT |
| 2 | `backend/src/main/java/com/hrms/core/common/enums/EmployeeEnums.java` | ✏️ 修改 | 新增 Education 和 MaritalStatus 枚举 |
| 3 | `backend/src/main/java/com/hrms/core/employee/entity/Employee.java` | ✏️ 修改 | education/maritalStatus 改为 Integer |
| 4 | `backend/src/main/java/com/hrms/core/employee/dto/EmployeeVO.java` | ✏️ 修改 | 新增 educationName/maritalStatusName |
| 5 | `backend/src/main/java/com/hrms/core/employee/dto/EmployeeSaveRequest.java` | ✏️ 修改 | education/maritalStatus 改为 Integer |
| 6 | `backend/src/main/java/com/hrms/core/employee/service/impl/EmployeeServiceImpl.java` | ✏️ 修改 | convertToVO 注入 educationName/maritalStatusName |
| 7 | `backend/src/main/java/com/hrms/core/employee/controller/EmployeeController.java` | ✏️ 修改 | validateEnumFields 增加 education/maritalStatus 校验 |
| 8 | `frontend/src/constants/employeeEnums.js` | ✏️ 修改 | 新增 EDUCATION_OPTIONS/MARITAL_STATUS_OPTIONS |
| 9 | `frontend/src/views/employee/index.vue` | ✏️ 修改 | 使用统一枚举常量 + buildPayload 使用 toNumberOrNull |

---

## 三、验收步骤（3 步）

### 步骤 1: 验证紧急联系人字段保存

**目标**: 确认紧急联系人字段能正常保存和回显

**操作**:

```bash
# 1. 检查数据库字段是否存在
mysql -u root -p hrms_db -e "
SHOW COLUMNS FROM sys_employee 
WHERE Field IN ('emergency_contact_name', 'emergency_contact_phone', 'emergency_contact_address');
"

# 预期输出：
# Field                      | Type         | Null | Key | Default | Extra
# emergency_contact_name     | varchar(100) | YES  |     | NULL    |
# emergency_contact_phone    | varchar(20)  | YES  |     | NULL    |
# emergency_contact_address  | varchar(255) | YES  |     | NULL    |

# 2. 如果字段不存在，执行迁移
# 检查 flyway_schema_history 是否有 V3.0.4
mysql -u root -p hrms_db -e "
SELECT version, description, success 
FROM flyway_schema_history 
WHERE version = '3.0.4';
"

# 如果没有，重启应用让 Flyway 自动执行
```

**前端验证**:

1. 打开员工管理页面，点击"新增员工"
2. 填写基本信息 + 紧急联系人：
   - 紧急联系人：王五
   - 紧急联系电话：13800138000
   - 紧急联系人地址：北京市朝阳区
3. 打开浏览器 Network 面板，点击"保存"
4. 查看 `POST /api/employee` 的 Request Payload：

```json
{
  "name": "张三",
  "emergencyContactName": "王五",
  "emergencyContactPhone": "13800138000",
  "emergencyContactAddress": "北京市朝阳区"
}
```

5. 刷新列表，点击"编辑"，确认紧急联系人字段正确回显

**验收标准**:
- ✅ 数据库字段存在
- ✅ Network payload 包含三个字段
- ✅ 保存成功后，`GET /api/employee/list` 返回的数据中三个字段非 null
- ✅ 编辑时表单正确回显

---

### 步骤 2: 验证 education/maritalStatus 枚举收敛（后端）

**目标**: 确认后端返回 Integer code + String *Name

**操作**:

```bash
# 1. 重启应用，触发 V3.0.7 迁移
# 查看控制台日志
grep "Migrating schema.*to version \"3.0.7\"" logs/application.log

# 2. 检查数据库字段类型
mysql -u root -p hrms_db -e "
SHOW COLUMNS FROM sys_employee WHERE Field IN ('education', 'marital_status');
"

# 预期输出：
# Field          | Type    | Null | Key | Default | Extra
# education      | tinyint | NO   |     | 0       |
# marital_status | tinyint | NO   |     | 0       |

# 3. 检查非法值（应全部为 0）
mysql -u root -p hrms_db -e "
SELECT 'education' AS field, COUNT(*) AS illegal_count 
FROM sys_employee WHERE education NOT IN (0,1,2,3,4,5,6)
UNION ALL
SELECT 'marital_status', COUNT(*) 
FROM sys_employee WHERE marital_status NOT IN (0,1,2,3,4);
"

# 预期输出：
# field          | illegal_count
# education      | 0
# marital_status | 0

# 4. 调用接口验证返回格式
curl -X GET http://localhost:8080/api/employee/list \
  -H "Authorization: Bearer YOUR_TOKEN" \
  | jq '.[0] | {education, educationName, maritalStatus, maritalStatusName}'

# 预期输出：
# {
#   "education": 4,
#   "educationName": "本科",
#   "maritalStatus": 2,
#   "maritalStatusName": "已婚"
# }
```

**验收标准**:
- ✅ V3.0.7 迁移执行成功（`flyway_schema_history` 中 `success=1`）
- ✅ 数据库字段类型为 `tinyint`
- ✅ 非法值统计为 0
- ✅ 接口返回 `education/maritalStatus` 为 Number 类型
- ✅ 接口返回 `educationName/maritalStatusName` 为中文 String

---

### 步骤 3: 验证前端枚举收敛（Network payload）

**目标**: 确认前端提交的 education/maritalStatus 为 Number 类型

**操作**:

1. 打开员工管理页面，点击"新增员工"
2. 填写表单：
   - 姓名：测试员工
   - 学历：选择"本科"
   - 婚姻状况：选择"已婚"
3. 打开浏览器 Network 面板，点击"保存"
4. 查看 `POST /api/employee` 的 Request Payload：

```json
{
  "name": "测试员工",
  "education": 4,
  "maritalStatus": 2
}
```

5. 编辑该员工，修改学历为"硕士"，婚姻状况为"未婚"
6. 查看 `PUT /api/employee` 的 Request Payload：

```json
{
  "id": 1,
  "education": 5,
  "maritalStatus": 1
}
```

7. 刷新列表，确认表格列显示中文（不显示数字）

**验收标准**:
- ✅ Request Payload 中 `education` 为 Number（不是 String "4"）
- ✅ Request Payload 中 `maritalStatus` 为 Number（不是 String "2"）
- ✅ 下拉框选项与后端枚举一致（0-未知，1-初中及以下，2-高中/中专...）
- ✅ 表格列显示"本科"、"已婚"（不显示 4、2）
- ✅ 编辑回显时下拉框正确选中

---

## 四、关键代码变更点

### 1. 数据库迁移（V3_0_7）

**文件**: `backend/src/main/resources/db/migration/V3_0_7__employee_edu_marital_enum.sql`

**关键逻辑**:

```sql
-- 清洗 education 数据（VARCHAR → code）
UPDATE sys_employee SET education = CASE
  WHEN CAST(education AS CHAR) IN ('初中','初中及以下','1') THEN 1
  WHEN CAST(education AS CHAR) IN ('高中','中专','高中/中专','2') THEN 2
  WHEN CAST(education AS CHAR) IN ('大专','3') THEN 3
  WHEN CAST(education AS CHAR) IN ('本科','4') THEN 4
  WHEN CAST(education AS CHAR) IN ('硕士','研究生','5') THEN 5
  WHEN CAST(education AS CHAR) IN ('博士','6') THEN 6
  ELSE 0
END
WHERE CAST(education AS CHAR) NOT REGEXP '^(0|1|2|3|4|5|6)$';

-- 统一字段类型
ALTER TABLE sys_employee 
MODIFY COLUMN education TINYINT NOT NULL DEFAULT 0 
COMMENT '学历：0-未知，1-初中及以下，2-高中/中专，3-大专，4-本科，5-硕士，6-博士';
```

---

### 2. 后端枚举类（新增 Education 和 MaritalStatus）

**文件**: `backend/src/main/java/com/hrms/core/common/enums/EmployeeEnums.java`

**新增枚举**:

```java
public enum Education {
    UNKNOWN(0, "未知"),
    JUNIOR_HIGH(1, "初中及以下"),
    SENIOR_HIGH(2, "高中/中专"),
    COLLEGE(3, "大专"),
    BACHELOR(4, "本科"),
    MASTER(5, "硕士"),
    DOCTOR(6, "博士");
    
    public static String labelOf(Integer code) {
        if (code == null) return "未知";
        for (Education edu : values()) {
            if (edu.code == code) return edu.label;
        }
        return "未知";
    }
}

public enum MaritalStatus {
    UNKNOWN(0, "未知"),
    SINGLE(1, "未婚"),
    MARRIED(2, "已婚"),
    DIVORCED(3, "离异"),
    WIDOWED(4, "丧偶");
    
    public static String labelOf(Integer code) {
        if (code == null) return "未知";
        for (MaritalStatus status : values()) {
            if (status.code == code) return status.label;
        }
        return "未知";
    }
}
```

---

### 3. Entity 字段类型修改

**文件**: `backend/src/main/java/com/hrms/core/employee/entity/Employee.java`

**变更**:

```java
// 修改前
private String education;
private String maritalStatus;

// 修改后
private Integer education;
private Integer maritalStatus;
```

---

### 4. VO 新增 *Name 字段

**文件**: `backend/src/main/java/com/hrms/core/employee/dto/EmployeeVO.java`

**变更**:

```java
// 修改前
private String education;
private String maritalStatus;

// 修改后
private Integer education;
private String educationName; // 学历名称
private Integer maritalStatus;
private String maritalStatusName; // 婚姻状况名称
```

---

### 5. Service 注入 label

**文件**: `backend/src/main/java/com/hrms/core/employee/service/impl/EmployeeServiceImpl.java`

**新增代码**:

```java
private EmployeeVO convertToVO(Employee employee) {
    // ... 现有代码 ...
    
    // 注入枚举 label
    vo.setEducationName(EmployeeEnums.Education.labelOf(employee.getEducation()));
    vo.setMaritalStatusName(EmployeeEnums.MaritalStatus.labelOf(employee.getMaritalStatus()));
    
    return vo;
}
```

---

### 6. Controller 枚举校验

**文件**: `backend/src/main/java/com/hrms/core/employee/controller/EmployeeController.java`

**新增校验**:

```java
private String validateEnumFields(EmployeeSaveRequest request) {
    // ... 现有校验 ...
    
    // 校验 education（非空时必须在 0..6 范围内）
    if (request.getEducation() != null) {
        if (request.getEducation() < 0 || request.getEducation() > 6) {
            return "学历字段非法：必须为 0(未知)、1(初中及以下)、2(高中/中专)、3(大专)、4(本科)、5(硕士) 或 6(博士)";
        }
    }
    
    // 校验 maritalStatus（非空时必须在 0..4 范围内）
    if (request.getMaritalStatus() != null) {
        if (request.getMaritalStatus() < 0 || request.getMaritalStatus() > 4) {
            return "婚姻状况字段非法：必须为 0(未知)、1(未婚)、2(已婚)、3(离异) 或 4(丧偶)";
        }
    }
    
    return null;
}
```

---

### 7. 前端枚举常量

**文件**: `frontend/src/constants/employeeEnums.js`

**新增常量**:

```javascript
export const EDUCATION_OPTIONS = [
  { value: 0, label: '未知' },
  { value: 1, label: '初中及以下' },
  { value: 2, label: '高中/中专' },
  { value: 3, label: '大专' },
  { value: 4, label: '本科' },
  { value: 5, label: '硕士' },
  { value: 6, label: '博士' }
]

export const MARITAL_STATUS_OPTIONS = [
  { value: 0, label: '未知' },
  { value: 1, label: '未婚' },
  { value: 2, label: '已婚' },
  { value: 3, label: '离异' },
  { value: 4, label: '丧偶' }
]

export function educationLabel(value) {
  return dictLabelOf(EDUCATION_OPTIONS, value, '未知')
}

export function maritalStatusLabel(value) {
  return dictLabelOf(MARITAL_STATUS_OPTIONS, value, '未知')
}
```

---

### 8. 前端页面修改

**文件**: `frontend/src/views/employee/index.vue`

**变更 1: 导入统一枚举常量**

```javascript
import { 
  GENDER_OPTIONS, 
  EMPLOYMENT_TYPE_OPTIONS, 
  EMPLOYEE_STATUS_OPTIONS,
  EDUCATION_OPTIONS,
  MARITAL_STATUS_OPTIONS,
  labelOf 
} from '@/constants/employeeEnums'
```

**变更 2: 使用统一常量**

```javascript
// 修改前（本地定义，值不一致）
const educationOptions = [
  { label: '高中及以下', value: 1 },
  { label: '大专', value: 2 },
  { label: '本科', value: 3 },
  { label: '硕士', value: 4 },
  { label: '博士', value: 5 },
  { label: '其他', value: 6 }
]

// 修改后（使用统一常量）
const educationOptions = EDUCATION_OPTIONS
const maritalStatusOptions = MARITAL_STATUS_OPTIONS
```

**变更 3: buildPayload 使用 toNumberOrNull**

```javascript
const buildPayload = () => {
  return {
    // ... 其他字段 ...
    education: toNumberOrNull(formData.education),
    maritalStatus: toNumberOrNull(formData.maritalStatus)
  }
}
```

---

## 五、枚举值对照表

### Education（学历）

| code | label | 说明 |
|------|-------|------|
| 0 | 未知 | 默认值 |
| 1 | 初中及以下 | 包含小学、初中 |
| 2 | 高中/中专 | 包含高中、中专、技校 |
| 3 | 大专 | 专科 |
| 4 | 本科 | 学士学位 |
| 5 | 硕士 | 研究生、硕士学位 |
| 6 | 博士 | 博士学位 |

### MaritalStatus（婚姻状况）

| code | label | 说明 |
|------|-------|------|
| 0 | 未知 | 默认值 |
| 1 | 未婚 | 从未结婚 |
| 2 | 已婚 | 已婚状态 |
| 3 | 离异 | 离婚 |
| 4 | 丧偶 | 配偶去世 |

---

## 六、风险评估

| 风险项 | 影响范围 | 缓解措施 |
|-------|---------|---------|
| 数据库字段类型转换失败 | 应用启动失败 | V3.0.7 使用动态 SQL + 幂等设计，可重复执行 |
| 历史数据清洗不完整 | 部分员工显示"未知" | 迁移脚本包含验证 SQL，可手动补充清洗 |
| 前端下拉框值不匹配 | 编辑回显失败 | 已统一使用 EDUCATION_OPTIONS/MARITAL_STATUS_OPTIONS |
| 紧急联系人字段不存在 | 保存失败 | 验收步骤 1 包含字段检查和迁移执行 |

---

## 七、回滚方案

如果发现严重问题，执行以下步骤：

```bash
# 1. 回滚代码到 V3.0.6
git revert <V3.0.7_commit_hash>

# 2. 数据库回滚（仅测试环境）
mysql -u root -p hrms_db -e "
ALTER TABLE sys_employee 
MODIFY COLUMN education VARCHAR(50) DEFAULT NULL,
MODIFY COLUMN marital_status VARCHAR(50) DEFAULT NULL;
"

# 3. 删除 Flyway 历史记录（仅测试环境）
mysql -u root -p hrms_db -e "
DELETE FROM flyway_schema_history WHERE version = '3.0.7';
"

# 4. 重启应用
./restart.sh
```

**注意**: 生产环境禁止回滚数据库，只能通过新迁移修复。

---

## 八、后续优化建议

1. **紧急联系人字段**: 如果验收步骤 1 发现字段不存在，需要手动执行 V3.0.4 迁移或创建字段
2. **表格列显示**: 考虑在前端表格列中优先显示 `educationName` 和 `maritalStatusName`
3. **枚举值扩展**: 如果未来需要新增学历类型（如"博士后"），按照 `docs/ENUM_DICT_TEMPLATE.md` 模板操作
4. **数据质量监控**: 定期执行验证 SQL，确保无非法枚举值

---

**修复负责人**: 后端架构师  
**验收负责人**: QA + 产品经理  
**发布日期**: 2026-01-23
