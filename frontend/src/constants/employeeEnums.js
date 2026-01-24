/**
 * 员工相关枚举常量
 * 统一管理性别、用工类型、员工状态的选项和映射
 * 
 * @author HRMS Team
 * @since V3.0.5
 * @updated V3.0.6 - 引入统一字典工具，保持向后兼容
 */

import { labelOf as dictLabelOf } from '@/utils/dict'

// ============================================
// 枚举选项定义（单一事实来源）
// ============================================

/**
 * 性别选项
 */
export const GENDER_OPTIONS = [
  { value: 0, label: '未知' },
  { value: 1, label: '男' },
  { value: 2, label: '女' }
]

/**
 * 用工类型选项
 */
export const EMPLOYMENT_TYPE_OPTIONS = [
  { value: 1, label: '全职' },
  { value: 2, label: '兼职' },
  { value: 3, label: '实习' },
  { value: 4, label: '外包' },
  { value: 5, label: '劳务派遣' }
]

/**
 * 员工状态选项
 */
export const EMPLOYEE_STATUS_OPTIONS = [
  { value: 1, label: '在职' },
  { value: 2, label: '试用' },
  { value: 3, label: '停薪留职' },
  { value: 4, label: '离职' }
]

/**
 * 学历选项
 */
export const EDUCATION_OPTIONS = [
  { value: 0, label: '未知' },
  { value: 1, label: '初中及以下' },
  { value: 2, label: '高中/中专' },
  { value: 3, label: '大专' },
  { value: 4, label: '本科' },
  { value: 5, label: '硕士' },
  { value: 6, label: '博士' }
]

/**
 * 婚姻状况选项
 */
export const MARITAL_STATUS_OPTIONS = [
  { value: 0, label: '未知' },
  { value: 1, label: '未婚' },
  { value: 2, label: '已婚' },
  { value: 3, label: '离异' },
  { value: 4, label: '丧偶' }
]

// ============================================
// 工具方法（向后兼容 + 统一字典工具）
// ============================================

/**
 * 根据 value 获取 label（向后兼容方法）
 * 
 * @deprecated 推荐使用 @/utils/dict 中的 labelOf
 * @param {Array} options - 选项数组
 * @param {*} value - 值（支持 string/number/null）
 * @param {string} fallback - 默认值
 * @returns {string} label
 */
export function labelOf(options, value, fallback = '-') {
  return dictLabelOf(options, value, fallback)
}

/**
 * 性别 label 映射
 */
export function genderLabel(value) {
  return dictLabelOf(GENDER_OPTIONS, value, '未知')
}

/**
 * 用工类型 label 映射
 */
export function employmentTypeLabel(value) {
  return dictLabelOf(EMPLOYMENT_TYPE_OPTIONS, value, '未知')
}

/**
 * 员工状态 label 映射
 */
export function employeeStatusLabel(value) {
  return dictLabelOf(EMPLOYEE_STATUS_OPTIONS, value, '未知')
}

/**
 * 学历 label 映射
 */
export function educationLabel(value) {
  return dictLabelOf(EDUCATION_OPTIONS, value, '未知')
}

/**
 * 婚姻状况 label 映射
 */
export function maritalStatusLabel(value) {
  return dictLabelOf(MARITAL_STATUS_OPTIONS, value, '未知')
}

// ============================================
// 默认导出（便于按需引入）
// ============================================

export default {
  GENDER_OPTIONS,
  EMPLOYMENT_TYPE_OPTIONS,
  EMPLOYEE_STATUS_OPTIONS,
  EDUCATION_OPTIONS,
  MARITAL_STATUS_OPTIONS,
  labelOf,
  genderLabel,
  employmentTypeLabel,
  employeeStatusLabel,
  educationLabel,
  maritalStatusLabel
}
