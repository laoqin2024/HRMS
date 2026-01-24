# Employee 接口字段契约（SSOT）

## 一、概述

本文档描述 Employee 接口的字段规则，所有规则从 `EmployeeFieldContract.java` 读取（单一事实源）。

**核心原则：**
- 所有字段规则只在 `EmployeeFieldContract` 中定义一次
- Controller / Guard / Test / Doc 全部从 Contract 读取
- 新增或删除字段，只改 Contract + 补测试
- 如果有人绕过规则，测试必须失败

---

## 二、字段作用域分类

### 2.1 WRITE（可写入字段）

保存接口允许写入的字段（入参白名单），共 **41 个字段**：

#### 基础信息（9 个）
- `id` - 员工 ID（更新时必填，新增时为空）
- `employeeNo` - 员工工号
- `name` - 姓名
- `gender` - 性别（0-未知，1-男，2-女）
- `idCard` - 身份证号 ✅ **唯一允许的身份证字段**
- `birthDate` - 出生日期
- `phone` - 手机号
- `email` - 邮箱
- `address` - 地址

#### 户籍信息（5 个）
- `hukouProvince` - 户籍省份
- `hukouCity` - 户籍城市
- `hukouDistrict` - 户籍区县
- `hukouAddressDetail` - 户籍详细地址
- `hukouPostalCode` - 户籍邮编

#### 现居信息（5 个）
- `residenceProvince` - 现居省份
- `residenceCity` - 现居城市
- `residenceDistrict` - 现居区县
- `residenceAddressDetail` - 现居详细地址
- `residencePostalCode` - 现居邮编

#### 联系人信息（4 个）
- `mailingAddress` - 邮寄地址
- `emergencyContactName` - 紧急联系人姓名
- `emergencyContactPhone` - 紧急联系人电话
- `emergencyContactAddress` - 紧急联系人地址

#### 工作信息（8 个）
- `deptId` - 部门 ID ✅ **唯一允许的部门字段**
- `positionId` - 职位 ID
- `supervisorId` - 上级 ID
- `hireDate` - 入职日期
- `employmentType` - 用工类型（1-全职，2-兼职，3-实习，4-外包，5-劳务派遣）
- `status` - 员工状态（1-在职，2-试用，3-停薪留职，4-离职）
- `resignDate` - 离职日期
- `workLocation` - 工作地点

#### 学历信息（5 个）
- `education` - 学历（0-未知，1-初中及以下，2-高中/中专，3-大专，4-本科，5-硕士，6-博士）
- `maritalStatus` - 婚姻状况（0-未知，1-未婚，2-已婚，3-离异，4-丧偶）
- `graduationSchool` - 毕业学校
- `graduationDate` - 毕业日期
- `major` - 专业

#### 备注（1 个）
- `remark` - 备注

---

### 2.2 READ_ONLY（只读字段）

只能出现在返回结果中的字段（输出字段，禁止写入），共 **8 个字段**：

#### 输出派生字段（6 个）
- `genderName` - 性别名称（由后端计算）
- `employmentTypeName` - 用工类型名称（由后端计算）
- `statusName` - 员工状态名称（由后端计算）
- `educationName` - 学历名称（由后端计算）
- `maritalStatusName` - 婚姻状况名称（由后端计算）
- `age` - 年龄（由 birthDate 计算）

#### 系统字段（2 个）
- `createTime` - 创建时间（由后端自动设置）
- `updateTime` - 更新时间（由后端自动设置）

---

### 2.3 FORBIDDEN（禁止字段）

任何情况下都不允许使用的字段（永久禁止），共 **32 个字段**：

#### 历史兼容字段（2 个）
- ❌ `departmentId` - **永久禁止，已收敛为 deptId**
- ❌ `idCardNo` - **永久禁止，已收敛为 idCard**

