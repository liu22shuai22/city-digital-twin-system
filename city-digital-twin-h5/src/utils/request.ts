import axios from 'axios'
import type { AxiosError, AxiosRequestConfig } from 'axios'
import { showToast } from 'vant'
import { clearAuth, getAuthToken } from './token'
import { ERROR_CODES } from './errorHandler'

const instance = axios.create({
  baseURL: '/api',
  timeout: 10000,
})

instance.interceptors.request.use(
  (config) => {
    const token = getAuthToken()
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    if (config.data instanceof FormData && config.headers) {
      const h = config.headers as Record<string, unknown> & {
        delete?: (key: string) => void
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
  (error: AxiosError<{ message?: string; code?: number }>) => {
    const status = error.response?.status
    const dataMessage = error.response?.data?.message
    const errorCode = error.response?.data?.code

    if (status === ERROR_CODES.AUTH_EXPIRED) {
      clearAuth()
      showToast('登录已过期，请重新登录')
      import('@/router').then((m) => {
        if (m.default.currentRoute.value.path !== '/login') {
          m.default.replace('/login')
        }
      })
      return Promise.reject(error)
    }

    const skipToast = (error.config as AppRequestConfig | undefined)?.skipErrorToast
    if (!skipToast) {
      const message = dataMessage || error.message || '网络错误'
      if (errorCode) {
        showToast(`[${errorCode}] ${message}`)
      } else {
        showToast(message)
      }
    }
    return Promise.reject(error)
  }
)

export interface AppRequestConfig extends AxiosRequestConfig {
  skipErrorToast?: boolean
  loadingTaskId?: string
}

function request<T = unknown>(config: AppRequestConfig): Promise<T> {
  return instance(config) as Promise<T>
}

export default request