# HRMS 项目构建指南

## 📋 构建要求

### 必需环境

| 工具 | 版本要求 | 说明 |
|------|---------|------|
| **JDK** | **Java 17** | ⚠️ 必须是 17，不能是 18/21/25 |
| **Maven** | 3.6+ | 推荐 3.9.x |
| **MySQL** | 8.0+ | 数据库服务 |

---

## 🚀 快速开始

### 1. 验证 Java 版本

```bash
# 检查 Maven 使用的 Java 版本
mvn -v

# 预期输出（必须是 Java 17）：
# Apache Maven 3.9.x
# Maven home: /opt/homebrew/Cellar/maven/3.9.x/libexec
# Java version: 17.0.x, vendor: Eclipse Adoptium
# Java home: /Library/Java/JavaVirtualMachines/temurin-17.jdk/Contents/Home
```

**⚠️ 如果不是 Java 17，构建会直接失败！**

---

### 2. 安装 Java 17（如果需要）

#### macOS

```bash
# 方法 1：使用 Homebrew 安装 OpenJDK 17
brew install openjdk@17

# 设置 JAVA_HOME（临时）
export JAVA_HOME=$(/usr/libexec/java_home -v 17)

# 设置 JAVA_HOME（永久，添加到 ~/.zshrc 或 ~/.bash_profile）
echo 'export JAVA_HOME=$(/usr/libexec/java_home -v 17)' >> ~/.zshrc
source ~/.zshrc

# 验证
java -version
mvn -v
```

#### 或下载 Eclipse Temurin 17

```bash
# 访问：https://adoptium.net/temurin/releases/?version=17
# 下载 macOS 安装包并安装

# 设置 JAVA_HOME
export JAVA_HOME=/Library/Java/JavaVirtualMachines/temurin-17.jdk/Contents/Home
```

---

### 3. 构建项目

```bash
# 进入后端目录
cd backend

# 清理并编译
mvn clean compile

# 运行测试
mvn test

# 运行特定测试
mvn test -Dtest=EmployeeApiContractTest

# 打包（跳过测试）
mvn clean package -DskipTests
```

---

## ❌ 常见错误与解决方案

### 错误 1：TypeTag UNKNOWN

**症状**：

```
[ERROR] Fatal error compiling: java.lang.ExceptionInInitializerError: 
com.sun.tools.javac.code.TypeTag :: UNKNOWN
```

**原因**：
- Maven 使用的 JDK 不是 Java 17
- Lombok 版本与 JDK 不兼容
- javac 内部 API 变化导致崩溃

**解决方案**：

```bash
# 1. 检查当前 Java 版本
mvn -v

# 2. 如果不是 Java 17，切换到 Java 17
export JAVA_HOME=$(/usr/libexec/java_home -v 17)

# 3. 验证
mvn -v

# 4. 清理并重新编译
mvn clean compile
```

---

### 错误 2：Lombok 警告

**症状**：

```
WARNING: sun.misc.Unsafe::objectFieldOffset has been called by lombok.permit.Permit
WARNING: sun.misc.Unsafe::objectFieldOffset will be removed in a future release
```

**原因**：
- 使用了 Java 18+ 的 JDK
- Lombok 访问了即将废弃的内部 API

**解决方案**：
- **必须使用 Java 17**（项目已配置 maven-enforcer-plugin 强制检查）
- 如果已经是 Java 17 但仍有警告，可以忽略（不影响构建）

---

### 错误 3：Maven Enforcer 失败

**症状**：

```
[ERROR] Rule 0: org.apache.maven.enforcer.rules.version.RequireJavaVersion failed with message:
❌ 构建失败：Java 版本不匹配！
当前 JDK 版本不是 Java 17。
```

**原因**：
- 项目配置了 `maven-enforcer-plugin`，强制要求 Java 17
- 当前环境使用的不是 Java 17

**解决方案**：

```bash
# 1. 列出所有已安装的 Java 版本
/usr/libexec/java_home -V

# 2. 切换到 Java 17
export JAVA_HOME=$(/usr/libexec/java_home -v 17)

# 3. 验证
mvn -v

# 4. 重新构建
mvn clean compile
```

---

### 错误 4：找不到 getter/setter 方法

**症状**：

```
[ERROR] cannot find symbol
  symbol:   method getId()
  location: variable user of type com.hrms.core.auth.entity.User
```

**原因**：
- Lombok 注解处理器未正确工作
- IDE 未启用 Lombok 插件

**解决方案**：

```bash
# 1. 确保 Maven 编译成功
mvn clean compile

# 2. 如果 Maven 编译成功但 IDE 报错：
#    - IntelliJ IDEA: 安装 Lombok 插件并启用注解处理
#      Settings → Plugins → 搜索 "Lombok" → 安装
#      Settings → Build, Execution, Deployment → Compiler → Annotation Processors
#      勾选 "Enable annotation processing"
#
#    - VS Code: 安装 Java Extension Pack
```

