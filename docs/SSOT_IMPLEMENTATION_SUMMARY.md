# Employee 接口字段规则 SSOT 架构实施总结

## 一、实施概述

**目标**：将 Employee 接口字段规则升级为"单一事实源（SSOT）"架构，以 `EmployeeFieldContract` 为唯一来源，彻底收敛 `deptId/departmentId`，避免字段漂移。

**实施日期**：2026-01-24

**状态**：✅ 代码实施完成，等待 Java 17 环境验证

---

## 二、已完成的工作

### 2.1 创建 SSOT 核心文件

**文件**：`backend/src/main/java/com/hrms/core/employee/contract/EmployeeFieldContract.java`

**功能**：
- 定义 3 种字段作用域：`WRITE`（41个）、`READ_ONLY`（8个）、`FORBIDDEN`（32个）
- 提供静态方法：
  - `writableKeys()` - 获取可写入字段
  - `readOnlyKeys()` - 获取只读字段
  - `forbiddenKeys()` - 获取禁止字段
  - `readableResponseKeys()` - 获取可读字段（WRITE + READ_ONLY）
  - `validateWrite(Set<String>)` - 验证写入字段
  - `validateResponse(Set<String>)` - 验证输出字段
- 核心规则：
  - ✅ `deptId` 是唯一允许的部门字段
  - ❌ `departmentId` 永久禁止
  - ✅ `idCard` 是唯一允许的身份证字段
  - ❌ `idCardNo` 永久禁止

---

### 2.2 改造 EmployeeFieldRules（薄壳转发）

**文件**：`backend/src/main/java/com/hrms/core/employee/guard/EmployeeFieldRules.java`

**变更**：
- 删除硬编码的 `ALLOWLIST` 和 `DENYLIST` 常量
- 改为从 `EmployeeFieldContract` 读取规则
- `validateRequestJson()` 和 `validateRequestFields()` 转发到 SSOT
- 标记为 `@Deprecated`，建议直接使用 `EmployeeFieldContract`

---

### 2.3 Controller 收敛到 SSOT

**文件**：`backend/src/main/java/com/hrms/core/employee/controller/EmployeeController.java`

**变更**：
- `save()` 和 `update()` 方法：
  - 读取原始 JSON，解析字段集合
  - 调用 `EmployeeFieldContract.validateWrite()` 验证
  - 失败返回 `code=400` 且 `message` 包含非法字段名
- `list()` 和 `getById()` 方法：
  - 调用 `EmployeeFieldContract.forbiddenKeys()` 获取禁止字段
  - 通过 `ApiFieldWhitelistGuard` 检测响应是否包含禁止字段
  - 开发环境检测到禁止字段返回 500 错误

---

### 2.4 契约测试绑定 SSOT

**文件**：`backend/src/test/java/com/hrms/core/employee/EmployeeApiContractTest.java`

**变更**：
- 删除硬编码的字段集合
- 所有测试从 `EmployeeFieldContract` 读取规则：
  - `testListShouldReturnWhitelistFieldsOnly()` - 验证输出字段白名单
  - `testForbiddenFieldsShouldNotExist()` - 验证禁止字段不存在（重点：departmentId、idCardNo）
  - `testSaveShouldRejectForbiddenFields()` - 验证保存接口拒绝禁止字段
  - `testSaveShouldRejectReadOnlyFields()` - 验证保存接口拒绝只读字段
  - `testSaveShouldAllowWhitelistFields()` - 验证保存接口允许白名单字段

**测试覆盖**：
- ✅ 输出字段白名单验证
- ✅ 禁止字段检测（departmentId、idCardNo）
- ✅ 枚举字段类型验证
- ✅ 入参字段白名单验证
- ✅ 禁止字段拒绝验证
- ✅ 只读字段拒绝验证

---

### 2.5 规则固化到项目文档

**文件 1**：`.cursorrules`

