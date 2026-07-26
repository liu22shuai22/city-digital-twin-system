/** 将后端返回的相对路径转为可访问 URL */
export function resolveMediaUrl(url?: string | null, cacheBust?: number): string {
  if (!url) return ''

  let resolved = url
  if (!url.startsWith('http://') && !url.startsWith('https://') && !url.startsWith('data:')) {
    resolved = url.startsWith('/') ? url : `/${url}`

    const apiOrigin = (import.meta.env.VITE_API_BASE_URL as string | undefined)?.replace(/\/$/, '')
    if (
      apiOrigin &&
      (resolved.startsWith('/uploads/') || resolved.startsWith('/photos/'))
    ) {
      resolved = `${apiOrigin}${resolved}`
    }
  }

  if (cacheBust != null && cacheBust > 0) {
    const sep = resolved.includes('?') ? '&' : '?'
    resolved = `${resolved}${sep}t=${cacheBust}`
  }
  return resolved
}
