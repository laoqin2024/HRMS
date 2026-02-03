/**
 * Markdown 工单导出模板工具
 * 用于统一生成异动记录、工单等场景的 Markdown 格式输出
 */

/**
 * 标准化值：null/undefined/'' -> '-'
 * @param {*} v - 原始值
 * @returns {string} 标准化后的字符串
 */
export const normalizeValue = (v) => {
  if (v === undefined || v === null || v === '') return '-'
  return String(v)
}

/**
 * Markdown 转义：转义管道符 |
 * @param {*} v - 原始值
 * @returns {string} 转义后的字符串
 */
export const mdEscape = (v) => {
  if (v === undefined || v === null || v === '') return '-'
  return String(v).replace(/\|/g, '\\|')
}

/**
 * 构建 Markdown 章节
 * @param {string} title - 章节标题（不含 # 前缀）
 * @param {string[]} lines - 章节内容行数组
 * @param {number} level - 标题级别（1-6），默认 2
 * @returns {string} Markdown 章节文本
 */
export const buildSection = (title, lines = [], level = 2) => {
  const prefix = '#'.repeat(Math.max(1, Math.min(6, level)))
  const result = [`${prefix} ${title}`, '']
  if (lines && lines.length > 0) {
    result.push(...lines)
  }
  return result.join('\n')
}

/**
 * 构建 Markdown 键值表格（两列：字段 | 值）
 * @param {Array<{key: string, value: string}>} rows - 键值对数组
 * @returns {string} Markdown 表格文本
 */
export const buildKeyValueTable = (rows) => {
  if (!rows || rows.length === 0) {
    return '| 字段 | 值 |\n| --- | --- |\n| 无 | - |'
  }
  
  const lines = [
    '| 字段 | 值 |',
    '| --- | --- |'
  ]
  
  rows.forEach(row => {
    const key = mdEscape(row.key)
    const value = mdEscape(row.value)
    lines.push(`| ${key} | ${value} |`)
  })
  
  return lines.join('\n')
}

/**
 * 构建 Markdown 对比表格（三列：字段 | 变更前 | 变更后）
 * @param {Array<{field: string, before: string, after: string}>} rows - 对比行数组
 * @returns {string} Markdown 表格文本
 */
export const buildCompareTable = (rows) => {
  if (!rows || rows.length === 0) {
    return '| 字段 | 变更前 | 变更后 |\n| --- | --- | --- |\n| 无 | - | - |'
  }
  
  const lines = [
    '| 字段 | 变更前 | 变更后 |',
    '| --- | --- | --- |'
  ]
  
  rows.forEach(row => {
    const field = mdEscape(row.field)
    const before = mdEscape(row.before)
    const after = mdEscape(row.after)
    lines.push(`| ${field} | ${before} | ${after} |`)
  })
  
  return lines.join('\n')
}

/**
 * 构建 Markdown 对比表格（四列：字段 | 变更前 | 变更后 | 是否变更）
 * @param {Array<{field: string, before: string, after: string, changed: boolean}>} rows - 对比行数组
 * @returns {string} Markdown 表格文本
 */
export const buildCompareTableWithMark = (rows) => {
  if (!rows || rows.length === 0) {
    return '| 字段 | 变更前 | 变更后 | 是否变更 |\n| --- | --- | --- | --- |\n| 无 | - | - | |'
  }
  
  const lines = [
    '| 字段 | 变更前 | 变更后 | 是否变更 |',
    '| --- | --- | --- | --- |'
  ]
  
  rows.forEach(row => {
    const field = mdEscape(row.field)
    const before = mdEscape(row.before)
    const after = mdEscape(row.after)
    const changedMark = row.changed ? '✅' : ''
    lines.push(`| ${field} | ${before} | ${after} | ${changedMark} |`)
  })
  
  return lines.join('\n')
}

/**
 * 构建 Markdown 元数据列表（- key: value 格式）
 * @param {Array<{key: string, value: string}>} items - 元数据项数组
 * @returns {string} Markdown 列表文本
 */
export const buildMetaList = (items) => {
  if (!items || items.length === 0) return ''
  
  const lines = items.map(item => {
    const key = item.key || ''
    const value = mdEscape(item.value)
    return `- ${key}：${value}`
  })
  
  return lines.join('\n')
}
