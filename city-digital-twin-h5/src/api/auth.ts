import request from '@/utils/request'

export interface LoginParams {
  username: string
  password: string
}

export interface LoginResult {
  token: string
  id: number
  nickname: string
  role: string
}

export interface RegisterParams {
  username: string
  nickname: string
  password: string
}

export interface UserInfoResult {
  id: number
  username: string
  nickname: string
  role: string
  phone?: string
  avatarUrl?: string
}

export const login = (data: LoginParams) => {
  return request<LoginResult>({
    url: '/public/auth/login',
    method: 'post',
    data,
  })
}

export const register = (data: RegisterParams) => {
  return request<UserInfoResult>({
    url: '/public/auth/register',
    method: 'post',
    data,
  })
}

export const getCurrentUser = () => {
  return request<UserInfoResult>({
    url: '/public/auth/info',
    method: 'get',
  })
}

export const updateProfile = (data: { nickname: string; phone?: string }) => {
  return request<UserInfoResult>({
    url: '/public/user/profile',
    method: 'put',
    data: {
      nickname: data.nickname,
      phone: data.phone ?? '',
    },
  })
}

export const changePassword = (data: { oldPassword: string; newPassword: string }) => {
  return request<void>({
    url: '/public/user/password',
    method: 'post',
    data,
  })
}

export const uploadAvatar = (file: File) => {
  const formData = new FormData()
  formData.append('file', file)
  return request<UserInfoResult>({
    url: '/public/user/avatar',
    method: 'post',
    data: formData,
    timeout: 30000,
  })
}
