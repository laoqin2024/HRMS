import request from '@/utils/request'

export const getUserList = () => {
  return request({
    url: '/user/list',
    method: 'get'
  })
}

export const getUserById = (id) => {
  return request({
    url: `/user/${id}`,
    method: 'get'
  })
}

export const saveUser = (data) => {
  return request({
    url: '/user',
    method: 'post',
    data
  })
}

export const updateUser = (data) => {
  return request({
    url: '/user',
    method: 'put',
    data
  })
}

export const deleteUser = (id) => {
  return request({
    url: `/user/${id}`,
    method: 'delete'
  })
}

export const getUserRole = (id) => {
  return request({
    url: `/user/${id}/role`,
    method: 'get'
  })
}

export const assignRole = (id, roleCode) => {
  return request({
    url: `/user/${id}/role`,
    method: 'post',
    data: { roleCode }
  })
}
