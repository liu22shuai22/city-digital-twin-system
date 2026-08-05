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
      <p v-if="vitalityLayerVisible && vitalityLayerHint" class="vitality-layer-hint">
        {{ vitalityLayerHint }}
      </p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount, watch } from 'vue'
import L from 'leaflet'
import { MAP_TILE_SOURCES } from '@/utils/mapTiles'
import { DEFAULT_MAP_CENTER } from '@/constants/mapCenter'
import { wgs84ToGcj02 } from '@/utils/coordTransform'
import { getVitalityMap } from '@/api'

const [defaultGcjLng, defaultGcjLat] = wgs84ToGcj02(DEFAULT_MAP_CENTER.lng, DEFAULT_MAP_CENTER.lat)
const DEFAULT_MAP_VIEW: [number, number] = [defaultGcjLat, defaultGcjLng]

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
const vitalityLayerHint = ref('')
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
let mountInvalidateTimer: ReturnType<typeof setTimeout> | null = null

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

type VitalityFetchResult = {
  roads: VitalityRoad[]
  error?: 'unavailable' | 'empty'
}

const normalizeVitalityScore = (score: number): number => {
  if (score >= 0 && score <= 1) return score * 100
  return Math.min(100, Math.max(0, score))
}

const parseVitalityFeatureCollection = (data: unknown): VitalityRoad[] => {
  if (!data || typeof data !== 'object') return []

  const root = data as Record<string, unknown>
  const features = Array.isArray(root.features)
    ? root.features
    : Array.isArray(data)
      ? (data as unknown[])
      : []

  const roads: VitalityRoad[] = []
  for (const raw of features) {
    if (!raw || typeof raw !== 'object') continue
    const feature = raw as Record<string, unknown>
    const propsObj = (feature.properties ?? feature) as Record<string, unknown>
    const geometry = (feature.geometry ?? propsObj.geometry) as
      | { type?: string; coordinates?: number[][] }
      | string
      | undefined

    let parsedGeometry: { type: string; coordinates: number[][] } | null = null
    if (typeof geometry === 'string') {
      try {
        parsedGeometry = JSON.parse(geometry)
      } catch {
        parsedGeometry = null
      }
    } else if (geometry && typeof geometry === 'object' && Array.isArray(geometry.coordinates)) {
      parsedGeometry = {
        type: geometry.type || 'LineString',
        coordinates: geometry.coordinates,
      }
    }

    if (!parsedGeometry) continue

    const scoreRaw =
      propsObj.vitality_score ?? propsObj.vitalityScore ?? propsObj.score ?? 0
    const idRaw = propsObj.road_id ?? propsObj.roadId ?? propsObj.id ?? roads.length + 1

    roads.push({
      id: Number(idRaw) || roads.length + 1,
      geometry: parsedGeometry,
      vitalityScore: normalizeVitalityScore(Number(scoreRaw) || 0),
    })
  }
  return roads
}

const fetchVitalityRoads = async (
  minLng: number,
  minLat: number,
  maxLng: number,
  maxLat: number
): Promise<VitalityFetchResult> => {
  try {
    const data = await getVitalityMap({ minLng, minLat, maxLng, maxLat })
    const roads = parseVitalityFeatureCollection(data)
    if (roads.length === 0) {
      return { roads: [], error: 'empty' }
    }
    return { roads }
  } catch {
    return { roads: [], error: 'unavailable' }
  }
}

const renderVitalityLayer = async () => {
  if (!mapInstance || !vitalityLayerVisible) return

  const bounds = mapInstance.getBounds()
  const southWest = bounds.getSouthWest()
  const northEast = bounds.getNorthEast()

  const { roads, error } = await fetchVitalityRoads(
    southWest.lng,
    southWest.lat,
    northEast.lng,
    northEast.lat
  )

  vitalityLayerGroup.clearLayers()

  if (error === 'unavailable') {
    vitalityLayerHint.value = '无法加载活力数据，请确认后端已启动'
  } else if (error === 'empty') {
    vitalityLayerHint.value = '当前视野暂无道路活力数据'
  } else {
    vitalityLayerHint.value = ''
  }

  roads.forEach((road) => {
    const latlngs = road.geometry.coordinates.map(
      (coord: number[]) => [coord[1], coord[0]] as [number, number]
    )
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
  if (!visible) {
    vitalityLayerHint.value = ''
  }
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
    center: props.center || DEFAULT_MAP_VIEW,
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

  mountInvalidateTimer = setTimeout(() => {
    mountInvalidateTimer = null
    invalidate()
    renderVitalityLayer()
  }, 300)
})

onBeforeUnmount(() => {
  if (mountInvalidateTimer) {
    clearTimeout(mountInvalidateTimer)
    mountInvalidateTimer = null
  }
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

.vitality-layer-hint {
  margin: 0;
  max-width: 160px;
  padding: 6px 10px;
  background: rgba(255, 255, 255, 0.92);
  border: 1px solid rgba(0, 0, 0, 0.08);
  border-radius: 8px;
  font-size: 11px;
  line-height: 1.4;
  color: #646566;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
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
