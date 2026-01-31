import axios from 'axios'
import { ElMessage } from 'element-plus'
import { getAccessToken, getValidAccessToken, clearAuth, isAuthFreeUrl } from '@/utils/authClient'
import { readPageHeaders } from '@/utils/pageHeaders'

const request = axios.create({
  baseURL: '/api',
  timeout: 10000
})

// 请求拦截器
request.interceptors.request.use(
  config => {
    // 开发环境：登录请求诊断日志
    if (import.meta.env.DEV && config.url && config.url.includes('/auth/login')) {
      console.info('[auth] login request sent')
    }

    // 添加 token
    const token = getAccessToken()
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  error => {
    return Promise.reject(error)
  }
)

// 响应拦截器
request.interceptors.response.use(
  response => {
    // 开发环境：登录响应诊断日志
    if (import.meta.env.DEV && response.config?.url && response.config.url.includes('/auth/login') && response.status === 200) {
      console.info('[auth] login response 200')
    }

    const res = response.data
    if (res.code === 200) {
      // 保留 headers 以便分页等场景使用（挂载到 _headers 字段，避免破坏现有调用方）
      return { ...res, _headers: response.headers }
    } else {
      ElMessage.error(res.message || '请求失败')
      return Promise.reject(new Error(res.message || '请求失败'))
    }
  },
  error => {
    const originalRequest = error.config
    
    // 处理 401 未授权
    if (error.response && error.response.status === 401) {
      const url = originalRequest?.url || ''
      
      // 如果是登录接口或刷新接口本身返回 401，直接登出
      if (isAuthFreeUrl(url)) {
        ElMessage.error('登录过期，请重新登录')
        clearAuth()
        return Promise.reject(error)
      }
      
      // 如果已经重试过，直接登出（防死循环）
      if (originalRequest._retry) {
        ElMessage.error('登录过期，请重新登录')
        clearAuth()
        return Promise.reject(error)
      }
      
      // 尝试获取有效的 token（会自动刷新）
      return getValidAccessToken()
        .then(newToken => {
          // 刷新成功，重放原请求
          originalRequest._retry = true
          originalRequest.headers.Authorization = `Bearer ${newToken}`
          return request(originalRequest)
        })
        .catch(refreshError => {
          // refresh 失败，已由 authClient 清理并跳转，这里只显示错误
          ElMessage.error('登录过期，请重新登录')
          return Promise.reject(refreshError)
        })
    }
    
    // 处理 403 无权限
    if (error.response && error.response.status === 403) {
      // 开发环境诊断日志
      if (import.meta.env.DEV) {
        const method = error.config?.method?.toUpperCase() || 'UNKNOWN'
        const url = error.config?.url || error.config?.baseURL || 'UNKNOWN'
        console.warn('[http 403]', method, url)
      }
      ElMessage.error('无权限操作')
      return Promise.reject(error)
    }
    
    // 处理其他错误
    const message = error.response?.data?.message || error.message || '网络错误'
    ElMessage.error(message)
    return Promise.reject(error)
  }
)

export default request
export { readPageHeaders }