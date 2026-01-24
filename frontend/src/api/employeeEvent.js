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
 * 查询员工异动事件列表
 */
export function listEmployeeEvents(employeeId) {
  return request({
    url: '/employee/event/list',
    method: 'get',
    params: { employeeId }
  })
}
