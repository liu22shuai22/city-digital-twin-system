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
      let message = dataMessage || error.message || '网络错误'
      if (!error.response) {
        if (error.code === 'ECONNABORTED') {
          message = '请求超时，请稍后重试'
        } else {
          message = '无法连接服务器，请确认后端已启动（默认 8080 端口）'
        }
      } else if (status === 503 && !dataMessage) {
        message = '后端服务暂不可用，请稍后重试'
      }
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