<template>
  <el-container class="layout-container">
    <el-aside width="200px" class="sidebar">
      <el-menu
        :default-active="activeMenu"
        router
        class="sidebar-menu"
      >
        <el-menu-item
          v-for="menu in menuList"
          :key="menu.path"
          :index="menu.path"
        >
          <template v-if="menu.icon && getIconComponent(menu.icon)">
            <el-icon>
              <component :is="getIconComponent(menu.icon)" />
            </el-icon>
          </template>
          <span>{{ menu.title }}</span>
        </el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="header">
        <div class="header-title">人力资源管理系统</div>
        <div class="header-right">
          <el-button type="link" @click="handleLogout">退出登录</el-button>
        </div>
      </el-header>
      <el-main class="main-content">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import { getMenu } from '@/api/auth'

const route = useRoute()
const router = useRouter()
const activeMenu = computed(() => route.path)
const menuList = ref([])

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

// 获取默认菜单
const getDefaultMenu = () => {
  return [{
    path: '/dashboard',
    name: 'Dashboard',
    title: '首页',
    icon: 'House',
    order: 1
  }]
}

// 获取图标组件（兜底处理，防止解析失败）
const getIconComponent = (iconName) => {
  if (!iconName) return null
  try {
    const iconComponent = ElementPlusIconsVue[iconName]
    return iconComponent || null
  } catch (error) {
    return null
  }
}

// 退出登录
const handleLogout = () => {
  // 清理 localStorage
  localStorage.removeItem('token')
  localStorage.removeItem('menus')
  localStorage.removeItem('userRoleCode')
  localStorage.removeItem('HRMS_TOKEN') // 兼容清理旧 token
  
  // 跳转到登录页
  router.push('/login')
}

// 从 localStorage 读取菜单
const loadMenus = () => {
  try {
    const menusStr = localStorage.getItem('menus')
    if (menusStr) {
      const menus = JSON.parse(menusStr)
      // 校验是否为数组
      if (Array.isArray(menus)) {
        // 按 order 排序
        menuList.value = menus.sort((a, b) => (a.order || 0) - (b.order || 0))
        return
      }
    }
    
    // 如果 menus 为空或非数组，且 token 存在，尝试拉取菜单
    const token = localStorage.getItem('token')
    if (token) {
      fetchMenus()
    } else {
      // 设置默认菜单（仅 Dashboard）
      menuList.value = getDefaultMenu()
    }
  } catch (error) {
    console.error('加载菜单失败:', error)
    // 设置默认菜单
    menuList.value = getDefaultMenu()
  }
}

// 从后端拉取菜单
const fetchMenus = async () => {
  try {
    const menuRes = await getMenu()
    const menus = normalizeMenuResponse(menuRes)
    if (menus) {
      localStorage.setItem('menus', JSON.stringify(menus))
      menuList.value = menus.sort((a, b) => (a.order || 0) - (b.order || 0))
    } else {
      // 降级为默认菜单
      menuList.value = getDefaultMenu()
    }
  } catch (error) {
    console.error('拉取菜单失败:', error)
    // 设置默认菜单
    menuList.value = getDefaultMenu()
  }
}

onMounted(() => {
  loadMenus()
})
</script>

<style scoped>
.layout-container {
  height: 100vh;
}

.sidebar {
  background-color: #304156;
}

.sidebar-menu {
  border-right: none;
  background-color: #304156;
}

.sidebar-menu .el-menu-item {
  color: #bfcbd9;
}

.sidebar-menu .el-menu-item:hover {
  background-color: #263445;
}

.sidebar-menu .el-menu-item.is-active {
  background-color: #409eff;
  color: #fff;
}

.header {
  background-color: #fff;
  border-bottom: 1px solid #e6e6e6;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.header-title {
  font-size: 20px;
  font-weight: bold;
  color: #333;
}

.header-right {
  display: flex;
  align-items: center;
}

.main-content {
  background-color: #f0f2f5;
  padding: 20px;
}
</style>
