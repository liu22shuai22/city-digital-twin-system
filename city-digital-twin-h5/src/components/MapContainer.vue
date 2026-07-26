<template>
  <div class="map-container" ref="mapRef">
    <div class="layer-controls" v-if="showLayerControls">
      <button
        class="layer-toggle"
        :class="{ active: vitalityLayerVisible }"
        @click="onVitalityLayerToggle"
        title="道路活力色带"
      >
        <span class="toggle-icon">🏛️</span>
        <span class="toggle-label">活力色带</span>
      </button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount, watch } from 'vue'
import L from 'leaflet'
import { MAP_TILE_SOURCES } from '@/utils/mapTiles'

interface VitalityRoad {
  id: number
  geometry: {
    type: string
    coordinates: number[][]
  }
  vitalityScore: number
}

const getVitalityColor = (score: number): string => {
  if (score <= 30) return '#95a5a6'
  if (score <= 60) return '#f39c12'
  return '#27ae60'
}

export interface MapMarkerItem {
  lat: number
  lng: number
  icon?: string
  popup?: string
  id?: string | number
  name?: string
  color?: string
  isCenter?: boolean
  highlighted?: boolean
  distance?: number
  categoryLabel?: string
  isPhoto?: boolean
}

const props = defineProps<{
  center?: [number, number]
  zoom?: number
  markers?: MapMarkerItem[]
  polygons?: Array<{ latlngs: [number, number][]; color?: string; fillColor?: string }>
  /** 按米计半径的地理圆（比多边形近似更圆滑） */
  circles?: Array<{
    lat: number
    lng: number
    radiusM: number
    color?: string
    fillColor?: string
    fillOpacity?: number
    weight?: number
  }>
  polylines?: Array<{ latlngs: [number, number][]; color?: string; weight?: number }>
}>()

const emit = defineEmits<{
  (e: 'map-ready', map: L.Map): void
  (e: 'marker-click', marker: MapMarkerItem): void
  (e: 'map-click', event: L.LeafletMouseEvent): void
  (e: 'map-moveend', center: { lat: number; lng: number }): void
  (e: 'map-movestart'): void
}>()

const mapRef = ref<HTMLElement | null>(null)
const showLayerControls = ref(true)
let mapInstance: L.Map | null = null
let markerLayerGroup = L.layerGroup()
let shapeLayerGroup = L.layerGroup()
let vitalityLayerGroup = L.layerGroup()
let currentTileLayer: L.TileLayer | null = null
let tileSourceIndex = 0
let tileErrorCount = 0
let tileLoadCount = 0
let tileFallbackTriggered = false
let tileProbeTimer: ReturnType<typeof setTimeout> | null = null
let vitalityDebounceTimer: ReturnType<typeof setTimeout> | null = null
let vitalityLayerVisible = true
let resizeObserver: ResizeObserver | null = null

const onVitalityLayerToggle = () => {
  toggleVitalityLayer(!vitalityLayerVisible)
}

const switchToNextTileSource = (map: L.Map, failedName: string) => {
  if (tileFallbackTriggered) return
  if (tileSourceIndex >= MAP_TILE_SOURCES.length - 1) {
    console.warn('[MapContainer] 所有地图瓦片源均不可用')
    return
  }
  tileFallbackTriggered = true
  tileSourceIndex += 1
  console.info(
    `[MapContainer] 瓦片源 ${failedName} 不可用，切换至 ${MAP_TILE_SOURCES[tileSourceIndex].name}`
  )
  attachTileLayer(map)
}

