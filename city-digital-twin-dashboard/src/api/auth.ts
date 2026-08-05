import request from './request'
import type { AdminLoginResult, AdminUserInfo } from './types'

export const adminLogin = (data: { username: string; password: string }) => {
  return request<AdminLoginResult>({
    url: '/admin/auth/login',
    method: 'post',
    data,
    skipErrorToast: true,
  })
}

export const getAdminInfo = () => {
  return request<AdminUserInfo>({
    url: '/admin/auth/info',
    method: 'get',
  })
}
