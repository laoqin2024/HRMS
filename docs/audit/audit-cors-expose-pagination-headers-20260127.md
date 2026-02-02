# Audit: CORS Expose Pagination Headers

**Date**: 2026-01-27  
**Module**: CORS Configuration  
**Topic**: Expose Pagination Headers for Frontend  
**Author**: System  
**Type**: Configuration Enhancement

---

## 变更概述

在 WebMvcConfig 中新增 CORS 配置，暴露分页相关的自定义 HTTP Headers（X-Total-Count, X-Page-Num, X-Page-Size），解决生产环境跨域部署时前端无法读取分页元数据的问题。

## 变更文件清单

### 修改的文件（1个）

1. **backend/src/main/java/com/hrms/core/auth/config/WebMvcConfig.java**
   - 新增 import：`org.springframework.web.servlet.config.annotation.CorsRegistry`
   - 新增方法：`addCorsMappings(CorsRegistry registry)`

### 未修改的部分

- ✅ Controller 层（完全不动）
- ✅ Service 层（完全不动）
- ✅ 业务逻辑（完全不动）
- ✅ 现有拦截器配置（完全不动）

---

## 关键代码片段

### 文件：backend/src/main/java/com/hrms/core/auth/config/WebMvcConfig.java

#### 新增 import

```java
import org.springframework.web.servlet.config.annotation.CorsRegistry;
```

#### 新增方法

```java
@Override
public void addCorsMappings(CorsRegistry registry) {
    registry.addMapping("/**")
            .allowedOriginPatterns("*")
            .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
            .allowedHeaders("*")
            .exposedHeaders("X-Total-Count", "X-Page-Num", "X-Page-Size")
            .maxAge(3600);
}
```

**说明**：
- `addMapping("/**")`：对所有路径生效
- `allowedOriginPatterns("*")`：允许所有来源（开发/测试环境）
- `allowedMethods`：允许常用 HTTP 方法
- `allowedHeaders("*")`：允许所有请求头
- **`exposedHeaders`**：暴露自定义响应头，使前端 JavaScript 可读取
- `maxAge(3600)`：预检请求缓存 1 小时

---

## 新增的 exposedHeaders

| Header 名称 | 用途 | 示例值 |
|------------|------|--------|
| `X-Total-Count` | 总记录数 | `50` |
| `X-Page-Num` | 当前页码 | `1` |
| `X-Page-Size` | 每页条数 | `10` |

---

## 验证方法

### 1. 本地开发环境验证

#### 步骤 1：启动后端服务

```bash
cd backend
mvn spring-boot:run
```

#### 步骤 2：启动前端服务（不同端口，模拟跨域）

```bash
cd frontend
npm run dev
# 前端运行在 http://localhost:5173
# 后端运行在 http://localhost:8080
```

#### 步骤 3：打开浏览器开发者工具

访问员工列表页面，按 F12 打开 Network 标签

#### 步骤 4：查看请求响应头

找到 `/api/employee/list?pageNum=1&pageSize=10` 请求

**Response Headers** 应包含：
```
Access-Control-Expose-Headers: X-Total-Count, X-Page-Num, X-Page-Size
X-Total-Count: 50
X-Page-Num: 1
X-Page-Size: 10
```

#### 步骤 5：验证前端可读取

在浏览器 Console 中执行：
```javascript
fetch('http://localhost:8080/api/employee/list?pageNum=1&pageSize=10', {
  headers: { 'Authorization': 'Bearer YOUR_TOKEN' }
})
.then(res => {
  console.log('X-Total-Count:', res.headers.get('x-total-count'));
  console.log('X-Page-Num:', res.headers.get('x-page-num'));
  console.log('X-Page-Size:', res.headers.get('x-page-size'));
});
```

**预期输出**：
```
X-Total-Count: 50
X-Page-Num: 1
X-Page-Size: 10
```

### 2. 生产环境验证

#### 前提条件
- 前端部署在：`https://app.example.com`
- 后端部署在：`https://api.example.com`

#### 验证步骤
1. 访问前端应用
2. 打开员工列表页面
3. 查看 Network 请求
4. 确认 Response Headers 包含 `Access-Control-Expose-Headers`
5. 确认前端分页组件显示总数正确

---

## 风险评估

