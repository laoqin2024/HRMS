# 员工列表排序契约（前后端一致）

**文档目的**：约束并解释员工列表 `/employee/list` 的排序行为，避免 `sortField` 乱传导致后端白名单警告。

**最后更新**：2026-01-29  
**适用版本**：HRMS v3.0.8+

---

## 1. 接口与参数

### 接口地址
```
GET /employee/list
```

### 排序参数
| 参数名 | 类型 | 必填 | 说明 | 示例 |
|--------|------|------|------|------|
| `sortField` | String | 否 | 排序字段名（必须在白名单内） | `employeeNo`, `name`, `createTime` |
| `sortOrder` | String | 否 | 排序方向（大小写不敏感） | `asc` / `desc` |

### 参数组合规则
- **有效排序**：`sortField` 和 `sortOrder` 同时传递，且 `sortField` 在白名单内
- **取消排序**：`sortField` 为空或不传，后端回退到默认排序 `id asc`
- **非法字段**：`sortField` 不在白名单内，后端记录警告日志并回退到默认排序

---

## 2. 排序白名单（后端为准）

### 白名单字段列表
后端代码位置：`EmployeeServiceImpl.java` → `applySort()` 方法

| sortField | 数据库列 | 说明 |
|-----------|---------|------|
| `id` | `id` | 主键（默认排序） |
| `employeeNo` | `employee_no` | 员工编号 |
| `name` | `name` | 姓名 |
| `hireDate` | `hire_date` | 入职日期 |
| `createTime` | `create_time` | 创建时间 |
| `deptId` | `dept_id` | 部门ID |
| `positionId` | `position_id` | 岗位ID |
| `age` | `birth_date` | **特殊处理**：年龄排序映射到 `birth_date` 反向排序<br>- `age asc`（年轻在前）→ `birth_date desc`<br>- `age desc`（年长在前）→ `birth_date asc` |

### 非白名单字段行为
如果前端传入不在白名单的字段（如 `status`, `phone`, `email` 等），后端会：
1. 记录警告日志：`[排序白名单] 非法排序字段: {field}，使用默认排序 id asc`
2. 自动回退到默认排序：`ORDER BY id ASC`
3. **不会抛出异常**，保证接口正常返回

---

## 3. 前端列 prop ↔ sortField 映射表

### 当前可排序列（frontend/src/views/employee/index.vue）

| 前端 el-table-column prop | 传递给后端的 sortField | 白名单状态 | 备注 |
|--------------------------|----------------------|-----------|------|
| `employeeNo` | `employeeNo` | ✅ 合法 | 员工编号 |
| `name` | `name` | ✅ 合法 | 姓名 |
| `age` | `age` | ✅ 合法 | 年龄（映射到 birthDate 反向排序） |
| `deptId` | `deptId` | ✅ 合法 | 部门ID |
| `positionId` | `positionId` | ✅ 合法 | 岗位ID |
| `createTime` | `createTime` | ✅ 合法 | 创建时间 |

### 后端支持但前端未启用的字段
| sortField | 说明 | 如何启用 |
|-----------|------|---------|
| `hireDate` | 入职日期 | 在前端表格中添加 `<el-table-column prop="hireDate" sortable="custom">` |

### 映射规则
- **直接映射**：前端 `prop` 值直接作为 `sortField` 传递给后端（无需转换）
- **命名一致性**：前端 prop 必须与后端白名单字段名完全一致（驼峰命名）

---

## 4. 三态排序规则（Element Plus）

### Element Plus 三态排序机制
用户点击表头时，Element Plus 会循环切换 3 种状态：