#### 下划线风格字段（30 个）
- ❌ `dept_id` - 下划线风格，禁止使用
- ❌ `position_id` - 下划线风格，禁止使用
- ❌ `supervisor_id` - 下划线风格，禁止使用
- ❌ `hire_date` - 下划线风格，禁止使用
- ❌ `employment_type` - 下划线风格，禁止使用
- ❌ `birth_date` - 下划线风格，禁止使用
- ❌ `id_card` - 下划线风格，禁止使用
- ❌ `employee_no` - 下划线风格，禁止使用
- ❌ `work_location` - 下划线风格，禁止使用
- ❌ `resign_date` - 下划线风格，禁止使用
- ❌ `graduation_date` - 下划线风格，禁止使用
- ❌ `graduation_school` - 下划线风格，禁止使用
- ❌ `marital_status` - 下划线风格，禁止使用
- ❌ `emergency_contact_name` - 下划线风格，禁止使用
- ❌ `emergency_contact_phone` - 下划线风格，禁止使用
- ❌ `emergency_contact_address` - 下划线风格，禁止使用
- ❌ `hukou_province` - 下划线风格，禁止使用
- ❌ `hukou_city` - 下划线风格，禁止使用
- ❌ `hukou_district` - 下划线风格，禁止使用
- ❌ `hukou_address_detail` - 下划线风格，禁止使用
- ❌ `hukou_postal_code` - 下划线风格，禁止使用
- ❌ `residence_province` - 下划线风格，禁止使用
- ❌ `residence_city` - 下划线风格，禁止使用
- ❌ `residence_district` - 下划线风格，禁止使用
- ❌ `residence_address_detail` - 下划线风格，禁止使用
- ❌ `residence_postal_code` - 下划线风格，禁止使用
- ❌ `mailing_address` - 下划线风格，禁止使用
- ❌ `create_time` - 下划线风格，禁止使用
- ❌ `update_time` - 下划线风格，禁止使用

---

## 三、核心规则（永久禁止违反）

### 3.1 部门字段收敛

- ✅ **允许**：`deptId`（入参和出参）
- ❌ **禁止**：`departmentId`（任何场景）
- ❌ **禁止**：`dept_id`（下划线风格）

**说明**：`deptId` 是唯一允许的部门字段，`departmentId` 已永久禁止。

### 3.2 身份证字段收敛

- ✅ **允许**：`idCard`（入参和出参）
- ❌ **禁止**：`idCardNo`（任何场景）
- ❌ **禁止**：`id_card`（下划线风格）

**说明**：`idCard` 是唯一允许的身份证字段，`idCardNo` 已永久禁止。

### 3.3 禁止同时输出同义字段

- 接口返回 JSON 中不得同时出现 `deptId` 和 `departmentId`
- 接口返回 JSON 中不得同时出现 `idCard` 和 `idCardNo`

### 3.4 禁止硬编码字段列表

- 所有字段集合必须从 `EmployeeFieldContract` 读取
- 禁止在 Controller/Test/Doc 中硬编码 `Set.of("deptId", "name", ...)`

---

## 四、接口行为规范

### 4.1 保存接口（POST /employee）

**允许提交的字段**：只允许 WRITE 作用域的 41 个字段

**禁止提交的字段**：
- FORBIDDEN 字段（如 `departmentId`、`idCardNo`）→ 返回 `code=400`
- READ_ONLY 字段（如 `age`、`genderName`、`createTime`）→ 返回 `code=400`

**错误示例**：
```json
{
  "name": "张三",
  "deptId": 1,
  "departmentId": 1,  // ❌ 禁止字段，返回 400
  "createTime": "2024-01-01"  // ❌ 只读字段，返回 400
}
```

**正确示例**：
```json
{
  "name": "张三",
  "deptId": 1,
  "gender": 1,
  "phone": "13800138000"
}
```

---

### 4.2 查询接口（GET /employee/list、GET /employee/{id}）

**允许返回的字段**：WRITE + READ_ONLY = 49 个字段

**禁止返回的字段**：FORBIDDEN 字段（如 `departmentId`、`idCardNo`）

**验证方式**：
- 开发环境：`ApiFieldWhitelistGuard` 自动检测，发现禁止字段返回 500 错误
- 契约测试：`EmployeeApiContractTest` 自动验证，发现禁止字段测试失败

---

## 五、变更流程

### 5.1 新增字段

**步骤**：
1. 修改 `EmployeeFieldContract.java`，添加字段定义并设置 `FieldScope`
2. 修改 `EmployeeSaveRequest.java`（如果是 WRITE 字段）
3. 修改 `EmployeeVO.java`（如果是 WRITE 或 READ_ONLY 字段）
4. 修改 `EmployeeServiceImpl.convertToVO()`，添加字段映射
5. 运行 `mvn test -Dtest=EmployeeApiContractTest`，确保测试通过
6. 更新本文档

**示例**：新增 `nickname` 字段（可写入）

```java
// 1. 在 EmployeeFieldContract 中添加
NICKNAME("nickname", FieldScope.WRITE, "昵称"),

// 2. 在 EmployeeSaveRequest 中添加
private String nickname;

// 3. 在 EmployeeVO 中添加
private String nickname;

// 4. 在 EmployeeServiceImpl.convertToVO() 中添加
vo.setNickname(employee.getNickname());

// 5. 运行测试
mvn test -Dtest=EmployeeApiContractTest
```

---

### 5.2 删除字段

