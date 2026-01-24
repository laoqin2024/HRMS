import { ref, computed } from 'vue'

// 响应式角色代码
const roleCodeRef = ref('')

// 从 localStorage 读取角色
export const loadRole = () => {
  roleCodeRef.value = localStorage.getItem('userRoleCode') || ''
}

// 初始化
loadRole()

// 监听 storage 事件（同一浏览器多标签页同步）
const handleStorageChange = (e) => {
  if (e.key === 'userRoleCode') {
    roleCodeRef.value = e.newValue || ''
  }
}

// 全局注册 storage 事件监听（只注册一次）
if (typeof window !== 'undefined') {
  window.addEventListener('storage', handleStorageChange)
}

// 权限工具函数
export function usePermission() {
  // 刷新角色（用于切换账号后立刻生效）
  const refreshRole = () => {
    loadRole()
  }

  // 计算属性
  const roleCode = computed(() => roleCodeRef.value)
  const isAdmin = computed(() => roleCodeRef.value === 'ADMIN')
  const canWrite = computed(() => isAdmin.value)

  // 操作级权限判断
  const canOperate = (opKey) => {
    // opKey 格式校验
    if (!opKey || typeof opKey !== 'string') {
      if (import.meta.env.DEV) {
        console.warn('[perm] invalid opKey: opKey must be a non-empty string', opKey)
      }
      return false
    }
    
    // 检查格式：必须是 "module:action" 形式
    const parts = opKey.split(':')
    if (parts.length !== 2) {
      if (import.meta.env.DEV) {
        console.warn('[perm] invalid opKey: must be in format "module:action"', opKey)
      }
      return false
    }
    
    const [module, action] = parts
    if (!module || !action || module.trim() === '' || action.trim() === '') {
      if (import.meta.env.DEV) {
        console.warn('[perm] invalid opKey: module and action must be non-empty', opKey)
      }
      return false
    }
    
    // 检查 action 是否在允许的集合内
    const allowedActions = ['create', 'edit', 'delete', 'view', 'assignRole']
    if (!allowedActions.includes(action)) {
      if (import.meta.env.DEV) {
        console.warn('[perm] invalid opKey: action must be one of', allowedActions, 'got:', action, 'in', opKey)
      }
      return false
    }
    
    const currentRoleCode = roleCodeRef.value
    // ADMIN 允许所有操作
    if (currentRoleCode === 'ADMIN') {
      return true
    }
    // USER 仅允许 view 操作
    if (currentRoleCode === 'USER') {
      return action === 'view'
    }
    // 默认不允许
    return false
  }

  // 字段级权限判断（仅用于 Employee 页面）
  const canViewField = (fieldKey) => {
    const currentRoleCode = roleCodeRef.value
    // ADMIN 可查看所有字段
    if (currentRoleCode === 'ADMIN') {
      return true
    }
    // USER 可查看字段列表
    const userViewableFields = ['name', 'deptId', 'departmentId', 'positionId']
    return userViewableFields.includes(fieldKey)
  }

  return {
    roleCode,
    isAdmin,
    canWrite,
    refreshRole,
    canViewField,
    canOperate
  }
}