const generateMockVitalityRoads = (minLng: number, minLat: number, maxLng: number, maxLat: number): VitalityRoad[] => {
  const roads: VitalityRoad[] = []
  const centerLng = (minLng + maxLng) / 2
  const centerLat = (minLat + maxLat) / 2
  const spanLng = maxLng - minLng
  const spanLat = maxLat - minLat

  const roadConfigs = [
    { points: [[0, 0], [0.3, 0.1], [0.6, -0.05], [1, 0]], score: 85 },
    { points: [[0, 0.2], [0.4, 0.3], [0.8, 0.25]], score: 45 },
    { points: [[0.2, -0.1], [0.5, -0.3], [0.9, -0.2]], score: 25 },
    { points: [[-0.1, -0.2], [0.3, -0.15], [0.7, -0.25], [1.1, -0.2]], score: 72 },
    { points: [[0.1, 0.4], [0.5, 0.5], [0.9, 0.45]], score: 58 },
    { points: [[-0.05, 0.1], [0.25, 0.05], [0.5, 0.15], [0.75, 0.1]], score: 90 },
  ]

  roadConfigs.forEach((config, index) => {
    const coordinates = config.points.map(([relLng, relLat]) => [
      centerLng + (relLng - 0.5) * spanLng * 1.2,
      centerLat + (relLat - 0.5) * spanLat * 1.2,
    ])
    roads.push({
      id: index + 1,
      geometry: {
        type: 'LineString',
        coordinates,
      },
      vitalityScore: config.score,
    })
  })

  return roads
}

const fetchVitalityRoads = async (minLng: number, minLat: number, maxLng: number, maxLat: number): Promise<VitalityRoad[]> => {
  try {
    const response = await fetch(
      `/api/public/vitality/map?minLng=${minLng}&minLat=${minLat}&maxLng=${maxLng}&maxLat=${maxLat}`
    )
    if (!response.ok) {
      throw new Error('API not available')
    }
    const data = await response.json()
    return data.map((item: any) => ({
      id: item.roadId,
      geometry: item.geometry,
      vitalityScore: item.vitalityScore,
    }))
  } catch {
    return generateMockVitalityRoads(minLng, minLat, maxLng, maxLat)
  }
}

const renderVitalityLayer = async () => {
  if (!mapInstance || !vitalityLayerVisible) return

  const bounds = mapInstance.getBounds()
  const southWest = bounds.getSouthWest()
  const northEast = bounds.getNorthEast()

  const roads = await fetchVitalityRoads(
    southWest.lng,
    southWest.lat,
    northEast.lng,
    northEast.lat
  )

  vitalityLayerGroup.clearLayers()

  roads.forEach((road) => {
    const latlngs = road.geometry.coordinates.map((coord: number[]) => [coord[1], coord[0]] as [number, number])
    L.polyline(latlngs, {
      color: getVitalityColor(road.vitalityScore),
      weight: 5,
      opacity: 0.7,
      smoothFactor: 1,
    }).addTo(vitalityLayerGroup)
  })
}

const scheduleVitalityUpdate = () => {
  if (vitalityDebounceTimer) {
    clearTimeout(vitalityDebounceTimer)
  }
  vitalityDebounceTimer = setTimeout(() => {
    renderVitalityLayer()
  }, 500)
}

const toggleVitalityLayer = (visible: boolean) => {
  vitalityLayerVisible = visible
  if (mapInstance) {
    if (visible) {
      vitalityLayerGroup.addTo(mapInstance)
      renderVitalityLayer()
    } else {
      mapInstance.removeLayer(vitalityLayerGroup)
    }
  }
}

defineExpose({
  toggleVitalityLayer,
  vitalityLayerVisible: () => vitalityLayerVisible,
  invalidateMap: () => {
    if (mapInstance) {
      mapInstance.invalidateSize({ pan: false })
    }
  },
})

