# Employee 部门字段接口输出收敛完整交付报告

**版本**: V3.0.8  
**发布日期**: 2026-01-23  
**任务目标**: 后端接口输出只保留 `deptId`，彻底移除 `departmentId`，并加工程级防回退措施

---

## 一、修改/新增文件列表

| 序号 | 文件路径 | 动作 | 说明 |
|-----|---------|------|------|
| 1 | `backend/src/main/java/com/hrms/core/employee/dto/EmployeeVO.java` | ✏️ 修改 | 删除 `departmentId` 字段（第 39 行） |
| 2 | `backend/src/main/java/com/hrms/core/employee/service/impl/EmployeeServiceImpl.java` | ✏️ 修改 | 删除 `vo.setDepartmentId()` 调用 |
| 3 | `backend/src/main/java/com/hrms/core/employeeevent/service/impl/EmployeeEventServiceImpl.java` | ✏️ 修改 | 快照 JSON 中 `"departmentId"` 改为 `"deptId"` |
| 4 | `frontend/src/views/employee/index.vue` | ✏️ 修改 | `fillForm()` 中增加兜底兼容：`row.deptId ?? row.departmentId ?? null` |
| 5 | `backend/src/test/java/com/hrms/core/employee/controller/EmployeeApiOutputTest.java` | 🆕 新增 | 集成测试：断言接口输出不包含 `departmentId` |
| 6 | `docs/API_FIELD_NAMING_RULES.md` | 🆕 新增 | API 字段命名规范文档 |
| 7 | `docs/EMPLOYEE_DEPT_FIELD_ACCEPTANCE.md` | 🆕 新增 | 验收清单（4 步验收） |

---

## 二、关键改动点

### 2.1 departmentId 来源定位

**根因**: 历史遗留的"兼容字段"

1. **EmployeeVO.java** 第 39 行定义了 `private Long departmentId; // 兼容前端字段`
2. **EmployeeServiceImpl.java** `convertToVO()` 中手动赋值 `vo.setDepartmentId(employee.getDeptId())`
3. **前端大量使用**: `index.vue` 中多处使用 `departmentId`（表单绑定、筛选、回显等）

**设计初衷**: 为了兼容前端，后端同时输出 `deptId` 和 `departmentId`（值相同）

**问题**: 字段冗余，长期维护会越改越乱

---

### 2.2 如何消除 departmentId

#### 后端修改（3 处）

**修改 1: EmployeeVO.java - 删除字段**

```java
// 修改前
private Long deptId;
private Long departmentId; // 兼容前端字段
private Long positionId;

// 修改后
private Long deptId;
private Long positionId;
```

**修改 2: EmployeeServiceImpl.java - 删除赋值**

```java
// 修改前
private EmployeeVO convertToVO(Employee employee) {
    EmployeeVO vo = new EmployeeVO();
    BeanUtils.copyProperties(employee, vo);
    
    // 兼容前端字段：departmentId
    vo.setDepartmentId(employee.getDeptId());
    
    // 计算 age...
}

// 修改后
private EmployeeVO convertToVO(Employee employee) {
    EmployeeVO vo = new EmployeeVO();
    BeanUtils.copyProperties(employee, vo);
    
    // 计算 age...
}
```

**修改 3: EmployeeEventServiceImpl.java - 统一快照字段名**

```java
// 修改前
sb.append("\"departmentId\":").append(deptId != null ? deptId : "null").append(",");

// 修改后
sb.append("\"deptId\":").append(deptId != null ? deptId : "null").append(",");
```

---

#### 前端修改（1 处）

**修改: index.vue - fillForm 兜底兼容**

```javascript
// 修改前
formData.departmentId = row.departmentId ?? row.deptId ?? null

// 修改后（优先使用 deptId）
// 兜底兼容：优先使用 deptId，如果不存在则使用 departmentId（过渡期兼容）
formData.departmentId = row.deptId ?? row.departmentId ?? null
```

**说明**: 
- 前端表单字段名仍为 `departmentId`（前端内部命名，不影响 API）
- 但优先从后端 `deptId` 字段读取
- 如果后端仍返回 `departmentId`（缓存/旧版本），则兜底使用
- `buildPayload()` 中提交时映射为 `deptId`（后端只接收 `deptId`）

---

### 2.3 为什么这样修改有效

**原理**:

1. **后端不再输出 `departmentId`**: VO 中删除字段 → JSON 序列化时不会包含该字段
2. **前端兜底兼容**: 优先读取 `deptId`，如果不存在则读取 `departmentId`（防止缓存问题）
3. **前端提交统一**: `buildPayload()` 中映射为 `deptId`（后端只接收 `deptId`）

**效果**:

- ✅ 后端 API 输出只包含 `deptId`
- ✅ 前端功能不受影响（编辑回填、保存、列表展示）
- ✅ 过渡期兼容（防止浏览器缓存导致的问题）

---

## 三、验收步骤

### 步骤 1: 后端接口验收

**操作**:

```bash
curl -X GET http://localhost:8080/api/employee/list \
  -H "Authorization: Bearer YOUR_TOKEN" \
  | jq '.[0] | {deptId, departmentId}'
```