| 点击次数 | Element Plus `order` 值 | 前端 `handleSortChange` 接收 | 前端传递给后端 | 后端 SQL |
|---------|------------------------|----------------------------|--------------|---------|
| **第1次** | `ascending` | `{ prop: 'name', order: 'ascending' }` | `sortField=name&sortOrder=asc` | `ORDER BY name ASC` |
| **第2次** | `descending` | `{ prop: 'name', order: 'descending' }` | `sortField=name&sortOrder=desc` | `ORDER BY name DESC` |
| **第3次** | `null` | `{ prop: 'name', order: null }` | `sortField=` (不传) | `ORDER BY id ASC` (默认) |

### 前端实现代码（employee/index.vue）
```javascript
const handleSortChange = ({ prop, order }) => {
  if (order === 'ascending') {
    sortField.value = prop
    sortOrder.value = 'asc'
  } else if (order === 'descending') {
    sortField.value = prop
    sortOrder.value = 'desc'
  } else {
    // 第3次点击：取消排序
    sortField.value = null
    sortOrder.value = null
  }
  pageNum.value = 1
  loadData()
}
```

### 关键点
- **第3次点击不是 bug**：这是 Element Plus 设计的"取消排序"功能
- **取消排序 = 回退默认**：后端收到空 `sortField` 时，自动使用 `id asc` 排序
- **用户提示**：前端已在表格上方显示红色加粗提示："排序说明：点击表头可切换 升序 → 降序 → 取消"

---

## 5. 常见问题与排查

### Q1: 为什么点击第三次排序消失了？
**A**: 这是 Element Plus 三态排序的正常行为，第三次点击 = 取消排序，回退到默认排序（`id asc`）。

**验证方法**：
1. 打开浏览器 DevTools → Network 标签
2. 点击表头 3 次，观察请求参数：
   - 第1次：`sortField=name&sortOrder=asc`
   - 第2次：`sortField=name&sortOrder=desc`
   - 第3次：`sortField` 和 `sortOrder` 参数消失

---

### Q2: 为什么后端日志出现 `[排序白名单] 非法排序字段` 警告？
**A**: 前端传递的 `sortField` 不在后端白名单内。

**排查步骤**：
1. 检查后端日志，确认被拒绝的字段名（如 `status`, `phone` 等）
2. 对照本文档 **第2节** 白名单列表，确认该字段是否支持
3. 如果需要支持该字段：
   - 前端：在 `el-table-column` 添加 `sortable="custom"` 和 `prop="字段名"`
   - 后端：在 `EmployeeServiceImpl.applySort()` 方法的 `switch` 中添加 `case` 分支

**示例**：如果要支持 `status` 排序
```java
// 后端 EmployeeServiceImpl.java
case "status":
    wrapper.orderBy(true, isAsc, Employee::getStatus);
    return;
```

---

### Q3: 为什么 `age` 排序结果和预期相反？
**A**: `age` 是派生字段（前端计算），后端通过 `birth_date` 反向排序实现。

**映射逻辑**：
- 用户点击 `age` 升序（年轻在前）→ 后端执行 `ORDER BY birth_date DESC`
- 用户点击 `age` 降序（年长在前）→ 后端执行 `ORDER BY birth_date ASC`

**验证方法**：
```bash
# 查看实际 SQL（开启 MyBatis-Plus SQL 日志）
# application.yml 添加：
mybatis-plus:
  configuration:
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl
```

---

### Q4: 如何验证排序是否生效？
**验证步骤**：
1. **前端验证**：
   - 打开浏览器 DevTools → Network
   - 点击表头，检查请求参数是否包含 `sortField` 和 `sortOrder`
   - 检查响应数据顺序是否符合预期

2. **后端验证**：
   - 查看后端日志，确认是否有 `[排序白名单]` 警告
   - 开启 SQL 日志，检查 `ORDER BY` 子句是否正确

3. **curl 验证**：
```bash
# 测试升序
curl "http://localhost:8080/employee/list?pageNum=1&pageSize=10&sortField=name&sortOrder=asc"

# 测试降序
curl "http://localhost:8080/employee/list?pageNum=1&pageSize=10&sortField=createTime&sortOrder=desc"

# 测试非法字段（应触发警告并回退默认排序）
curl "http://localhost:8080/employee/list?pageNum=1&pageSize=10&sortField=invalidField&sortOrder=asc"
```

