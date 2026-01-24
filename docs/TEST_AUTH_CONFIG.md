# 测试环境鉴权配置说明

## 📋 问题背景

在运行集成测试（如 `EmployeeApiContractTest`）时，所有接口请求返回 401（未授权，请先登录），导致契约测试无法执行。

**原因**：
- 项目存在 `AuthInterceptor` 拦截器，对所有接口进行 JWT 鉴权
- 测试环境无法提供有效的 JWT token
- 导致所有 MockMvc 请求被拦截器拒绝

---

## ✅ 解决方案

采用"最稳方案"：**在测试环境通过配置开关关闭鉴权，不影响 dev/prod 环境**。

### 核心设计

1. **鉴权开关**：`auth.enabled`（默认 `true`）
2. **测试环境配置**：`application-test.yml` 中设置 `auth.enabled: false`
3. **生产环境保护**：`application.yml` 中强制 `auth.enabled: true`

---

## 🔧 实施细节

### 1. 增加鉴权开关

#### `application.yml`（生产配置）

```yaml
# 鉴权开关（生产环境必须为 true）
auth:
  enabled: true
```

**说明**：
- 默认开启鉴权，确保生产环境安全
- 所有开发者、所有环境默认都启用鉴权

---

#### `AuthInterceptor.java`（拦截器）

```java
@Component
public class AuthInterceptor implements HandlerInterceptor {
    
    /**
     * 鉴权开关（默认 true，仅测试环境可设为 false）
     * 生产环境必须为 true，否则存在安全风险
     */
    @Value("${auth.enabled:true}")
    private boolean authEnabled;
    
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 【鉴权开关】如果 auth.enabled=false（仅测试环境），直接放行
        if (!authEnabled) {
            return true;
        }
        
        // 原有鉴权逻辑...
    }
}
```

**说明**：
- 在 `preHandle` 方法最开始检查 `authEnabled`
- 如果为 `false`，直接返回 `true`（放行）
- 如果为 `true`，执行原有的 JWT 鉴权逻辑

---

#### `WebMvcConfig.java`（拦截器注册）

```java
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {
    
    @Autowired
    private AuthInterceptor authInterceptor;
    
    /**
     * 鉴权开关（默认 true，仅测试环境可设为 false）
     */
    @Value("${auth.enabled:true}")
    private boolean authEnabled;
    
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 【鉴权开关】仅在 auth.enabled=true 时注册拦截器
        if (authEnabled) {
            registry.addInterceptor(authInterceptor)
                    .addPathPatterns("/**")
                    .excludePathPatterns("/auth/login", "/auth/refresh", "/actuator/**", "/error");
        }
    }
}
```

**说明**：
- 双重保护：如果 `authEnabled=false`，连拦截器都不注册
- 进一步降低测试环境的性能开销

---

### 2. 创建测试环境配置

#### `src/test/resources/application-test.yml`（新增）

```yaml
# 测试环境配置
# 仅用于单元测试和集成测试，不影响 dev/prod 环境

# 【关闭鉴权】测试环境绕过 JWT 认证，避免 401 错误
auth:
  enabled: false

# 数据库配置（与主配置保持一致）
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/hrms_db?useUnicode=true&characterEncoding=utf8&allowPublicKeyRetrieval=true&useSSL=false&serverTimezone=Asia/Shanghai
    username: root
    password: Apollo@487511
    driver-class-name: com.mysql.cj.jdbc.Driver
  
  # Flyway 在测试环境也启用（确保数据库结构一致）
  flyway:
    enabled: true
    locations: classpath:db/migration
    baseline-on-migrate: true
    baseline-version: 1
    validate-on-migrate: true
    out-of-order: false
    clean-disabled: true

# MyBatis Plus 配置
mybatis-plus:
  configuration:
    map-underscore-to-camel-case: true
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl
  mapper-locations: classpath:mapper/*.xml
  type-aliases-package: com.hrms.core.auth.entity,com.hrms.core.department.entity,com.hrms.core.position.entity,com.hrms.core.employee.entity
  global-config:
    db-config:
      id-type: auto
      table-underline: true

# JWT 配置（测试环境也需要，虽然不会真正验证）
jwt:
  secret: "test-secret-for-unit-tests-only"
  expireSeconds: 2000

refresh:
  expireSeconds: 604800
```

**说明**：
- **核心配置**：`auth.enabled: false`（关闭鉴权）
- **数据库配置**：与主配置保持一致，测试使用真实数据库
- **Flyway 配置**：保持启用，确保测试环境数据库结构与生产一致
- **JWT 配置**：保留配置项，避免启动报错（虽然不会真正使用）

---

### 3. 测试类使用 test profile

#### `EmployeeApiContractTest.java`

```java
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")  // 使用 test profile，加载 application-test.yml（关闭鉴权）
public class EmployeeApiContractTest {
    // 测试代码...
}
```