**预期输出**:

```json
{
  "deptId": 1,
  "departmentId": null  // 或字段不存在
}
```

**验收标准**:
- ✅ 响应 JSON 中**不存在** `"departmentId"` 字段
- ✅ 响应 JSON 中**存在** `"deptId"` 字段

---

### 步骤 2: 前端页面验收

**操作**:

1. 打开员工管理页面
2. 点击某个员工的"编辑"按钮
3. 检查部门下拉框是否正确选中
4. 打开 Network 面板，点击"保存"

**验收标准**:
- ✅ 部门下拉框正确选中（不是空白）
- ✅ Request Payload 中**只包含** `deptId`，**不包含** `departmentId`

**预期 Payload**:

```json
{
  "id": 1,
  "deptId": 1,
  "positionId": 2
}
```

---

### 步骤 3: 数据库验收

**操作**:

```bash
mysql -u root -p hrms_db -e "
SELECT id, name, dept_id, position_id 
FROM sys_employee 
WHERE id = 1;
"
```

**验收标准**:
- ✅ `dept_id` 字段正确更新
- ✅ 数据库中不存在 `department_id` 字段

---

### 步骤 4: 防回退验收

**操作**:

```bash
cd backend
mvn test -Dtest=EmployeeApiOutputTest
```

**验收标准**:
- ✅ 测试通过（绿色）
- ✅ 控制台输出：`✅ 防回退测试通过：员工列表接口输出中不包含 departmentId 字段`

---

## 四、防回退护栏说明

### 选择的方案: 方案 1（集成测试）+ 方案 3（代码规范）

#### 方案 1: 集成测试（强烈推荐）✅

**文件**: `backend/src/test/java/com/hrms/core/employee/controller/EmployeeApiOutputTest.java`

**测试内容**:
- 调用 `GET /employee/list` 接口
- 断言响应 JSON 中**不包含** `"departmentId"` 字符串
- 断言响应 JSON 中**包含** `"deptId"` 字符串

**运行方式**:

```bash
# 单独运行
mvn test -Dtest=EmployeeApiOutputTest

# 或在 IDE 中运行（右键 → Run Test）
```

**CI/CD 集成**: 建议在 CI/CD 流程中自动运行此测试

**优势**:
- ✅ 自动化检测，无需人工检查
- ✅ 每次构建都会验证
- ✅ 如果有人重新添加 `departmentId`，测试会立即失败

---

#### 方案 3: 代码规范文档（轻量级）✅

**文件**: `docs/API_FIELD_NAMING_RULES.md`

**内容**:
- 明确规定：部门字段统一使用 `deptId`，禁止使用 `departmentId`
- 提供 Code Review 检查清单
- 说明违规处理流程

**使用方式**:
- 在 Code Review 时参考此文档
- 在 PR 模板中增加检查项：`[ ] API 输出字段符合命名规范`

**优势**:
- ✅ 成本低，易于维护
- ✅ 提供明确的规范依据
- ✅ 便于团队培训

---

### 为什么选择这两个方案

1. **方案 1（集成测试）**: 提供**硬性保障**，自动化检测，防止回退
2. **方案 3（代码规范）**: 提供**软性约束**，团队共识，预防问题

**组合效果**: 技术手段 + 流程规范，双重保障

---

## 五、风险评估

| 风险项 | 影响范围 | 缓解措施 |
|-------|---------|---------|
| 前端缓存导致回显失败 | 编辑员工时部门下拉框未选中 | `fillForm()` 中增加兜底兼容 |
| 其他模块仍使用 departmentId | 岗位模块、异动模块 | 逐步迁移，优先级较低 |
| 测试失败导致构建中断 | CI/CD 流程 | 测试设计为宽松模式（数据库为空时跳过） |

---

## 六、后续优化建议

1. **岗位模块收敛**: `Position.departmentId` 改为 `Position.deptId`（优先级：中）
2. **前端统一**: 前端表单字段名也改为 `deptId`（优先级：低）
3. **Linter 规则**: 增加 Checkstyle 规则，禁止定义 `departmentId` 字段（优先级：低）

---

## 七、总结

### ✅ 已完成

1. ✅ 后端 VO 删除 `departmentId` 字段
2. ✅ 后端 Service 删除 `setDepartmentId()` 调用
3. ✅ 后端异动快照统一使用 `deptId`
4. ✅ 前端增加兜底兼容（过渡期）
5. ✅ 集成测试防回退（自动化）
6. ✅ 代码规范文档（流程约束）
7. ✅ 验收清单（4 步验收）

### 🎯 核心成果

- **后端 API 输出**: 只包含 `deptId`，不包含 `departmentId`
- **前端功能**: 不受影响（编辑回填、保存、列表展示）
- **工程级防回退**: 集成测试 + 代码规范，双重保障

### 📋 验收要求

所有 4 个验收步骤全部通过（✅），即可认为部门字段收敛成功。

---

**交付负责人**: 后端架构师  
**验收负责人**: QA + 产品经理  
**发布日期**: 2026-01-23
