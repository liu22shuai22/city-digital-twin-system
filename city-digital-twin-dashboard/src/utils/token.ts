const AUTH_TOKEN_KEY = 'admin_auth_token'
const USER_ID_KEY = 'admin_user_id'
const USER_NICKNAME_KEY = 'admin_user_nickname'
const USER_ROLE_KEY = 'admin_user_role'

export const getAuthToken = (): string | null => localStorage.getItem(AUTH_TOKEN_KEY)

export const setAuthInfo = (
  token: string,
  userId: number,
  nickname: string,
  role: string
) => {
  localStorage.setItem(AUTH_TOKEN_KEY, token)
  localStorage.setItem(USER_ID_KEY, String(userId))
  localStorage.setItem(USER_NICKNAME_KEY, nickname)
  localStorage.setItem(USER_ROLE_KEY, role)
}

export const getAdminNickname = (): string | null =>
  localStorage.getItem(USER_NICKNAME_KEY)

export const getAdminRole = (): string | null =>
  localStorage.getItem(USER_ROLE_KEY)

export const clearAuth = () => {
  localStorage.removeItem(AUTH_TOKEN_KEY)
  localStorage.removeItem(USER_ID_KEY)
  localStorage.removeItem(USER_NICKNAME_KEY)
  localStorage.removeItem(USER_ROLE_KEY)
}

export const hasAuthToken = (): boolean => !!getAuthToken()