---

## 6. 如何新增一个可排序字段（Checklist）

### 前置条件
- [ ] 确认该字段在数据库表 `employee` 中存在
- [ ] 确认该字段在 `Employee` 实体类中有对应的 getter 方法

### 实施步骤

#### Step 1: 前端添加排序列
**文件**：`frontend/src/views/employee/index.vue`

```vue
<!-- 示例：为 hireDate（入职日期）添加排序 -->
<el-table-column 
  prop="hireDate" 
  label="入职日期" 
  sortable="custom"
  width="120"
>
  <template #default="scope">
    {{ scope.row.hireDate || '-' }}
  </template>
</el-table-column>
```

**关键点**：
- `prop` 值必须与后端白名单字段名一致（驼峰命名）
- 必须添加 `sortable="custom"`（自定义排序，触发 `@sort-change` 事件）

---

#### Step 2: 后端添加白名单
**文件**：`backend/src/main/java/com/hrms/core/employee/service/impl/EmployeeServiceImpl.java`

**位置**：`applySort()` 方法的 `switch` 语句中

```java
case "hireDate":
    wrapper.orderBy(true, isAsc, Employee::getHireDate);
    return;
```

**注意事项**：
- 使用 Lambda 方法引用（`Employee::getHireDate`），防止 SQL 注入
- 如果字段名与数据库列名不一致，需要在 `Employee` 实体类中使用 `@TableField` 注解映射

---

#### Step 3: 联调验证
1. **重启后端服务**（确保代码生效）
2. **前端测试**：
   - 点击新增的排序列表头 3 次
   - 检查 Network 请求参数是否正确
   - 检查表格数据顺序是否符合预期
3. **后端日志检查**：
   - 确认没有 `[排序白名单] 非法排序字段` 警告
4. **curl 验证**：
```bash
curl "http://localhost:8080/employee/list?pageNum=1&pageSize=10&sortField=hireDate&sortOrder=asc"
```
5. **SQL 日志验证**（可选）：
   - 开启 MyBatis-Plus SQL 日志
   - 确认生成的 SQL 包含正确的 `ORDER BY hire_date ASC`

---

#### Step 4: 更新本文档
- [ ] 在 **第2节** 白名单列表中添加新字段
- [ ] 在 **第3节** 映射表中添加前端 prop 映射
- [ ] 提交代码时在 commit message 中注明：`feat(employee): add sortable column for {字段名}`

---

## 附录：排序参数传递流程图

```
用户点击表头
    ↓
Element Plus 触发 @sort-change 事件
    ↓
handleSortChange({ prop, order })
    ↓
根据 order 值设置 sortField 和 sortOrder
    ↓
调用 loadData() → getEmployeeList(params)
    ↓
axios 发送 GET 请求：/employee/list?sortField=xxx&sortOrder=xxx
    ↓
后端 EmployeeServiceImpl.listVOPage()
    ↓
applySort() 白名单校验
    ↓
合法字段 → wrapper.orderBy(...)
非法字段 → log.warn + 回退默认排序
    ↓
MyBatis-Plus 生成 SQL：SELECT ... ORDER BY xxx
    ↓
返回排序后的数据 + 分页信息（X-Total-Count 响应头）
    ↓
前端更新表格显示
```

---

## 维护记录

| 日期 | 版本 | 修改内容 | 修改人 |
|------|------|---------|--------|
| 2026-01-29 | v1.0 | 初始版本，基于 HRMS v3.0.8 代码生成 | AI Assistant |

---

**文档状态**：✅ 已验证（基于实际代码生成）  
**代码依据**：
- 后端：`EmployeeServiceImpl.java` Line 336-373 (applySort 方法)
- 前端：`employee/index.vue` Line 71-143 (sortable 列定义)
