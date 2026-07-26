/**
 * 防抖函数
 * @param fn - 需要防抖的函数
 * @param delay - 延迟时间（毫秒）
 * @param options - 配置选项
 * @returns 防抖后的函数
 */
export function debounce<T extends (...args: Parameters<T>) => void>(
  fn: T,
  delay: number,
  options: {
    leading?: boolean
    trailing?: boolean
  } = {}
): (...args: Parameters<T>) => void {
  const { leading = false, trailing = true } = options
  
  let timer: ReturnType<typeof setTimeout> | null = null
  let isLeading = true
  
  return function (this: unknown, ...args: Parameters<T>) {
    if (leading && isLeading) {
      fn.apply(this, args)
      isLeading = false
    }
    
    if (timer) {
      clearTimeout(timer)
    }
    
    timer = setTimeout(() => {
      if (trailing) {
        fn.apply(this, args)
      }
      isLeading = true
      timer = null
    }, delay)
  }
}

/**
 * 节流函数
 * @param fn - 需要节流的函数
 * @param delay - 节流时间（毫秒）
 * @param options - 配置选项
 * @returns 节流后的函数
 */
export function throttle<T extends (...args: Parameters<T>) => void>(
  fn: T,
  delay: number,
  options: {
    leading?: boolean
    trailing?: boolean
  } = {}
): (...args: Parameters<T>) => void {
  const { leading = true, trailing = true } = options
  
  let lastTime = 0
  let timer: ReturnType<typeof setTimeout> | null = null
  
  return function (this: unknown, ...args: Parameters<T>) {
    const now = Date.now()
    
    if (!lastTime && leading) {
      fn.apply(this, args)
      lastTime = now
      return
    }
    
    const remaining = delay - (now - lastTime)
    
    if (remaining <= 0) {
      if (timer) {
        clearTimeout(timer)
        timer = null
      }
      fn.apply(this, args)
      lastTime = now
    } else if (trailing && !timer) {
      timer = setTimeout(() => {
        fn.apply(this, args)
        lastTime = Date.now()
        timer = null
      }, remaining)
    }
  }
}

/**
 * 带 Promise 的防抖函数
 * @param fn - 需要防抖的异步函数
 * @param delay - 延迟时间（毫秒）
 * @returns 防抖后的函数
 */
export function debouncePromise<T extends (...args: Parameters<T>) => Promise<ReturnType<T>>>(
  fn: T,
  delay: number
): (...args: Parameters<T>) => Promise<ReturnType<T>> {
  let timer: ReturnType<typeof setTimeout> | null = null
  
  return function (this: unknown, ...args: Parameters<T>): Promise<ReturnType<T>> {
    return new Promise((resolve, reject) => {
      if (timer) {
        clearTimeout(timer)
      }
      
      timer = setTimeout(async () => {
        try {
          const result = await fn.apply(this, args)
          resolve(result)
        } catch (error) {
          reject(error)
        } finally {
          timer = null
        }
      }, delay)
    })
  }
}

/**
 * 函数只执行一次
 * @param fn - 需要只执行一次的函数
 * @returns 只执行一次的函数
 */
export function once<T extends (...args: Parameters<T>) => ReturnType<T>>(
  fn: T
): (...args: Parameters<T>) => ReturnType<T> | undefined {
  let hasRun = false
  
  return function (this: unknown, ...args: Parameters<T>) {
    if (hasRun) return undefined
    hasRun = true
    return fn.apply(this, args)
  }
}

export default {
  debounce,
  throttle,
  debouncePromise,
  once,
}