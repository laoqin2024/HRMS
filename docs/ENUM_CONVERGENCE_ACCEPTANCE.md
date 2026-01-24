# HRMS 枚举收敛最小验收步骤

**版本**: V3.0.6  
**发布日期**: 2026-01-23  
**验收目标**: 确保枚举/字典工程规范落地，防止类型不一致、NaN、回显失败等问题

---

## 验收步骤（10 步）

### 步骤 1: 检查 Flyway 迁移冻结规则

**目标**: 确认已执行迁移文件未被修改

**操作**:

```bash
# 1. 查看 flyway_schema_history 表
mysql -u root -p hrms_db -e "
SELECT version, description, checksum, installed_on, success 
FROM flyway_schema_history 
WHERE version IN ('3.0.5', '3.0.6')
ORDER BY installed_rank;
"

# 预期输出：
# version | description              | checksum    | installed_on        | success
# 3.0.5   | employee enum normalize  | <checksum1> | 2026-01-23 10:00:00 | 1
# 3.0.6   | employee enum finalize   | <checksum2> | 2026-01-23 10:00:05 | 1

# 2. 检查迁移文件是否被修改（checksum 应保持不变）
# 如果重启应用后报 "Migration checksum mismatch"，说明文件被修改，违反 FROZEN 规则
```

**验收标准**:
- ✅ V3.0.5 和 V3.0.6 的 `success = 1`
- ✅ 重启应用不报 checksum 错误
- ✅ 迁移文件内容与 Git 历史一致

---

### 步骤 2: 验证数据库字段类型和数据完整性

**目标**: 确认三个枚举字段为 TINYINT，无非法值和 NULL 值

**操作**:

```sql
-- 1. 检查字段类型
SHOW COLUMNS FROM sys_employee WHERE Field IN ('gender', 'employment_type', 'status');

-- 预期输出：
-- Field            | Type    | Null | Key | Default | Extra
-- gender           | tinyint | NO   |     | 0       |
-- employment_type  | tinyint | NO   |     | 1       |
-- status           | tinyint | NO   |     | 1       |

-- 2. 检查非法值（应全部为 0）
SELECT 
    'gender' AS field,
    COUNT(*) AS illegal_count
FROM sys_employee 
WHERE gender NOT IN (0, 1, 2)
UNION ALL
SELECT 
    'employment_type',
    COUNT(*)
FROM sys_employee 
WHERE employment_type NOT IN (1, 2, 3, 4, 5)
UNION ALL
SELECT 
    'status',
    COUNT(*)
FROM sys_employee 
WHERE status NOT IN (1, 2, 3, 4);

-- 预期输出：
-- field            | illegal_count
-- gender           | 0
-- employment_type  | 0
-- status           | 0

-- 3. 检查 NULL 值（应全部为 0）
SELECT 
    COUNT(*) AS gender_null_count
FROM sys_employee 
WHERE gender IS NULL
UNION ALL
SELECT COUNT(*) FROM sys_employee WHERE employment_type IS NULL
UNION ALL
SELECT COUNT(*) FROM sys_employee WHERE status IS NULL;

-- 预期输出：全部为 0

-- 4. 查看数据分布
SELECT 
    gender,
    COUNT(*) AS count,
    CONCAT(ROUND(COUNT(*) * 100.0 / (SELECT COUNT(*) FROM sys_employee), 2), '%') AS percentage
FROM sys_employee 
GROUP BY gender 
ORDER BY gender;
```

**验收标准**:
- ✅ 三个字段类型均为 `tinyint`
- ✅ 非法值统计全部为 0
- ✅ NULL 值统计全部为 0
- ✅ 数据分布合理（无异常集中）

---

### 步骤 3: 验证后端接口返回 code + *Name 字段

**目标**: 确认 VO 同时返回 Integer code 和 String *Name

**操作**:

```bash
# 1. 调用员工列表接口
curl -X GET http://localhost:8080/api/employee/list \
  -H "Authorization: Bearer YOUR_TOKEN" \
  | jq '.[0] | {gender, genderName, employmentType, employmentTypeName, status, statusName}'

# 预期输出：
# {
#   "gender": 1,
#   "genderName": "男",
#   "employmentType": 1,
#   "employmentTypeName": "全职",
#   "status": 1,
#   "statusName": "在职"
# }

# 2. 调用员工详情接口
curl -X GET http://localhost:8080/api/employee/1 \
  -H "Authorization: Bearer YOUR_TOKEN" \
  | jq '{gender, genderName, employmentType, employmentTypeName, status, statusName}'
```

**验收标准**:
- ✅ `gender/employmentType/status` 为 Number 类型（不是 String）
- ✅ `genderName/employmentTypeName/statusName` 为中文 String
- ✅ code 和 name 对应关系正确（如 gender=1 对应 genderName="男"）

---

### 步骤 4: 验证后端枚举校验（400 错误）

**目标**: 确认 Controller 能正确拦截非法枚举值并返回 400 错误

**操作**:

```bash
# 1. 提交非法 gender 值
curl -X POST http://localhost:8080/api/employee \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_TOKEN" \
  -d '{
    "name": "测试员工",
    "gender": 99,
    "employmentType": 1,
    "status": 1
  }' \
  | jq '{code, message}'

# 预期输出：
# {
#   "code": 400,
#   "message": "性别字段非法：必须为 0(未知)、1(男) 或 2(女)"
# }

# 2. 提交非法 employmentType 值
curl -X POST http://localhost:8080/api/employee \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_TOKEN" \
  -d '{
    "name": "测试员工",
    "gender": 1,
    "employmentType": 99,
    "status": 1
  }' \
  | jq '{code, message}'

# 预期输出：
# {
#   "code": 400,
#   "message": "用工类型字段非法：必须为 1(全职)、2(兼职)、3(实习)、4(外包) 或 5(劳务派遣)"
# }

# 3. 提交合法值（应成功）
curl -X POST http://localhost:8080/api/employee \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_TOKEN" \
  -d '{
    "name": "张三",
    "gender": 1,
    "employmentType": 1,
    "status": 1,
    "deptId": 1,
    "hireDate": "2026-01-15"
  }' \
  | jq '{code, message}'

# 预期输出：
# {
#   "code": 200,
#   "message": "保存成功"
# }
```

**验收标准**:
- ✅ 非法枚举值返回 `code: 400`
- ✅ `message` 包含具体错误信息（不是通用 500 错误）
- ✅ 合法值能正常保存

---

### 步骤 5: 验证前端列表显示中文（不显示数字）

**目标**: 确认表格列优先显示 `*Name` 字段

**操作**:

1. 打开浏览器访问 `http://localhost:3000/employee`（或实际前端地址）
2. 查看员工列表表格
3. 检查"性别"、"用工类型"、"状态"列

**验收标准**:
- ✅ 性别列显示"男"/"女"（不显示 1/2）
- ✅ 用工类型列显示"全职"/"兼职"等（不显示 1/2/3）
- ✅ 状态列显示"在职"/"试用"等（不显示 1/2/3）
- ✅ 无 `undefined` 或空白显示

---

### 步骤 6: 验证前端新增员工（Network payload 检查）

**目标**: 确认提交的枚举字段为 Number 类型，无 NaN

**操作**:

1. 打开浏览器开发者工具（F12）→ Network 面板
2. 点击"新增员工"按钮
3. 填写表单：
   - 姓名：测试员工
   - 性别：选择"男"
   - 用工类型：选择"全职"
   - 状态：选择"在职"
4. 点击"保存"
5. 查看 Network 面板中的 `POST /api/employee` 请求

**验收标准**:
- ✅ Request Payload 中 `gender: 1`（Number 类型，不是 "1" 或 NaN）
- ✅ Request Payload 中 `employmentType: 1`（Number 类型）
- ✅ Request Payload 中 `status: 1`（Number 类型）
- ✅ 响应 `code: 200, message: "保存成功"`