**说明**：
- 添加 `@ActiveProfiles("test")` 注解
- Spring Boot 会自动加载 `application-test.yml`
- 测试运行时 `auth.enabled=false`，绕过鉴权

---

## 🛡️ 安全保障

### 为什么只能在 test profile 下关闭鉴权？

#### 1. 配置隔离

- **生产配置**：`application.yml` 中 `auth.enabled: true`（强制开启）
- **测试配置**：`application-test.yml` 中 `auth.enabled: false`（仅测试关闭）
- **配置优先级**：`application-test.yml` 仅在 `@ActiveProfiles("test")` 时生效

#### 2. 默认安全

- `@Value("${auth.enabled:true}")`：默认值为 `true`
- 即使配置文件缺失，也会启用鉴权
- 确保"安全优先"原则

#### 3. 环境隔离

| 环境 | Profile | auth.enabled | 鉴权状态 |
|------|---------|--------------|---------|
| **生产环境** | `prod` | `true` | ✅ 启用 |
| **开发环境** | `dev` | `true` | ✅ 启用 |
| **测试环境** | `test` | `false` | ❌ 关闭 |
| **本地运行** | 无 | `true`（默认） | ✅ 启用 |

#### 4. 代码审查

- 任何修改 `application.yml` 中 `auth.enabled` 的 PR 都会被拒绝
- 只允许在 `application-test.yml` 中设置为 `false`
- 确保生产环境永远不会误关闭鉴权

---

## 📊 验收测试

### 执行测试

```bash
cd backend

# 运行 Employee API 契约测试
mvn test -Dtest=EmployeeApiContractTest
```

### 预期结果

#### ✅ 成功输出

```
[INFO] Running com.hrms.core.employee.EmployeeApiContractTest
✅ 数据库中已有 8 条员工记录
✅ 字段白名单验证通过：/employee/list 返回 47 个字段，全部符合白名单
✅ 测试 1 通过：/api/employee/list 返回的字段符合白名单
✅ 字段白名单验证通过：/employee/3 返回 47 个字段，全部符合白名单
✅ 测试 2 通过：/api/employee/{id} 返回的字段符合白名单
✅ 测试 3 通过：禁止字段（departmentId、idCardNo）不存在
✅ 测试 4 通过：枚举字段（gender、employmentType、status 等）为数字类型
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

#### ❌ 失败输出（修复前）

```
[ERROR] testEmployeeListShouldMatchWhitelist
Expected: 200
Actual: 401
Response: {"code":401,"message":"未授权，请先登录"}
```

---

## 🔍 验证鉴权开关

### 测试 1：验证生产环境鉴权启用

```bash
# 启动应用（不指定 profile，默认使用 application.yml）
mvn spring-boot:run

# 访问接口（不带 token）
curl http://localhost:8080/api/employee/list

# 预期输出：401 未授权
{"code":401,"message":"未授权，请先登录"}
```

### 测试 2：验证测试环境鉴权关闭

```bash
# 运行测试（使用 test profile）
mvn test -Dtest=EmployeeApiContractTest

# 预期输出：200 成功
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0
```

---

## 📚 相关文档

- [构建指南](./BUILD.md)
- [Employee API 契约测试](./EMPLOYEE_API_CONTRACT_TEST.md)
- [API 字段白名单规则](./API_FIELD_WHITELIST_RULES.md)

---

## ⚠️ 注意事项

### 1. 不要在生产环境关闭鉴权

```yaml
# ❌ 错误：在 application.yml 中关闭鉴权
auth:
  enabled: false  # 危险！生产环境会失去鉴权保护
```

```yaml
# ✅ 正确：在 application-test.yml 中关闭鉴权
auth:
  enabled: false  # 安全：仅测试环境生效
```

### 2. 不要删除鉴权逻辑

- 鉴权逻辑保持完整，只是通过开关控制是否执行
- 确保生产环境的安全性不受影响

### 3. 不要在测试中硬编码 token

```java
// ❌ 错误：硬编码 token
mockMvc.perform(get("/employee/list")
    .header("Authorization", "Bearer fake-token"))

// ✅ 正确：使用 test profile 关闭鉴权
@ActiveProfiles("test")
public class EmployeeApiContractTest {
    // 无需 token，直接测试
}
```

---

## 🎯 总结

### 核心原则

1. **安全优先**：生产环境默认启用鉴权，不可关闭
2. **环境隔离**：测试环境通过 profile 独立配置
3. **最小改动**：只增加配置开关，不修改业务逻辑
4. **长期规则**：形成标准化的测试环境配置模式

### 适用场景

- ✅ 单元测试（需要绕过鉴权）
- ✅ 集成测试（需要测试完整业务流程）
- ✅ 契约测试（需要验证接口字段）
- ❌ 生产环境（必须启用鉴权）
- ❌ 开发环境（建议启用鉴权，模拟真实场景）

---

**最后更新**：2026-01-23  
**维护团队**：HRMS 开发组
