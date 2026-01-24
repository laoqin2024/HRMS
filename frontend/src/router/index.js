import { createRouter, createWebHistory } from 'vue-router'
import Layout from '@/layout/index.vue'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/auth/Login.vue')
  },
  {
    path: '/',
    component: Layout,
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/index.vue'),
        meta: { title: '首页' }
      },
      {
        path: 'user',
        name: 'User',
        component: () => import('@/views/user/index.vue'),
        meta: { title: '用户管理', roles: ['ADMIN'] }
      },
      {
        path: 'department',
        name: 'Department',
        component: () => import('@/views/department/index.vue'),
        meta: { title: '部门管理', roles: ['ADMIN'] }
      },
      {
        path: 'position',
        name: 'Position',
        component: () => import('@/views/position/index.vue'),
        meta: { title: '岗位管理', roles: ['ADMIN'] }
      },
      {
        path: 'employee',
        name: 'Employee',
        component: () => import('@/views/employee/index.vue'),
        meta: { title: '员工管理', roles: ['ADMIN', 'USER'] }
      },
      {
        path: '403',
        name: 'Forbidden',
        component: () => import('@/views/error/403.vue'),
        meta: { title: '无权限' }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 路由守卫
router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')
  
  // 放行登录页
  if (to.path === '/login') {
    next()
    return
  }
  
  // 无 token：跳转登录页
  if (!token) {
    next('/login')
    return
  }
  
  // 权限检查：若路由定义了 roles，检查当前用户角色
  if (to.meta && to.meta.roles && Array.isArray(to.meta.roles)) {
    const currentRole = localStorage.getItem('userRoleCode')
    if (!currentRole || !to.meta.roles.includes(currentRole)) {
      // 无权限：跳转到 403 页面
      next('/403')
      return
    }
  }
  
  // 有 token 且权限通过：允许访问
  next()
})

export default router
