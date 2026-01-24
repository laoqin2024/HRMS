import request from '@/utils/request'

export const getEmployeeList = () => {
  return request({
    url: '/employee/list',
    method: 'get'
  })
}

export const getEmployeeById = (id) => {
  return request({
    url: `/employee/${id}`,
    method: 'get'
  })
}

export const saveEmployee = (data) => {
  return request({
    url: '/employee',
    method: 'post',
    data
  })
}

export const updateEmployee = (data) => {
  return request({
    url: '/employee',
    method: 'put',
    data
  })
}

export const deleteEmployee = (id) => {
  return request({
    url: `/employee/${id}`,
    method: 'delete'
  })
}
