import axios from 'axios'
import router from '@/router'

// Refresh Token 并发控制
let isRefreshing = false
let refreshSubscribers = []

// 独立的 axios 实例用于 refresh（避免循环依赖）
const refreshAxios = axios.create({
  baseURL: '/api',
  timeout: 10000
})

/**
 * 获取 Access Token
 */
export function getAccessToken() {
  return localStorage.getItem('token')
}

/**
 * 获取 Refresh Token
 */
export function getRefreshToken() {
  return localStorage.getItem('refreshToken')
}

/**
 * 设置 tokens
 * @param {string} accessToken - Access Token
 * @param {string} [refreshToken] - Refresh Token（可选）
 */
export function setTokens(accessToken, refreshToken) {
  if (accessToken) {
    localStorage.setItem('token', accessToken)
    localStorage.removeItem('HRMS_TOKEN') // 清理旧 token
  }
  if (refreshToken) {
    localStorage.setItem('refreshToken', refreshToken)
  }
}

/**
 * 订阅 token 刷新
 */
function subscribeTokenRefresh(cb) {
  refreshSubscribers.push(cb)
}

/**
 * token 刷新完成后，通知所有等待的请求
 */
function onRefreshed(newToken) {
  refreshSubscribers.forEach(cb => cb(newToken))
  refreshSubscribers = []
}

/**
 * 清理认证信息并跳转登录
 */
export function clearAuth() {
  localStorage.removeItem('token')
  localStorage.removeItem('refreshToken')
  localStorage.removeItem('menus')
  localStorage.removeItem('userRoleCode')
  localStorage.removeItem('HRMS_TOKEN') // 兼容清理旧 token
  router.push('/login')
}

/**
 * 判断是否为免认证 URL（login/refresh 接口）
 */
export function isAuthFreeUrl(url) {
  if (!url) return false
  return url.includes('/auth/login') || url.includes('/auth/refresh')
}

/**
 * 获取有效的 Access Token（必要时自动刷新）
 * @returns {Promise<string>} 返回可用的 accessToken
 */
export async function getValidAccessToken() {
  // 如果正在刷新，进入等待队列
  if (isRefreshing) {
    return new Promise((resolve, reject) => {
      subscribeTokenRefresh((newToken) => {
        if (newToken) {
          resolve(newToken)
        } else {
          reject(new Error('Token refresh failed'))
        }
      })
    })
  }
  
  // 需要刷新 token
  const refreshToken = getRefreshToken()
  if (!refreshToken) {
    clearAuth()
    return Promise.reject(new Error('No refresh token available'))
  }
  
  // 开始刷新
  isRefreshing = true
  
  return refreshAxios({
    url: '/auth/refresh',
    method: 'post',
    data: { refreshToken }
  }).then(res => {
    if (res.data && res.data.code === 200 && res.data.data) {
      // 更新本地存储
      const newAccessToken = res.data.data.accessToken || res.data.data.token
      const newRefreshToken = res.data.data.refreshToken
      
      if (newAccessToken) {
        localStorage.setItem('token', newAccessToken)
      }
      if (newRefreshToken) {
        localStorage.setItem('refreshToken', newRefreshToken)
      }
      
      // 通知所有等待的请求
      onRefreshed(newAccessToken)
      
      return newAccessToken
    } else {
      // refresh 失败，通知等待队列
      onRefreshed(null)
      clearAuth()
      return Promise.reject(new Error(res.data?.message || '刷新 token 失败'))
    }
  }).catch(error => {
    // refresh 请求失败，通知等待队列
    onRefreshed(null)
    clearAuth()
    return Promise.reject(error)
  }).finally(() => {
    isRefreshing = false
  })
}

/**
 * 从登录响应中设置认证信息
 * @param {object} data - 登录响应数据
 */
export function setAuthFromLoginResponse(data) {
  const accessToken = data.accessToken || data.token
  const refreshToken = data.refreshToken
  
  if (accessToken) {
    setTokens(accessToken, refreshToken)
  }
}
