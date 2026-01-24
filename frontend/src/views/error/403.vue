<template>
  <div class="error-container">
    <el-card class="error-card">
      <div class="error-content">
        <div class="error-code">403</div>
        <div class="error-message">无权限访问</div>
        <div class="error-description">您没有权限访问该页面</div>
        <el-button type="primary" @click="goHome">返回首页</el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'

const router = useRouter()

const goHome = () => {
  router.push('/dashboard')
}
</script>

<style scoped>
.error-container {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100vh;
  background-color: #f0f2f5;
}

.error-card {
  width: 500px;
}

.error-content {
  text-align: center;
  padding: 40px 20px;
}

.error-code {
  font-size: 120px;
  font-weight: bold;
  color: #409eff;
  line-height: 1;
  margin-bottom: 20px;
}

.error-message {
  font-size: 24px;
  font-weight: bold;
  color: #333;
  margin-bottom: 10px;
}

.error-description {
  font-size: 14px;
  color: #666;
  margin-bottom: 30px;
}
</style>