**反例（错误情况）**:
```json
// ❌ 错误：字段为 String
{
  "gender": "1",
  "employmentType": "1"
}

// ❌ 错误：字段为 NaN
{
  "gender": NaN,
  "employmentType": 1
}
```

---

### 步骤 7: 验证前端编辑回显（下拉框正确选中）

**目标**: 确认编辑员工时，枚举字段下拉框能正确选中

**操作**:

1. 在员工列表中点击某个员工的"编辑"按钮
2. 检查表单回显：
   - 性别下拉框是否选中正确值（如"男"）
   - 用工类型下拉框是否选中正确值（如"全职"）
   - 状态下拉框是否选中正确值（如"在职"）
3. 修改性别为"女"，点击"保存"
4. 查看 Network 面板中的 `PUT /api/employee` 请求

**验收标准**:
- ✅ 下拉框正确选中（不是空白）
- ✅ Request Payload 中 `gender: 2`（Number 类型）
- ✅ 响应 `code: 200, message: "更新成功"`
- ✅ 刷新列表后，性别显示"女"

---

### 步骤 8: 验证前端空值处理（不提交 NaN）

**目标**: 确认清空枚举字段后提交不会产生 NaN

**操作**:

1. 点击"新增员工"
2. 填写必填字段（姓名等）
3. 性别/用工类型/状态**不选择**（保持空白）
4. 点击"保存"
5. 查看 Network 面板中的 `POST /api/employee` 请求

**验收标准**:
- ✅ Request Payload 中 `gender: null`（不是 NaN 或 ""）
- ✅ Request Payload 中 `employmentType: null`
- ✅ Request Payload 中 `status: null`
- ✅ 后端能正常处理（使用默认值或返回校验错误）

---

### 步骤 9: 验证新增枚举字段按模板落地

**目标**: 确认按模板新增枚举字段能无脑落地

**操作**:

1. 按照 `docs/ENUM_DICT_TEMPLATE.md` 模板新增"婚姻状况"字段
2. 执行以下步骤：
   - 创建 `V3_0_7__add_marital_status.sql`
   - 在 `EmployeeEnums.java` 中添加 `MaritalStatus` 枚举
   - 在 `Employee.java` 中添加 `maritalStatus` 字段
   - 在 `EmployeeVO.java` 中添加 `maritalStatus` 和 `maritalStatusName` 字段
   - 在 `EmployeeServiceImpl.java` 中注入 `maritalStatusName`
   - 在 `EmployeeSaveRequest.java` 中添加 `maritalStatus` 字段
   - 在 `EmployeeController.java` 中添加校验
   - 在 `employeeEnums.js` 中添加 `MARITAL_STATUS_OPTIONS`
   - 在 `index.vue` 中添加表格列和表单字段
3. 重启应用，测试新增/编辑员工

**验收标准**:
- ✅ Flyway 迁移成功执行
- ✅ 数据库字段类型为 TINYINT
- ✅ 接口返回 `maritalStatus` 和 `maritalStatusName`
- ✅ 前端列表显示中文
- ✅ 前端表单下拉正确选中
- ✅ 提交 payload 为 Number 类型

---

### 步骤 10: 验证构建和运行无新增依赖

**目标**: 确认枚举收敛方案未引入新依赖，不破坏其他模块

**操作**:

```bash
# 1. 检查后端依赖（pom.xml 应无变化）
cd backend
git diff pom.xml

# 预期：无输出（pom.xml 未修改）

# 2. 检查前端依赖（package.json 应无变化）
cd ../frontend
git diff package.json

# 预期：无输出（package.json 未修改）

# 3. 后端构建
cd ../backend
mvn clean package -DskipTests

# 预期：BUILD SUCCESS

# 4. 前端构建
cd ../frontend
npm run build

# 预期：Build completed successfully

# 5. 运行其他模块测试（如部门管理、权限管理）
# 确认枚举收敛未影响其他功能
```

