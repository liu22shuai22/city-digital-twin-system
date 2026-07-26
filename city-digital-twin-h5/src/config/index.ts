export interface AppConfig {
  title: string
  apiBaseUrl: string
  mapTileUrl: string
  mapAttribution: string
  debug: boolean
  version: string
}

export const config: AppConfig = {
  title: import.meta.env.VITE_APP_TITLE || '城市数字孪生平台',
  apiBaseUrl: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080',
  mapTileUrl: import.meta.env.VITE_MAP_TILE_URL || 'https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png',
  mapAttribution: import.meta.env.VITE_MAP_ATTRIBUTION || '© OpenStreetMap contributors',
  debug: import.meta.env.VITE_APP_DEBUG === 'true',
  version: import.meta.env.VITE_APP_VERSION || '1.0.0',
}

export const getApiUrl = (path: string): string => {
  if (path.startsWith('http')) {
    return path
  }
  return `${config.apiBaseUrl}${path}`
}

export default config