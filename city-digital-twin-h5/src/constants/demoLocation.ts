/**
 * 地图初始视野中心（与 demo_data.sql 数据区一致，WGS-84）
 * 仅用于首屏/定位失败时的默认视野，不是单独的「演示模式」
 */
export const DEFAULT_MAP_CENTER = {
  lng: 121.538,
  lat: 38.888,
  label: '地图选点',
}

/** @deprecated 使用 DEFAULT_MAP_CENTER */
export const DEMO_CENTER = DEFAULT_MAP_CENTER
