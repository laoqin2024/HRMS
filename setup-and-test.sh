#!/bin/bash

echo "🚀 HRMS Employee API 契约测试 - 一键安装和运行"
echo "================================================"
echo ""

# 检查是否在正确的目录
if [ ! -d "backend" ]; then
    echo "❌ 错误：请在 HRMS 项目根目录运行此脚本"
    exit 1
fi

# 步骤 1: 检查 Maven 是否安装
echo "📦 步骤 1/4: 检查 Maven 安装状态..."
if ! command -v mvn &> /dev/null; then
    echo "⚠️  Maven 未安装，正在使用 Homebrew 安装..."
    
    # 检查 Homebrew 是否安装
    if ! command -v brew &> /dev/null; then
        echo "❌ 错误：Homebrew 未安装，请先安装 Homebrew："
        echo "   /bin/bash -c \"\$(curl -fsSL https://raw.githubusercontent.com/Homebrew/install/HEAD/install.sh)\""
        exit 1
    fi
    
    # 安装 Maven
    brew install maven
    
    if [ $? -ne 0 ]; then
        echo "❌ Maven 安装失败"
        exit 1
    fi
    
    echo "✅ Maven 安装成功"
else
    echo "✅ Maven 已安装: $(mvn -version | head -1)"
fi
echo ""

# 步骤 2: 检查数据库连接
echo "📊 步骤 2/4: 检查数据库连接..."
mysql -u root -p"Apollo@487511" -e "USE hrms_db; SELECT 1;" &> /dev/null
if [ $? -ne 0 ]; then
    echo "⚠️  警告：无法连接到数据库"
    echo "   请确保 MySQL 服务已启动，并且数据库 hrms_db 存在"
    echo "   测试可能会失败，但会继续执行..."
else
    echo "✅ 数据库连接正常"
fi
echo ""

# 步骤 3: 下载 Maven 依赖
echo "📥 步骤 3/4: 下载 Maven 依赖..."
cd backend
mvn dependency:resolve &> /dev/null
if [ $? -eq 0 ]; then
    echo "✅ Maven 依赖已就绪"
else
    echo "⚠️  依赖下载可能有问题，但会继续执行测试..."
fi
echo ""

# 步骤 4: 运行契约测试
echo "🧪 步骤 4/4: 运行 Employee API 契约测试..."
echo "================================================"
echo ""

mvn test -Dtest=EmployeeApiContractTest

# 检查测试结果
TEST_RESULT=$?
echo ""
echo "================================================"

if [ $TEST_RESULT -eq 0 ]; then
    echo "✅ 测试全部通过！"
    echo ""
    echo "📋 测试覆盖："
    echo "   ✓ /api/employee/list 字段白名单验证"
    echo "   ✓ /api/employee/{id} 字段白名单验证"
    echo "   ✓ 禁止字段（departmentId、idCardNo）检测"
    echo "   ✓ 枚举字段类型验证（数字 vs 字符串）"
    echo ""
    echo "🎉 Employee API 契约符合规范！"
else
    echo "❌ 测试失败！"
    echo ""
    echo "🔍 可能的原因："
    echo "   1. 接口返回包含禁止字段（departmentId、idCardNo）"
    echo "   2. 接口返回字段不符合 47 字段白名单"
    echo "   3. 枚举字段返回了字符串而非数字"
    echo "   4. 数据库连接失败或数据不存在"
    echo ""
    echo "📚 请查看上方日志，或参考文档："
    echo "   - docs/EMPLOYEE_API_CONTRACT_TEST.md"
    echo "   - docs/API_FIELD_WHITELIST_RULES.md"
    echo ""
    echo "💡 如果接口返回了 departmentId，请重启后端服务："
    echo "   cd backend"
    echo "   mvn clean package -DskipTests"
    echo "   java -jar target/hrms-core-*.jar"
fi

exit $TEST_RESULT
