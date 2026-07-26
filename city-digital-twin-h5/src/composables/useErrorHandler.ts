import type { ErrorInfo } from '@/utils/errorHandler'
import { handleError, withErrorHandling } from '@/utils/errorHandler'

export const useErrorHandler = () => {
  const handleApiError = async (
    error: unknown,
    options?: {
      showToast?: boolean
      showDialog?: boolean
      fallbackMessage?: string
    }
  ) => {
    await handleError(error, options)
  }

  const wrapApiCall = <T>(
    fn: () => Promise<T>,
    options?: {
      showToast?: boolean
      fallbackMessage?: string
      onError?: (error: ErrorInfo) => void
    }
  ): Promise<T | null> => {
    return withErrorHandling(fn, options)
  }

  return {
    handleApiError,
    wrapApiCall,
  }
}