const attachTileLayer = (map: L.Map) => {
  if (tileProbeTimer) {
    clearTimeout(tileProbeTimer)
    tileProbeTimer = null
  }
  if (currentTileLayer) {
    currentTileLayer.off('tileerror')
    currentTileLayer.off('tileload')
    map.removeLayer(currentTileLayer)
    currentTileLayer = null
  }

  const source = MAP_TILE_SOURCES[tileSourceIndex]
  if (!source) {
    console.warn('[MapContainer] 所有地图瓦片源均不可用')
    return
  }

  tileErrorCount = 0
  tileLoadCount = 0
  tileFallbackTriggered = false

  currentTileLayer = L.tileLayer(source.url, {
    ...source.options,
    updateWhenIdle: true,
    keepBuffer: 6,
    errorTileUrl:
      'data:image/svg+xml,' +
      encodeURIComponent(
        '<svg xmlns="http://www.w3.org/2000/svg" width="256" height="256"><rect fill="#e8ecf0" width="256" height="256"/></svg>'
      ),
  })

  currentTileLayer.on('tileload', () => {
    tileLoadCount += 1
  })

  currentTileLayer.on('tileerror', () => {
    tileErrorCount += 1
    // 连续失败 2 次且尚无成功瓦片时立即切换
    if (!tileFallbackTriggered && tileLoadCount === 0 && tileErrorCount >= 2) {
      switchToNextTileSource(map, source.name)
    }
  })

  // 探测：3 秒内无任何瓦片加载成功则切换下一源（应对 DNS 解析失败）
  tileProbeTimer = setTimeout(() => {
    if (!tileFallbackTriggered && tileLoadCount === 0) {
      switchToNextTileSource(map, source.name)
    }
  }, 3000)

  currentTileLayer.addTo(map)
}

onMounted(() => {
  if (!mapRef.value) return

  mapInstance = L.map(mapRef.value, {
    center: props.center || [39.9042, 116.4074],
    zoom: props.zoom || 13,
    zoomControl: false,
    attributionControl: true,
  })

  attachTileLayer(mapInstance)

  vitalityLayerGroup.addTo(mapInstance)
  markerLayerGroup.addTo(mapInstance)
  shapeLayerGroup.addTo(mapInstance)

  mapInstance.on('click', (e) => {
    emit('map-click', e)
  })

  mapInstance.on('movestart', () => {
    emit('map-movestart')
  })

  mapInstance.on('moveend', () => {
    const c = mapInstance!.getCenter()
    emit('map-moveend', { lat: c.lat, lng: c.lng })
    scheduleVitalityUpdate()
  })

  mapInstance.on('zoomend', () => {
    scheduleVitalityUpdate()
  })

  emit('map-ready', mapInstance)
  renderLayers()

  const invalidate = () => {
    if (mapInstance) {
      mapInstance.invalidateSize({ pan: false })
    }
  }

  if (mapRef.value && typeof ResizeObserver !== 'undefined') {
    resizeObserver = new ResizeObserver(() => {
      invalidate()
    })
    resizeObserver.observe(mapRef.value)
  }

  requestAnimationFrame(() => {
    invalidate()
    applyCenter()
  })

  setTimeout(() => {
    invalidate()
    renderVitalityLayer()
  }, 300)
})

onBeforeUnmount(() => {
  if (resizeObserver) {
    resizeObserver.disconnect()
    resizeObserver = null
  }
  if (tileProbeTimer) {
    clearTimeout(tileProbeTimer)
    tileProbeTimer = null
  }
  if (vitalityDebounceTimer) {
    clearTimeout(vitalityDebounceTimer)
    vitalityDebounceTimer = null
  }
  if (currentTileLayer) {
    currentTileLayer.off('tileerror')
    currentTileLayer.off('tileload')
    currentTileLayer = null
  }
  if (mapInstance) {
    mapInstance.remove()
    mapInstance = null
  }
})

watch(
  () => [props.markers, props.polygons, props.circles, props.polylines],
  () => {
    renderLayers()
  },
  { deep: true }
)

const applyCenter = () => {
  if (!mapInstance || !props.center) return
  const target = props.center
  const zoom = props.zoom ?? mapInstance.getZoom()

  mapInstance.whenReady(() => {
    if (!mapInstance) return
    const el = mapInstance.getContainer()
    if (!el.offsetWidth || !el.offsetHeight) {
      requestAnimationFrame(applyCenter)
      return
    }
    try {
      mapInstance.invalidateSize({ pan: false })
      mapInstance.setView(target, zoom, { animate: false })
    } catch (e) {
      console.warn('[MapContainer] setView skipped:', e)
    }
  })
}

watch(() => props.center, applyCenter)

