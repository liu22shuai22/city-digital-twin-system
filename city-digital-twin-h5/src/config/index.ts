export interface MapCenter {
  lng: number
  lat: number
  label: string
}

export interface AppConfig {
  title: string
  apiBaseUrl: string
  mapTileUrl: string
  mapAttribution: string
  debug: boolean
  version: string
  cityName: string
  mapCenter: MapCenter
}

function parseCoord(raw: string | undefined, fallback: number): number {
  const n = Number(raw)
  return Number.isFinite(n) ? n : fallback
}

const defaultLng = 121.538
const defaultLat = 38.888

export const config: AppConfig = {
  title: import.meta.env.VITE_APP_TITLE || '城市数字孪生平台',
  apiBaseUrl: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080',
  mapTileUrl: import.meta.env.VITE_MAP_TILE_URL || 'https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png',
  mapAttribution: import.meta.env.VITE_MAP_ATTRIBUTION || '© OpenStreetMap contributors',
  debug: import.meta.env.VITE_APP_DEBUG === 'true',
  version: import.meta.env.VITE_APP_VERSION || '1.0.0',
  cityName: import.meta.env.VITE_CITY_NAME || '本市',
  mapCenter: {
    lng: parseCoord(import.meta.env.VITE_MAP_CENTER_LNG, defaultLng),
    lat: parseCoord(import.meta.env.VITE_MAP_CENTER_LAT, defaultLat),
    label: import.meta.env.VITE_MAP_CENTER_LABEL || '城市中心区',
  },
}

export const getApiUrl = (path: string): string => {
  if (path.startsWith('http')) {
    return path
  }
  return `${config.apiBaseUrl}${path}`
}

export default config