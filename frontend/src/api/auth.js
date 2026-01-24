import request from '@/utils/request'

export const login = (data) => {
  return request({
    url: '/auth/login',
    method: 'post',
    data
  })
}

export const logout = () => {
  return request({
    url: '/auth/logout',
    method: 'post'
  })
}

export const getMenu = () => {
  return request({
    url: '/auth/menu',
    method: 'get'
  })
}

export const getRoleList = () => {
  return request({
    url: '/role/list',
    method: 'get'
  })
}
