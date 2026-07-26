import axios from 'axios'
import type { AxiosError, AxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'
import { clearAuth, getAuthToken } from '@/utils/token'

const instance = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 15000,
})

instance.interceptors.request.use(
  (config) => {
    const token = getAuthToken()
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    if (config.data instanceof FormData && config.headers) {
      const h = config.headers as Record<string, unknown> & {
        setContentType?: (v: false) => void
      }
      if (typeof h.setContentType === 'function') {
        h.setContentType(false)
      } else {
        delete h['Content-Type']
        delete h['content-type']
      }
    }
    return config
  },
  (error) => Promise.reject(error)
)

instance.interceptors.response.use(
  (response) => response.data,
  (error: AxiosError<{ message?: string }>) => {
    const status = error.response?.status
    const message =
      error.response?.data?.message || error.message || '网络错误'

    if (status === 401) {
      clearAuth()
      ElMessage.error('登录已过期，请重新登录')
      import('@/router').then((m) => {
        if (m.default.currentRoute.value.path !== '/login') {
          m.default.replace('/login')
        }
      })
      return Promise.reject(error)
    }

    const skipToast = (error.config as AppRequestConfig | undefined)?.skipErrorToast
    if (!skipToast) {
      ElMessage.error(message)
    }
    return Promise.reject(error)
  }
)

export interface AppRequestConfig extends AxiosRequestConfig {
  skipErrorToast?: boolean
}

function request<T = unknown>(config: AppRequestConfig): Promise<T> {
  return instance(config) as Promise<T>
}

export default request
