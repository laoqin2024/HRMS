import request from '@/utils/request'

export const getDepartmentList = () => {
  return request({
    url: '/department/list',
    method: 'get'
  })
}

export const getDepartmentById = (id) => {
  return request({
    url: `/department/${id}`,
    method: 'get'
  })
}

export const saveDepartment = (data) => {
  return request({
    url: '/department',
    method: 'post',
    data
  })
}

export const updateDepartment = (data) => {
  return request({
    url: '/department',
    method: 'put',
    data
  })
}

export const deleteDepartment = (id) => {
  return request({
    url: `/department/${id}`,
    method: 'delete'
  })
}