**新增规则**：
```
【Employee 接口字段规则（SSOT 实施，强制）】

1. 唯一事实源：EmployeeFieldContract.java
2. 核心规则（永久禁止违反）：
   - deptId：WRITE（唯一允许的部门字段）
   - departmentId：FORBIDDEN（永久禁止）
   - idCard：WRITE（唯一允许的身份证字段）
   - idCardNo：FORBIDDEN（永久禁止）
3. 禁止事项：禁止在 EmployeeVO 中添加 departmentId 字段
4. 变更流程：Contract → DTO/VO → Service → Test → Doc
5. 验收标准：mvn test -Dtest=EmployeeApiContractTest 全部通过
```

**文件 2**：`PROJECT_RULES.md`

**新增章节**：`8.5 Employee 接口字段规则（SSOT 实施，强制）`

包含：
- 唯一事实源定义
- 字段作用域定义
- 核心规则（永久禁止违反）
- 变更流程（必须按顺序执行）
- 验收标准
- 禁止事项（严格）
- Cursor AI 执行规则

---

### 2.6 生成用户文档

**文件**：`docs/EMPLOYEE_FIELD_CONTRACT.md`

**内容**：
- 字段作用域分类（WRITE / READ_ONLY / FORBIDDEN）
- 完整字段清单（41 + 8 + 32 = 81 个字段）
- 核心规则说明
- 接口行为规范
- 变更流程（新增/删除/收敛）
- 契约测试说明
- 常见问题解答

---

## 三、架构优势

### 3.1 单一事实源（SSOT）

**问题**：字段规则散落在多个地方
- Controller 硬编码字段名
- Test 硬编码白名单/黑名单
- 文档与代码不同步
- 规则变化需要改多处

**解决**：所有规则只在 `EmployeeFieldContract` 定义一次
- Controller 从 Contract 读取
- Test 从 Contract 读取
- 文档从 Contract 生成
- 规则变化只改一处

---

### 3.2 字段收敛

**问题**：历史上存在重复字段
- `deptId` 和 `departmentId` 同时存在
- `idCard` 和 `idCardNo` 同时存在
- 前端不知道用哪个
- 后端输出混乱

**解决**：通过 FORBIDDEN 作用域永久禁止
- `departmentId` → FORBIDDEN
- `idCardNo` → FORBIDDEN
- 接口输出只包含 `deptId` 和 `idCard`
- 提交禁止字段返回 400 错误

---

### 3.3 测试驱动

**问题**：规则被绕过无法发现
- 有人在 VO 中添加 `departmentId`
- 有人在 Controller 中硬编码字段
- 测试不会失败

**解决**：契约测试从 SSOT 读取规则
- 测试自动验证所有字段
- 规则被绕过测试失败
- CI/CD 阻止合并

---

### 3.4 防止字段漂移

**问题**：字段越改越乱
- 前端用 `deptId`，后端返回 `departmentId`
- 新增字段没有文档
- 历史字段无法删除

**解决**：强制变更流程
1. 修改 Contract
2. 修改 DTO/VO
3. 修改 Service
4. 运行测试
5. 更新文档

---

## 四、验收标准

### 4.1 编译验证

```bash
cd backend
mvn clean compile -DskipTests
```

**预期**：编译成功，无错误

---

### 4.2 测试验证

```bash
cd backend
mvn test -Dtest=EmployeeApiContractTest
```

**预期**：所有测试通过

**测试清单**：
- ✅ `testListShouldReturnWhitelistFieldsOnly` - 输出字段白名单
- ✅ `testGetByIdShouldReturnWhitelistFieldsOnly` - 详情字段白名单
- ✅ `testForbiddenFieldsShouldNotExist` - 禁止字段不存在
- ✅ `testEnumFieldsShouldBeNumeric` - 枚举字段类型
- ✅ `testSaveShouldRejectForbiddenFields` - 拒绝禁止字段
- ✅ `testSaveShouldRejectReadOnlyFields` - 拒绝只读字段
- ✅ `testSaveShouldAllowWhitelistFields` - 允许白名单字段

---

### 4.3 接口验证

#### 4.3.1 查询接口（GET /employee/list）

