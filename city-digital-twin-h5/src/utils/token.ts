const AUTH_TOKEN_KEY = 'auth_token'
const USER_ID_KEY = 'user_id'
const USER_NICKNAME_KEY = 'user_nickname'

export interface AuthUserInfo {
  userId: number
  nickname: string
}

export const getAuthToken = (): string | null => {
  return localStorage.getItem(AUTH_TOKEN_KEY)
}

export const setAuthInfo = (token: string, userId: number, nickname: string) => {
  localStorage.setItem(AUTH_TOKEN_KEY, token)
  localStorage.setItem(USER_ID_KEY, String(userId))
  localStorage.setItem(USER_NICKNAME_KEY, nickname)
}

export const getUserInfo = (): AuthUserInfo | null => {
  const token = getAuthToken()
  if (!token) return null
  const userId = localStorage.getItem(USER_ID_KEY)
  const nickname = localStorage.getItem(USER_NICKNAME_KEY)
  if (!userId || !nickname) return null
  return { userId: Number(userId), nickname }
}

export const clearAuth = () => {
  localStorage.removeItem(AUTH_TOKEN_KEY)
  localStorage.removeItem(USER_ID_KEY)
  localStorage.removeItem(USER_NICKNAME_KEY)
  // 退出时清助手本地对话，避免共享设备串号
  try {
    localStorage.removeItem('ai_chat_v1')
  } catch {
    /* ignore */
  }
}

export const hasAuthToken = (): boolean => {
  return !!getAuthToken()
}

export const getUserId = (): number => {
  const userId = localStorage.getItem(USER_ID_KEY)
  return userId ? Number(userId) : 0
}