---

## 🔧 项目构建配置说明

### Maven Enforcer Plugin

项目配置了 `maven-enforcer-plugin`，强制要求：

- **Java 版本**：必须是 `[17, 18)`（即 17.x.x）
- **构建失败**：如果不是 Java 17，构建会立即失败并输出清晰错误信息

**配置位置**：`backend/pom.xml`

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-enforcer-plugin</artifactId>
    <version>3.4.1</version>
    <executions>
        <execution>
            <id>enforce-java-version</id>
            <goals>
                <goal>enforce</goal>
            </goals>
            <configuration>
                <rules>
                    <requireJavaVersion>
                        <version>[17,18)</version>
                    </requireJavaVersion>
                </rules>
            </configuration>
        </execution>
    </executions>
</plugin>
```

---

### Lombok 配置

项目使用 **Lombok 1.18.34**，兼容 Java 17-21+。

**版本管理**：

```xml
<properties>
    <lombok.version>1.18.34</lombok.version>
</properties>

<dependencies>
    <dependency>
        <groupId>org.projectlombok</groupId>
        <artifactId>lombok</artifactId>
        <version>${lombok.version}</version>
        <optional>true</optional>
    </dependency>
</dependencies>
```

**注解处理器配置**：

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-compiler-plugin</artifactId>
    <version>3.11.0</version>
    <configuration>
        <source>17</source>
        <target>17</target>
        <release>17</release>
        <annotationProcessorPaths>
            <path>
                <groupId>org.projectlombok</groupId>
                <artifactId>lombok</artifactId>
                <version>${lombok.version}</version>
            </path>
        </annotationProcessorPaths>
    </configuration>
</plugin>
```

**说明**：
- `annotationProcessorPaths` 确保 Lombok 在编译时（包括 testCompile）正确处理注解
- 版本统一使用 `${lombok.version}` 变量，避免版本不一致

---

## 📊 验证构建环境

### 完整验证脚本

```bash
#!/bin/bash

echo "🔍 验证 HRMS 构建环境..."
echo ""

# 1. 检查 Java 版本
echo "1️⃣ 检查 Java 版本："
java -version
echo ""

# 2. 检查 Maven 版本
echo "2️⃣ 检查 Maven 版本："
mvn -v
echo ""

# 3. 检查 JAVA_HOME
echo "3️⃣ 检查 JAVA_HOME："
echo "JAVA_HOME = $JAVA_HOME"
echo ""

# 4. 验证 Java 17
JAVA_VERSION=$(java -version 2>&1 | head -1 | cut -d'"' -f2 | cut -d'.' -f1)
if [ "$JAVA_VERSION" = "17" ]; then
    echo "✅ Java 版本正确：Java 17"
else
    echo "❌ Java 版本错误：Java $JAVA_VERSION（要求 Java 17）"
    echo ""
    echo "解决方案："
    echo "  export JAVA_HOME=\$(/usr/libexec/java_home -v 17)"
    exit 1
fi

echo ""
echo "5️⃣ 测试编译："
cd backend
mvn clean compile

if [ $? -eq 0 ]; then
    echo ""
    echo "✅ 构建环境验证通过！"
else
    echo ""
    echo "❌ 编译失败，请检查上方错误信息"
    exit 1
fi
```

**使用方法**：

```bash
# 保存为 verify-build.sh
chmod +x verify-build.sh
./verify-build.sh
```

---

## 🎯 测试运行指南

### 运行所有测试

```bash
cd backend
mvn test
```

### 运行特定测试类

```bash
# Employee API 契约测试
mvn test -Dtest=EmployeeApiContractTest

# JWT 工具测试
mvn test -Dtest=JwtUtilTest
```

### 运行特定测试方法

```bash
mvn test -Dtest=EmployeeApiContractTest#testEmployeeListShouldMatchWhitelist
```

### 跳过测试

```bash
# 编译时跳过测试
mvn clean package -DskipTests

# 或使用 maven.test.skip（不编译测试代码）
mvn clean package -Dmaven.test.skip=true
```

---

## 📚 相关文档

- [Employee API 契约测试](./EMPLOYEE_API_CONTRACT_TEST.md)
- [API 字段白名单规则](./API_FIELD_WHITELIST_RULES.md)
- [开发人工卡点 Checklist](./DEV_CHECKLIST.md)

---

## 🆘 获取帮助

如果遇到构建问题：

1. **检查 Java 版本**：`mvn -v`（必须是 Java 17）
2. **清理构建缓存**：`mvn clean`
3. **查看详细日志**：`mvn clean compile -X`
4. **检查依赖**：`mvn dependency:tree`

---

**最后更新**：2026-01-23  
**维护团队**：HRMS 开发组
