/**
 * 统一分页 Headers 读取工具
 * 用于从后端响应头中提取分页信息
 */

/**
 * 读取分页响应头
 * @param {Object} headers - 响应头对象（来自 res._headers）
 * @returns {{ total: number, pageNum: number|null, pageSize: number|null }}
 */
export function readPageHeaders(headers) {
  if (!headers) {
    return { total: 0, pageNum: null, pageSize: null }
  }

  const readHeaderNumber = (key) => {
    const v = headers[key] ?? headers[key.toLowerCase()] ?? headers[key.toUpperCase()]
    const n = Number(v)
    return Number.isFinite(n) ? n : null
  }

  const total = readHeaderNumber('x-total-count')
  const pageNum = readHeaderNumber('x-page-num')
  const pageSize = readHeaderNumber('x-page-size')

  return {
    total: total !== null ? total : 0,
    pageNum,
    pageSize
  }
}
