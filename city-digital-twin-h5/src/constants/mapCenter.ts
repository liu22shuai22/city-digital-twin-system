import { config } from '@/config'

/** 地图默认视野中心（WGS-84），GPS 失败或未授权时作为 fallback */
export const DEFAULT_MAP_CENTER = config.mapCenter

/** 部署城市名称，用于空态提示等文案 */
export const CITY_NAME = config.cityName