const renderLayers = () => {
  if (!mapInstance) return

  markerLayerGroup.clearLayers()
  shapeLayerGroup.clearLayers()

  if (props.circles) {
    props.circles.forEach((c) => {
      L.circle([c.lat, c.lng], {
        radius: c.radiusM,
        color: c.color || '#3388ff',
        fillColor: c.fillColor || c.color || '#3388ff',
        fillOpacity: c.fillOpacity ?? 0.12,
        weight: c.weight ?? 2,
      }).addTo(shapeLayerGroup)
    })
  }

  if (props.polygons) {
    props.polygons.forEach((poly) => {
      L.polygon(poly.latlngs, {
        color: poly.color || '#3388ff',
        fillColor: poly.fillColor || poly.color || '#3388ff',
        fillOpacity: 0.12,
        weight: 2,
        smoothFactor: 0,
      }).addTo(shapeLayerGroup)
    })
  }

  if (props.polylines) {
    props.polylines.forEach((line) => {
      L.polyline(line.latlngs, {
        color: line.color || '#ff3388',
        weight: line.weight || 3,
      }).addTo(shapeLayerGroup)
    })
  }

  if (props.markers) {
    props.markers.forEach((m) => {
      let icon: L.Icon | L.DivIcon
      if (m.isCenter) {
        icon = L.divIcon({
          className: 'map-center-marker',
          html: '<div class="center-pin"></div>',
          iconSize: [20, 20],
          iconAnchor: [10, 10],
        })
      } else if (m.color) {
        const size = m.highlighted ? 22 : 14
        const anchor = size / 2
        icon = L.divIcon({
          className: m.highlighted ? 'map-dot-marker is-highlight' : 'map-dot-marker',
          html: `<div class="dot-pin${m.highlighted ? ' highlight' : ''}" style="background:${m.color}"></div>`,
          iconSize: [size, size],
          iconAnchor: [anchor, anchor],
        })
      } else if (m.icon) {
        icon = L.icon({
          iconUrl: m.icon,
          iconSize: [25, 41],
          iconAnchor: [12, 41],
          popupAnchor: [1, -34],
        })
      } else {
        icon = new L.Icon.Default()
      }

      const marker = L.marker([m.lat, m.lng], { icon }).addTo(markerLayerGroup)
      if (m.popup) {
        marker.bindPopup(m.popup)
      }
      marker.on('click', () => {
        emit('marker-click', m)
      })
    })
  }
}
</script>

<style scoped>
.map-container {
  width: 100%;
  height: 100%;
  background: #e8ecf0;
}

.map-container :deep(.leaflet-control-attribution) {
  font-size: 10px;
  background: rgba(255, 255, 255, 0.75);
}

.map-container :deep(.map-dot-marker),
.map-container :deep(.map-center-marker) {
  background: transparent;
  border: none;
}

.map-container :deep(.dot-pin) {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  border: 2px solid #fff;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.25);
}

.map-container :deep(.center-pin) {
  width: 16px;
  height: 16px;
  border-radius: 50%;
  background: #1989fa;
  border: 3px solid #fff;
  box-shadow: 0 2px 8px rgba(25, 137, 250, 0.5);
}

.map-container :deep(.dot-pin.highlight) {
  width: 14px;
  height: 14px;
  border-width: 3px;
  box-shadow:
    0 0 0 3px rgba(25, 137, 250, 0.35),
    0 2px 6px rgba(0, 0, 0, 0.3);
}

.layer-controls {
  position: absolute;
  top: 12px;
  right: 12px;
  z-index: 500;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.layer-toggle {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 12px;
  background: rgba(255, 255, 255, 0.9);
  border: 1px solid rgba(0, 0, 0, 0.1);
  border-radius: 20px;
  font-size: 12px;
  color: #323233;
  cursor: pointer;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  transition:
    background-color 0.2s,
    box-shadow 0.2s;
}

.layer-toggle:hover {
  background: rgba(255, 255, 255, 0.98);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.12);
}

.layer-toggle.active {
  background: #1989fa;
  border-color: #1989fa;
  color: #fff;
}

.toggle-icon {
  font-size: 14px;
}

.toggle-label {
  font-weight: 500;
}
</style>
