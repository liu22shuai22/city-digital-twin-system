/** H5 分享工具：优先复制链接；仅在真机且系统分享可用时调用 Web Share API */

export interface SharePayload {
  title: string
  text: string
  url: string
}

export const buildInviteText = ({ title, text, url }: SharePayload) =>
  `${title}\n${text}\n${url}`

export const canUseNativeShare = (payload: SharePayload): boolean => {
  if (typeof navigator === 'undefined' || typeof navigator.share !== 'function') {
    return false
  }
  // 桌面 Chrome 常有 share 但仍弹「无法显示共享方法」，仅在移动端尝试
  const ua = navigator.userAgent || ''
  const isMobile = /Android|iPhone|iPad|iPod|Mobile/i.test(ua)
  if (!isMobile) return false

  try {
    if (typeof navigator.canShare === 'function' && !navigator.canShare(payload)) {
      return false
    }
  } catch {
    return false
  }
  return true
}

export const copyText = async (text: string) => {
  if (navigator.clipboard?.writeText) {
    await navigator.clipboard.writeText(text)
    return
  }
  const textarea = document.createElement('textarea')
  textarea.value = text
  textarea.setAttribute('readonly', 'readonly')
  textarea.style.position = 'fixed'
  textarea.style.top = '-1000px'
  textarea.style.opacity = '0'
  document.body.appendChild(textarea)
  textarea.select()
  const ok = document.execCommand('copy')
  document.body.removeChild(textarea)
  if (!ok) throw new Error('copy failed')
}

/** 系统分享；用户取消返回 false，失败抛错 */
export const nativeShare = async (payload: SharePayload): Promise<boolean> => {
  try {
    await navigator.share(payload)
    return true
  } catch (err) {
    const name = err instanceof DOMException ? err.name : ''
    if (name === 'AbortError') return false
    throw err
  }
}
