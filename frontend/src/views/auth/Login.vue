<template>
  <div class="login-container">
    <el-card class="login-card">
      <template #header>
        <div class="card-header">
          <span>登录</span>
        </div>
      </template>
      <el-form :model="loginForm" label-width="80px">
        <el-form-item label="用户名">
          <el-input v-model="loginForm.username" placeholder="请输入用户名" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="loginForm.password" type="password" placeholder="请输入密码" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleLogin">登录</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { login, getMenu } from '@/api/auth'
import { ElMessage } from 'element-plus'
import { loadRole } from '@/utils/permission'
import { setAuthFromLoginResponse } from '@/utils/authClient'

const router = useRouter()
const loginForm = ref({
  username: '',
  password: ''
})

// 标准化菜单响应：兼容两种返回形态
const normalizeMenuResponse = (menuRes) => {
  if (!menuRes) return null
  
  // 如果 menuRes.data 是对象且含 code 字段，则 payload = menuRes.data
  // 否则 payload = menuRes
  let payload = menuRes
  if (menuRes.data && typeof menuRes.data === 'object' && 'code' in menuRes.data) {
    payload = menuRes.data
  }
  
  // 若 payload.code === 200 且 Array.isArray(payload.data) → 返回 payload.data
  if (payload.code === 200 && Array.isArray(payload.data)) {
    return payload.data
  }
  
  return null
}

const handleLogin = async () => {
  if (!loginForm.value.username || !loginForm.value.password) {
    ElMessage.warning('请输入用户名和密码')
    return
  }

  try {
    const res = await login(loginForm.value)
    if (res.code === 200 && res.data) {
      // 保存 token 和 refreshToken（使用 authClient）
      setAuthFromLoginResponse(res.data)
      
      // 保存用户角色（取第一个角色的 code）
      if (res.data.user && res.data.user.roles && res.data.user.roles.length > 0) {
        const roleCode = res.data.user.roles[0].code
        localStorage.setItem('userRoleCode', roleCode)
      } else {
        localStorage.removeItem('userRoleCode')
      }
      // 刷新权限工具中的角色（确保切换账号后立即生效）
      loadRole()
      
      // 登录成功后立即拉取菜单
      try {
        const menuRes = await getMenu()
        const menus = normalizeMenuResponse(menuRes)
        if (menus) {
          localStorage.setItem('menus', JSON.stringify(menus))
        } else {
          // 降级为默认菜单
          const defaultMenu = [{
            path: '/dashboard',
            name: 'Dashboard',
            title: '首页',
            icon: 'House',
            order: 1
          }]
          localStorage.setItem('menus', JSON.stringify(defaultMenu))
        }
      } catch (menuError) {
        ElMessage.warning('菜单加载失败')
        // 设置默认菜单（仅 Dashboard）
        const defaultMenu = [{
          path: '/dashboard',
          name: 'Dashboard',
          title: '首页',
          icon: 'House',
          order: 1
        }]
        localStorage.setItem('menus', JSON.stringify(defaultMenu))
      }
      
      ElMessage.success('登录成功')
      router.push('/dashboard')
    } else {
      ElMessage.error(res.message || '登录失败')
    }
  } catch (error) {
    ElMessage.error(error.message || '登录失败')
  }
}
</script>

<style scoped>
.login-container {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100vh;
  background-color: #f0f2f5;
}

.login-card {
  width: 400px;
}

.card-header {
  text-align: center;
  font-size: 18px;
  font-weight: bold;
}
</style>
