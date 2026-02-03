import request from '@/utils/request'

/**
 * 创建员工异动事件
 */
export function createEmployeeEvent(data) {
  return request({
    url: '/employee/event',
    method: 'post',
    data
  })
}

/**
 * 查询员工异动事件列表（支持分页）
 * @param {Object|Number} arg - 对象（含 employeeId/pageNum/pageSize）或单个 employeeId
 * @returns {Promise}
 * 
 * 兼容两种调用方式：
 * 1. listEmployeeEvents(employeeId) - 不分页，返回全部
 * 2. listEmployeeEvents({ employeeId, pageNum, pageSize }) - 分页查询
 */
export function listEmployeeEvents(arg) {
  const params = typeof arg === 'object' ? arg : { employeeId: arg }
  return request({
    url: '/employee/event/list',
    method: 'get',
    params
  })
}
