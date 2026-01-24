import request from '@/utils/request'

export const getPositionList = () => {
  return request({
    url: '/position/list',
    method: 'get'
  })
}

export const getPositionById = (id) => {
  return request({
    url: `/position/${id}`,
    method: 'get'
  })
}

export const savePosition = (data) => {
  return request({
    url: '/position',
    method: 'post',
    data
  })
}

export const updatePosition = (data) => {
  return request({
    url: '/position',
    method: 'put',
    data
  })
}

export const deletePosition = (id) => {
  return request({
    url: `/position/${id}`,
    method: 'delete'
  })
}