**步骤**：
1. 从 `EmployeeFieldContract.java` 中删除字段定义
2. 从 `EmployeeSaveRequest.java` 和 `EmployeeVO.java` 中删除字段
3. 从 `EmployeeServiceImpl.convertToVO()` 中删除字段映射
4. 运行 `mvn test -Dtest=EmployeeApiContractTest`，确保测试通过
5. 更新本文档

---

### 5.3 字段收敛（如 departmentId → deptId）

**步骤**：
1. 在 `EmployeeFieldContract.java` 中将旧字段标记为 `FORBIDDEN`
2. 确保 `EmployeeVO.java` 中只有新字段（如 `deptId`），没有旧字段（如 `departmentId`）
3. 运行 `mvn test -Dtest=EmployeeApiContractTest`，确保测试通过
4. 验证接口返回不包含旧字段
5. 更新本文档

---

## 六、契约测试

### 6.1 测试文件

`backend/src/test/java/com/hrms/core/employee/EmployeeApiContractTest.java`

### 6.2 测试覆盖

1. **输出字段白名单**：验证 `/employee/list` 和 `/employee/{id}` 返回的字段符合 `readableResponseKeys()`
2. **禁止字段检测**：验证响应不包含 `forbiddenKeys()`（重点：`departmentId`、`idCardNo`）
3. **枚举字段类型**：验证枚举字段（gender、employmentType、status）是数字类型
4. **入参字段白名单**：验证 `POST /employee` 只允许提交 `writableKeys()`
5. **禁止字段拒绝**：验证提交 `departmentId`、`idCardNo` 等返回 `code=400`
6. **只读字段拒绝**：验证提交 `age`、`genderName`、`createTime` 等返回 `code=400`

### 6.3 运行测试

```bash
# 运行所有契约测试
mvn test -Dtest=EmployeeApiContractTest

# 运行单个测试
mvn test -Dtest=EmployeeApiContractTest#testListShouldReturnWhitelistFieldsOnly
```

### 6.4 测试失败处理

**如果测试失败**：
1. 检查 `EmployeeFieldContract` 是否正确定义字段
2. 检查 `EmployeeVO` 是否包含非白名单字段
3. 检查 `EmployeeServiceImpl.convertToVO()` 是否映射了禁止字段
4. 检查 `EmployeeController` 是否正确调用 `EmployeeFieldContract.validateWrite()`

---

## 七、常见问题

### Q1：为什么要使用 SSOT？

**A**：避免字段规则散落在多个地方，导致：
- 字段漂移（前后端不一致）
- 测试硬编码（规则变化测试不跟着变）
- 文档过时（文档与代码不同步）
- 历史包袱（departmentId / idCardNo 等重复字段）

### Q2：如何确保规则不被绕过？

**A**：通过契约测试强制执行：
- 测试从 `EmployeeFieldContract` 读取规则
- 如果有人绕过规则（如在 VO 中添加 `departmentId`），测试会失败
- 测试失败 → CI/CD 阻止合并 → 规则得到保障

### Q3：前端如何知道哪些字段可以提交？

**A**：
- 查看本文档的 "2.1 WRITE（可写入字段）" 章节
- 或者查看 `EmployeeFieldContract.java` 中 `FieldScope.WRITE` 的字段
- 或者调用接口，提交非法字段会返回 400 错误并提示字段名

### Q4：为什么 departmentId 被禁止？

**A**：
- 历史上存在 `deptId` 和 `departmentId` 两个字段表示同一语义
- 为避免混乱，统一收敛为 `deptId`
- `departmentId` 被标记为 `FORBIDDEN`，任何使用都会被拒绝

### Q5：如何添加新的派生字段（如 deptName）？

**A**：
1. 在 `EmployeeFieldContract` 中添加 `DEPT_NAME("deptName", FieldScope.READ_ONLY, "部门名称")`
2. 在 `EmployeeVO` 中添加 `private String deptName;`
3. 在 `EmployeeServiceImpl.convertToVO()` 中计算并设置 `vo.setDeptName(...)`
4. 运行测试确保通过

---

## 八、参考资料

- **SSOT 原则**：`PROJECT_RULES.md` 第八章
- **字段契约源码**：`backend/src/main/java/com/hrms/core/employee/contract/EmployeeFieldContract.java`
- **契约测试源码**：`backend/src/test/java/com/hrms/core/employee/EmployeeApiContractTest.java`
- **Controller 实现**：`backend/src/main/java/com/hrms/core/employee/controller/EmployeeController.java`

---

## 九、版本历史

| 版本 | 日期 | 变更说明 |
|------|------|----------|
| V3.1.0 | 2026-01-24 | 初始版本，实施 SSOT 架构，收敛 deptId/departmentId、idCard/idCardNo |

---

**最后更新**：2026-01-24  
**维护者**：HRMS Team