**验收标准**:
- ✅ `pom.xml` 和 `package.json` 无变化
- ✅ 后端构建成功
- ✅ 前端构建成功
- ✅ 其他模块功能正常（部门、权限、登录等）

---

## 验收通过标准

所有 10 个步骤的验收标准全部通过（✅），即可认为枚举收敛工程规范落地成功。

---

## 验收失败处理

| 步骤 | 失败现象 | 排查方向 | 修复方案 |
|-----|---------|---------|---------|
| 步骤 1 | checksum mismatch | 迁移文件被修改 | 恢复原文件或执行 `flyway repair`（仅测试环境） |
| 步骤 2 | 非法值 > 0 | V3.0.6 未执行或数据被污染 | 手动执行 V3.0.6 清洗脚本 |
| 步骤 3 | *Name 字段缺失 | Service 未注入 label | 检查 `convertToVO` 方法 |
| 步骤 4 | 返回 500 而非 400 | Controller 抛异常 | 改为返回 `Result.error(400, msg)` |
| 步骤 5 | 显示数字或 undefined | 表格列未用 *Name | 改为 `prop="genderName"` |
| 步骤 6 | payload 为 String | 未使用 toNumberOrNull | 检查 `buildPayload` 方法 |
| 步骤 7 | 下拉框未选中 | 未转换为 Number | 检查 `fillForm` 方法 |
| 步骤 8 | payload 为 NaN | 空字符串未处理 | 使用 `toNumberOrNull` |
| 步骤 9 | 新字段无法落地 | 模板不完整 | 参考 `ENUM_DICT_TEMPLATE.md` |
| 步骤 10 | 构建失败 | 引入了新依赖或语法错误 | 回滚代码，检查 linter 错误 |

---

## 快速验收命令（一键执行）

```bash
#!/bin/bash
# 文件名：verify_enum_convergence.sh
# 用途：一键执行枚举收敛验收

echo "=========================================="
echo "HRMS 枚举收敛验收脚本 V3.0.6"
echo "=========================================="

# 步骤 1: 检查 Flyway 历史
echo "[步骤 1] 检查 Flyway 迁移历史..."
mysql -u root -p hrms_db -e "
SELECT version, description, success 
FROM flyway_schema_history 
WHERE version IN ('3.0.5', '3.0.6')
ORDER BY installed_rank;
"

# 步骤 2: 检查数据库字段类型
echo "[步骤 2] 检查数据库字段类型..."
mysql -u root -p hrms_db -e "
SHOW COLUMNS FROM sys_employee WHERE Field IN ('gender', 'employment_type', 'status');
"

# 步骤 2: 检查非法值
echo "[步骤 2] 检查非法值统计..."
mysql -u root -p hrms_db -e "
SELECT 'gender' AS field, COUNT(*) AS illegal_count FROM sys_employee WHERE gender NOT IN (0, 1, 2)
UNION ALL
SELECT 'employment_type', COUNT(*) FROM sys_employee WHERE employment_type NOT IN (1, 2, 3, 4, 5)
UNION ALL
SELECT 'status', COUNT(*) FROM sys_employee WHERE status NOT IN (1, 2, 3, 4);
"

# 步骤 3: 检查接口返回
echo "[步骤 3] 检查接口返回（需要 TOKEN）..."
echo "请手动执行：curl -X GET http://localhost:8080/api/employee/list -H 'Authorization: Bearer YOUR_TOKEN' | jq '.[0]'"

# 步骤 4: 检查枚举校验
echo "[步骤 4] 检查枚举校验（需要 TOKEN）..."
echo "请手动执行：curl -X POST http://localhost:8080/api/employee -H 'Content-Type: application/json' -d '{\"name\":\"test\",\"gender\":99}' | jq"

echo "=========================================="
echo "验收完成！请根据输出结果对照验收标准。"
echo "=========================================="
```

---

**验收负责人**: 后端架构师 + QA  
**最后更新**: 2026-01-23