**验证点**：响应不包含 `departmentId`，只包含 `deptId`

```bash
curl http://localhost:8080/employee/list
```

**预期响应**：
```json
{
  "code": 200,
  "data": [
    {
      "id": 1,
      "name": "张三",
      "deptId": 1,          // ✅ 只有 deptId
      "idCard": "110101...", // ✅ 只有 idCard
      "age": 30,
      "genderName": "男",
      "createTime": "2024-01-01T00:00:00"
      // ❌ 不包含 departmentId
      // ❌ 不包含 idCardNo
    }
  ]
}
```

---

#### 4.3.2 保存接口（POST /employee）

**验证点 1**：提交 `departmentId` 返回 400

```bash
curl -X POST http://localhost:8080/employee \
  -H "Content-Type: application/json" \
  -d '{
    "name": "测试",
    "deptId": 1,
    "departmentId": 1
  }'
```

**预期响应**：
```json
{
  "code": 400,
  "message": "请求包含禁止字段: departmentId。这些字段不允许使用，请检查请求参数。详见文档：docs/EMPLOYEE_FIELD_CONTRACT.md"
}
```

---

**验证点 2**：提交 `idCardNo` 返回 400

```bash
curl -X POST http://localhost:8080/employee \
  -H "Content-Type: application/json" \
  -d '{
    "name": "测试",
    "deptId": 1,
    "idCardNo": "110101199001011234"
  }'
```

**预期响应**：
```json
{
  "code": 400,
  "message": "请求包含禁止字段: idCardNo。这些字段不允许使用，请检查请求参数。详见文档：docs/EMPLOYEE_FIELD_CONTRACT.md"
}
```

---

**验证点 3**：提交只读字段（createTime、genderName）返回 400

```bash
curl -X POST http://localhost:8080/employee \
  -H "Content-Type: application/json" \
  -d '{
    "name": "测试",
    "deptId": 1,
    "createTime": "2024-01-01T00:00:00"
  }'
```

**预期响应**：
```json
{
  "code": 400,
  "message": "请求包含只读字段: createTime。这些字段由后端自动计算，不允许写入。详见文档：docs/EMPLOYEE_FIELD_CONTRACT.md"
}
```

---

**验证点 4**：只提交白名单字段成功

```bash
curl -X POST http://localhost:8080/employee \
  -H "Content-Type: application/json" \
  -d '{
    "name": "测试",
    "deptId": 1,
    "gender": 1,
    "phone": "13800138000"
  }'
```

**预期响应**：
```json
{
  "code": 200,
  "message": "保存成功"
}
```

---

## 五、当前状态与后续步骤

### 5.1 当前状态

✅ **已完成**：
- EmployeeFieldContract.java（SSOT 核心）
- EmployeeFieldRules.java（薄壳转发）
- EmployeeController.java（收敛到 SSOT）
- EmployeeApiContractTest.java（测试绑定 SSOT）
- .cursorrules（规则固化）
- PROJECT_RULES.md（规则文档）
- EMPLOYEE_FIELD_CONTRACT.md（用户文档）

⚠️ **待验证**：
- 编译验证（需要 Java 17 环境）
- 测试验证（需要 Java 17 环境）
- 接口验证（需要启动应用）

---

### 5.2 环境要求

**Java 版本**：Java 17（必须）

**当前环境**：Java 25（不兼容）

**问题**：
- Lombok 1.18.34 与 Java 25 不兼容
- 编译报错：`java.lang.ExceptionInInitializerError: com.sun.tools.javac.code.TypeTag :: UNKNOWN`

**解决方案**：
```bash
# 1. 安装 Java 17
brew install openjdk@17

# 2. 设置 JAVA_HOME
export JAVA_HOME=$(/usr/libexec/java_home -v 17)

# 3. 验证版本
mvn -v
# 输出必须显示 Java version: 17.x.x

# 4. 编译验证
cd backend
mvn clean compile -DskipTests

# 5. 测试验证
mvn test -Dtest=EmployeeApiContractTest
```

---

### 5.3 后续步骤

