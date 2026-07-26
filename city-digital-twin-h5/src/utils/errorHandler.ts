import { showToast, showDialog } from 'vant'
import { AxiosError } from 'axios'

export interface ErrorInfo {
  code?: number
  message: string
  detail?: string
  recoverable?: boolean
}

export const ERROR_CODES = {
  NETWORK_ERROR: -1,
  AUTH_EXPIRED: 401,
  FORBIDDEN: 403,
  NOT_FOUND: 404,
  SERVER_ERROR: 500,
}

export class AppError extends Error {
  code: number
  detail?: string
  recoverable: boolean

  constructor(code: number, message: string, detail?: string, recoverable = true) {
    super(message)
    this.code = code
    this.detail = detail
    this.recoverable = recoverable
    this.name = 'AppError'
  }
}

export const parseError = (error: unknown): ErrorInfo => {
  if (error instanceof AppError) {
    return {
      code: error.code,
      message: error.message,
      detail: error.detail,
      recoverable: error.recoverable,
    }
  }

  if (error instanceof AxiosError) {
    const status = error.response?.status
    const message = error.response?.data?.message || error.message

    switch (status) {
      case ERROR_CODES.AUTH_EXPIRED:
        return { code: status, message: '登录已过期，请重新登录', recoverable: false }
      case ERROR_CODES.FORBIDDEN:
        return { code: status, message: '暂无权限访问此资源', recoverable: false }
      case ERROR_CODES.NOT_FOUND:
        return { code: status, message: '请求的资源不存在', recoverable: true }
      case ERROR_CODES.SERVER_ERROR:
        return { code: status, message: '服务器内部错误', detail: message, recoverable: true }
      default:
        return {
          code: ERROR_CODES.NETWORK_ERROR,
          message: message || '网络请求失败',
          recoverable: true,
        }
    }
  }

  if (error instanceof Error) {
    return { code: ERROR_CODES.NETWORK_ERROR, message: error.message, recoverable: true }
  }

  return {
    code: ERROR_CODES.NETWORK_ERROR,
    message: String(error) || '未知错误',
    recoverable: true,
  }
}

export const handleError = async (
  error: unknown,
  options?: {
    showToast?: boolean
    showDialog?: boolean
    fallbackMessage?: string
  }
): Promise<void> => {
  const { showToast: shouldShowToast = true, showDialog: shouldShowDialog = false, fallbackMessage } = options || {}
  const errorInfo = parseError(error)

  if (errorInfo.code === ERROR_CODES.AUTH_EXPIRED) {
    await showDialog({
      title: '登录过期',
      message: errorInfo.message,
      confirmButtonText: '重新登录',
      showCancelButton: false,
    })
    import('@/utils/token').then((m) => m.clearAuth())
    import('@/router').then((m) => m.default.replace('/login'))
    return
  }

  if (shouldShowDialog && !errorInfo.recoverable) {
    await showDialog({
      title: '提示',
      message: errorInfo.message,
      showCancelButton: false,
    })
    return
  }

  if (shouldShowToast) {
    showToast(fallbackMessage || errorInfo.message)
  }
}

export const withErrorHandling = <T>(
  fn: () => Promise<T>,
  options?: {
    showToast?: boolean
    fallbackMessage?: string
    onError?: (error: ErrorInfo) => void
  }
): Promise<T | null> => {
  return fn().catch((error) => {
    const errorInfo = parseError(error)
    options?.onError?.(errorInfo)
    if (options?.showToast !== false) {
      showToast(options?.fallbackMessage || errorInfo.message)
    }
    return null
  })
}