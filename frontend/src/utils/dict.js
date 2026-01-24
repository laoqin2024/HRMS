/**
 * 字典工具类
 * 统一处理枚举/字典的类型转换和 label 映射
 * 
 * @author HRMS Team
 * @since V3.0.6
 */

/**
 * 将值转换为 Number 或 null
 * 防止空字符串、undefined 产生 NaN
 * 
 * @param {*} value - 任意值
 * @returns {number|null} Number 或 null
 * 
 * @example
 * toNumberOrNull(1)          // 1
 * toNumberOrNull("2")        // 2
 * toNumberOrNull("")         // null
 * toNumberOrNull(null)       // null
 * toNumberOrNull(undefined)  // null
 * toNumberOrNull("abc")      // null (NaN → null)
 */
export function toNumberOrNull(value) {
  // null/undefined/空字符串 → null
  if (value === null || value === undefined || value === '') {
    return null
  }
  
  // 转换为 Number
  const num = Number(value)
  
  // NaN → null
  if (isNaN(num)) {
    return null
  }
  
  return num
}

/**
 * 根据 value 从 options 中获取 label
 * 支持 String/Number 类型的 value，自动转换后匹配
 * 
 * @param {Array} options - 选项数组 [{value, label}, ...]
 * @param {*} value - 值（支持 string/number/null/undefined）
 * @param {string} fallback - 默认值（默认 '-'）
 * @returns {string} label 或 fallback
 * 
 * @example
 * const options = [{value: 1, label: '男'}, {value: 2, label: '女'}]
 * labelOf(options, 1)        // '男'
 * labelOf(options, "1")      // '男'
 * labelOf(options, null)     // '-'
 * labelOf(options, 99)       // '-'
 * labelOf(options, 99, '未知') // '未知'
 */
export function labelOf(options, value, fallback = '-') {
  // null/undefined/空字符串 → fallback
  if (value === null || value === undefined || value === '') {
    return fallback
  }
  
  // 统一转换为 Number 进行匹配
  const numValue = Number(value)
  if (isNaN(numValue)) {
    return fallback
  }
  
  // 查找匹配的 option
  const option = options.find(opt => opt.value === numValue)
  return option ? option.label : fallback
}

/**
 * 批量转换对象中的枚举字段为 Number
 * 
 * @param {Object} obj - 源对象
 * @param {Array<string>} fields - 需要转换的字段名数组
 * @returns {Object} 新对象（不修改原对象）
 * 
 * @example
 * const form = { name: '张三', gender: '', status: '1' }
 * const payload = convertEnumFields(form, ['gender', 'status'])
 * // { name: '张三', gender: null, status: 1 }
 */
export function convertEnumFields(obj, fields) {
  const result = { ...obj }
  fields.forEach(field => {
    if (field in result) {
      result[field] = toNumberOrNull(result[field])
    }
  })
  return result
}

/**
 * 从 options 中提取所有 value 组成数组
 * 用于校验枚举值是否合法
 * 
 * @param {Array} options - 选项数组
 * @returns {Array<number>} value 数组
 * 
 * @example
 * const options = [{value: 1, label: '男'}, {value: 2, label: '女'}]
 * getValidValues(options)  // [1, 2]
 */
export function getValidValues(options) {
  return options.map(opt => opt.value)
}

/**
 * 校验值是否在 options 的合法范围内
 * 
 * @param {Array} options - 选项数组
 * @param {*} value - 待校验的值
 * @returns {boolean} 是否合法
 * 
 * @example
 * const options = [{value: 1, label: '男'}, {value: 2, label: '女'}]
 * isValidValue(options, 1)    // true
 * isValidValue(options, "1")  // true
 * isValidValue(options, 99)   // false
 * isValidValue(options, null) // true (null 视为合法)
 */
export function isValidValue(options, value) {
  // null/undefined 视为合法（允许不选）
  if (value === null || value === undefined || value === '') {
    return true
  }
  
  const numValue = toNumberOrNull(value)
  if (numValue === null) {
    return false
  }
  
  return options.some(opt => opt.value === numValue)
}

/**
 * 构建 Element Plus Select 的 options 属性
 * 
 * @param {Array} options - 选项数组
 * @param {boolean} includeEmpty - 是否包含"请选择"空选项
 * @returns {Array} 格式化后的 options
 * 
 * @example
 * const options = [{value: 1, label: '男'}, {value: 2, label: '女'}]
 * buildSelectOptions(options, true)
 * // [{value: null, label: '请选择'}, {value: 1, label: '男'}, {value: 2, label: '女'}]
 */
export function buildSelectOptions(options, includeEmpty = false) {
  if (includeEmpty) {
    return [{ value: null, label: '请选择' }, ...options]
  }
  return options
}

/**
 * 从后端 VO 中提取枚举字段的 code 和 name
 * 用于表格列的自定义渲染
 * 
 * @param {Object} row - 表格行数据
 * @param {string} field - 字段名（如 'gender'）
 * @param {Array} options - 选项数组（兜底用）
 * @returns {Object} { code, name }
 * 
 * @example
 * const row = { gender: 1, genderName: '男' }
 * extractEnumField(row, 'gender', GENDER_OPTIONS)
 * // { code: 1, name: '男' }
 * 
 * const row2 = { gender: 1 }  // 后端未返回 genderName
 * extractEnumField(row2, 'gender', GENDER_OPTIONS)
 * // { code: 1, name: '男' } (从 options 兜底)
 */
export function extractEnumField(row, field, options) {
  const code = row[field]
  const nameField = `${field}Name`
  const name = row[nameField] || labelOf(options, code, '-')
  
  return { code, name }
}

export default {
  toNumberOrNull,
  labelOf,
  convertEnumFields,
  getValidValues,
  isValidValue,
  buildSelectOptions,
  extractEnumField
}