1. **切换到 Java 17 环境**
   ```bash
   export JAVA_HOME=$(/usr/libexec/java_home -v 17)
   ```

2. **编译验证**
   ```bash
   cd backend
   mvn clean compile -DskipTests
   ```

3. **运行契约测试**
   ```bash
   mvn test -Dtest=EmployeeApiContractTest
   ```

4. **启动应用**
   ```bash
   mvn spring-boot:run
   ```

5. **接口验证**
   - 调用 `/employee/list`，确认响应不包含 `departmentId`
   - 提交 `departmentId`，确认返回 400
   - 提交 `idCardNo`，确认返回 400
   - 提交只读字段，确认返回 400

6. **删除废弃文件（可选）**
   ```bash
   # EmployeeFieldRules 已改为薄壳，可以考虑删除
   # 但建议保留一段时间，确保没有其他地方引用
   ```

---

## 六、文件清单

### 6.1 新增文件

| 文件路径 | 说明 |
|---------|------|
| `backend/src/main/java/com/hrms/core/employee/contract/EmployeeFieldContract.java` | SSOT 核心文件 |
| `docs/EMPLOYEE_FIELD_CONTRACT.md` | 用户文档 |
| `docs/SSOT_IMPLEMENTATION_SUMMARY.md` | 本文件（实施总结） |

---

### 6.2 修改文件

| 文件路径 | 变更说明 |
|---------|---------|
| `backend/src/main/java/com/hrms/core/employee/guard/EmployeeFieldRules.java` | 改为薄壳，转发到 SSOT |
| `backend/src/main/java/com/hrms/core/employee/controller/EmployeeController.java` | 收敛到 SSOT，修正方法名 |
| `backend/src/test/java/com/hrms/core/employee/EmployeeApiContractTest.java` | 测试绑定 SSOT，修正方法名 |
| `.cursorrules` | 新增 Employee 字段规则 |
| `PROJECT_RULES.md` | 新增 8.5 章节 |

---

### 6.3 删除文件

| 文件路径 | 说明 |
|---------|------|
| `backend/src/main/java/com/hrms/core/employee/contract/EmployeeField.java` | 已重命名为 EmployeeFieldContract.java |

---

## 七、总结

### 7.1 实施成果

✅ **完成 SSOT 架构升级**
- 所有字段规则集中在 `EmployeeFieldContract`
- Controller / Guard / Test / Doc 全部从 SSOT 读取
- 彻底收敛 `deptId/departmentId`、`idCard/idCardNo`

✅ **防止字段漂移**
- 契约测试自动验证字段规则
- 规则被绕过测试失败
- CI/CD 阻止不合规代码合并

✅ **规则固化**
- `.cursorrules` 和 `PROJECT_RULES.md` 固化规则
- Cursor AI 必须遵守 SSOT 原则
- 新增字段必须走 Contract → DTO/VO → Service → Test → Doc 流程

---

### 7.2 架构价值

1. **单一事实源**：字段规则只定义一次，避免散落多处
2. **字段收敛**：永久禁止 `departmentId`、`idCardNo`，统一使用 `deptId`、`idCard`
3. **测试驱动**：契约测试从 SSOT 读取规则，自动验证
4. **防止漂移**：强制变更流程，规则被绕过测试失败
5. **文档同步**：文档从 SSOT 生成，与代码保持一致

---

### 7.3 注意事项

⚠️ **Java 版本要求**：必须使用 Java 17，Java 25 不兼容

⚠️ **验收必须**：切换到 Java 17 后运行 `mvn test -Dtest=EmployeeApiContractTest`

⚠️ **禁止事项**：
- 禁止在 EmployeeVO 中添加 `departmentId` 字段
- 禁止在 Controller/Test 中硬编码字段名集合
- 禁止绕过 EmployeeFieldContract 修改字段规则
- 禁止为了"兼容旧前端"而继续输出 `departmentId`

---

**实施完成日期**：2026-01-24  
**实施者**：HRMS Team  
**文档版本**：V1.0
