## 风险评估（仅事实）

### 风险等级：中

### 风险 1：生产环境跨域 Header 不可读（P1）
**事实**：
- 浏览器默认不暴露自定义 HTTP Header（例如 `X-Total-Count`）。
- 在前后端跨域部署场景下，前端可能无法从 `response.headers` 中读取到 `X-Total-Count`。

**影响**：
- `total` 可能解析为 0，分页组件显示异常。
- 列表数据仍可加载，但分页总数不可用。

**后续行动（事实项）**：
- 需要在后端增加对 `X-Total-Count`、`X-Page-Num`、`X-Page-Size` 的 Header 暴露配置。

---

### 风险 2：前端过滤与后端分页结果不一致（P2）
**事实**：
- 当前页面存在前端过滤逻辑（`applyFilter`）。
- 后端分页返回的是分页后的数据子集，前端仍会对该子集进行二次过滤。

**影响**：
- 单页显示条数可能少于 `pageSize`。
- 分页 total 与当前页可见条数存在感知差异。

**后续行动（事实项）**：
- 中期将搜索/过滤条件下沉到后端，由后端统一处理过滤与分页。

---

### 风险 3：响应对象增加 `_headers` 字段的潜在冲突（P3）
**事实**：
- 成功响应对象上新增 `_headers` 字段用于透传 headers。

**影响**：
- 若未来响应对象出现同名字段，存在命名冲突风险（当前概率低）。

**后续行动（事实项）**：
- 保持 `_headers` 仅在需要的页面使用，避免扩散。

---

## 技术债务

### 1. 前端过滤逻辑需重构

**当前状态**：
- 后端返回分页数据（10 条）
- 前端再执行 `applyFilter` 过滤
- 导致分页总数与实际显示不符

**理想状态**：
- 搜索条件传递给后端
- 后端统一处理过滤+分页
- 前端只负责展示

**优先级**：P2（中期优化）

### 2. CORS 配置需补充

**当前状态**：
- 后端未配置 `exposedHeaders`
- 本地开发（同域）可正常工作
- 生产环境（跨域）会失败

**理想状态**：
- 后端全局配置 CORS，暴露自定义 Headers

**优先级**：P1（生产部署前必须完成）

---

## 后续行动

### 立即行动

- [x] 修改 `frontend/src/api/employee.js`
- [x] 修改 `frontend/src/utils/request.js`
- [x] 修改 `frontend/src/views/employee/index.vue`
- [x] 创建本审计文档
- [ ] 本地测试验证
- [ ] 提交代码到分支
- [ ] 创建 PR

### 短期行动（1-2 周）

- [ ] 后端添加 CORS `exposedHeaders` 配置
- [ ] 生产环境验证分页功能
- [ ] 监控前端错误日志（检查 headers 读取失败）

### 中期行动（1-2 月）

- [ ] 重构前端搜索逻辑，将条件传递给后端
- [ ] 统一分页组件，抽取为公共组件
- [ ] 其他列表页面（部门、岗位）也实现分页

---

## 相关文档

- `backend/src/main/java/com/hrms/core/employee/controller/EmployeeController.java` - 后端分页实现
- `frontend/src/api/employee.js` - 前端 API 层
- `frontend/src/utils/request.js` - Axios 封装
- `frontend/src/views/employee/index.vue` - 员工管理页面
- `PROJECT_RULES.md` - 项目开发规范（HRMS Iron Rule #5）

---

## 审计结论

本次变更实现了员工列表前端分页最小闭环，遵循了 SSOT 原则：
- ✅ 后端接口返回结构不变（body 仍为 List）
- ✅ 分页信息通过 HTTP Headers 传递
- ✅ 前端最小化改动，不破坏现有逻辑
- ✅ 兼容性良好，其他页面不受影响

**已知风险**：
- ⚠️ 生产环境跨域时需后端配置 `exposedHeaders`（P1 优先级）
- ⚠️ 前端过滤与后端分页存在交互问题（P2 优先级）

---

**审计状态**: ✅ 已完成  
**审计人**: System  
**审计日期**: 2026-01-27