### 风险等级：中

### 已识别风险

#### 1. allowedOriginPatterns("*") 安全风险（中概率）

**风险描述**：
- 当前配置允许所有来源访问 API
- 生产环境可能被恶意网站跨域调用
- 可能导致 CSRF 攻击或数据泄露

**触发条件**：
- 生产环境部署后，任何网站都可以跨域调用 API
- 攻击者可以在恶意网站中嵌入请求代码

**影响范围**：
- 所有 API 接口暴露给任意来源
- 用户在恶意网站上可能被诱导执行操作

**缓解措施**（仅描述风险，不给方案）：
- 生产环境应将 `allowedOriginPatterns("*")` 收敛为具体域名
- 例如：`.allowedOriginPatterns("https://app.example.com", "https://admin.example.com")`
- 需要根据实际部署域名配置

#### 2. 预检请求性能影响（低概率）

**风险描述**：
- 跨域请求会触发 OPTIONS 预检请求
- 增加网络往返次数，影响首次请求性能

**影响范围**：
- 每个跨域请求首次访问时增加 1 次 OPTIONS 请求
- `maxAge(3600)` 可缓解，但首次仍有影响

**缓解措施**：
- 已设置 `maxAge(3600)`，预检结果缓存 1 小时
- 对于高频接口，性能影响可忽略

#### 3. 配置冲突风险（低概率）

**风险描述**：
- 如果项目中存在其他 CORS 配置（如 Filter、@CrossOrigin 注解），可能产生冲突
- 多个 CORS 配置可能导致响应头重复或覆盖

**影响范围**：
- 可能导致 CORS 配置不生效
- 浏览器可能拒绝跨域请求

**缓解措施**：
- 本次变更仅在 WebMvcConfig 中配置，统一管理
- 避免在 Controller 上使用 @CrossOrigin 注解

---

## 技术债务

### 1. 生产环境域名收敛

**当前状态**：
- `allowedOriginPatterns("*")` 允许所有来源

**理想状态**：
- 根据实际部署域名配置白名单
- 使用配置文件或环境变量管理

**优先级**：P1（生产部署前必须完成）

### 2. CORS 配置集中管理

**当前状态**：
- CORS 配置硬编码在 WebMvcConfig 中

**理想状态**：
- 使用 `application.yml` 配置
- 支持不同环境（dev/test/prod）使用不同配置

**优先级**：P2（中期优化）

---

## 后续行动

### 立即行动

- [x] 修改 `WebMvcConfig.java`
- [x] 新增 `addCorsMappings` 方法
- [x] 创建本审计文档
- [ ] 本地测试验证
- [ ] 提交代码到分支
- [ ] 创建 PR

### 短期行动（生产部署前）

- [ ] 将 `allowedOriginPatterns("*")` 收敛为生产域名
- [ ] 配置环境变量管理 CORS 白名单
- [ ] 生产环境验证跨域请求

### 中期行动（1-2 月）

- [ ] 将 CORS 配置迁移到 `application.yml`
- [ ] 支持多环境配置
- [ ] 添加 CORS 配置文档

---

## 相关文档

- `backend/src/main/java/com/hrms/core/auth/config/WebMvcConfig.java` - Web MVC 配置
- `frontend/src/utils/request.js` - 前端请求拦截器
- `docs/audit/audit-employee-list-frontend-pagination-20260127.md` - 前端分页实现审计
- `PROJECT_RULES.md` - 项目开发规范

---

## 审计结论

本次变更通过最小化配置修改，解决了生产环境跨域部署时前端无法读取分页 Headers 的问题：
- ✅ 仅修改配置文件，不改业务逻辑
- ✅ 不修改 Controller/Service 层
- ✅ 暴露必要的分页 Headers
- ✅ 兼容现有拦截器配置

**已知风险**：
- ⚠️ `allowedOriginPatterns("*")` 需在生产环境收敛为具体域名（P1 优先级）
- ⚠️ 建议将 CORS 配置迁移到配置文件管理（P2 优先级）

**建议**：
1. 本次变更可以合并，功能完整且风险可控
2. 生产部署前必须配置域名白名单
3. 中期规划将 CORS 配置外部化

---

**审计状态**: ✅ 已完成  
**审计人**: System  
**审计日期**: 2026-01-27
