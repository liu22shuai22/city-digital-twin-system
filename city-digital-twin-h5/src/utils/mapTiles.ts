import type { TileLayerOptions } from 'leaflet'

export interface MapTileSource {
  name: string
  url: string
  options?: TileLayerOptions
}

/**
 * 国内可用瓦片源（已移除失效的 tile.openstreetmap.cn / 官方 OSM）。
 * 默认优先高德，失败时自动降级。
 */
export const MAP_TILE_SOURCES: MapTileSource[] = [
  {
    name: 'amap',
    url: 'https://webrd0{s}.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x={x}&y={y}&z={z}',
    options: {
      maxZoom: 18,
      subdomains: ['1', '2', '3', '4'],
      attribution: '© 高德地图',
    },
  },
  {
    name: 'geoq',
    url: 'https://map.geoq.cn/ArcGIS/rest/services/ChinaOnlineCommunity/MapServer/tile/{z}/{y}/{x}',
    options: {
      maxZoom: 18,
      attribution: '© GeoQ',
    },
  },
  {
    name: 'arcgis-cn',
    url: 'https://cache1.arcgisonline.cn/ArcGIS/rest/services/ChinaOnlineCommunity/MapServer/tile/{z}/{y}/{x}',
    options: {
      maxZoom: 16,
      attribution: '© Esri China',
    },
  },
  {
    name: 'tencent',
    url: 'https://rt{s}.map.gtimg.com/realtimerender?z={z}&x={x}&y={y}&type=vector&style=0',
    options: {
      maxZoom: 18,
      subdomains: ['0', '1', '2', '3'],
      attribution: '© 腾讯地图',
    },
  },
]
