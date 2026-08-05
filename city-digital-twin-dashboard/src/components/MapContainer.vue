<template>
  <div class="map-container" ref="cesiumContainer">
    <div v-if="!mapInitialized" class="map-placeholder">
      <MapLoading />
    </div>

    <div v-show="mapInitialized" class="map-toolbar">
      <button type="button" class="map-tool-btn map-tool-btn--primary" @click="() => flyToDemo()">
        <el-icon><Aim /></el-icon>
        <span>演示区域</span>
      </button>
      <span class="toolbar-divider" />
      
      <label class="map-toggle">
        <input v-model="showBuildings" type="checkbox" @change="onBuildingsToggle" />
        <span>3D建筑</span>
      </label>
      <label class="map-toggle">
        <input v-model="showRoads" type="checkbox" @change="onRoadsToggle" />
        <span>道路活力</span>
      </label>
      <label class="map-toggle">
        <input v-model="showStreetPhotos" type="checkbox" @change="onStreetPhotosToggle" />
        <span>市民街拍</span>
      </label>
      <label class="map-toggle">
        <input v-model="showHotspots" type="checkbox" @change="onHotspotsToggle" />
        <span>问题预警</span>
      </label>
      
      <span class="toolbar-divider" />
      <button
        v-for="t in mapTools"
        :key="t.id"
        type="button"
        class="map-tool-btn"
        :class="{ active: activeMapTool === t.id }"
        @click="activeMapTool = t.id"
      >
        <el-icon><component :is="t.icon" /></el-icon>
        <span>{{ t.label }}</span>
      </button>
    </div>

    <div v-if="simulationMode && mapInitialized" class="sim-hint">
      推演模式：在地图上点击应用「{{ simulationMode.toolLabel }}」
      <button type="button" class="sim-hint__cancel" @click="cancelSimulationMode">取消</button>
    </div>

    <div
      v-if="selectedFeature && mapInitialized"
      class="info-window"
      :style="{ left: infoWindowPos.x + 'px', top: infoWindowPos.y + 'px' }"
    >
      <div class="info-header">
        <span>{{ getInfoWindowTitle() }}</span>
        <el-icon @click="closeInfoWindow"><Close /></el-icon>
      </div>
      
      <div class="info-content" v-if="selectedFeature.type === 'building'">
        <p><span>名称:</span> {{ selectedFeature.properties.name || '未知' }}</p>
        <p><span>类型:</span> {{ selectedFeature.properties.buildingType || selectedFeature.properties.type || '—' }}</p>
        <p><span>高度:</span> {{ selectedFeature.properties.height || 0 }} m</p>
      </div>
      
      <div class="info-content" v-else-if="selectedFeature.type === 'road'">
        <p><span>道路:</span> {{ selectedFeature.properties.name || '未知' }}</p>
        <p><span>活力:</span> <span class="highlight">{{ selectedFeature.properties.vitality ?? '—' }}</span></p>
      </div>
      
      <div class="info-content" v-else-if="selectedFeature.type === 'photo'">
        <div v-if="selectedPhotoImageUrl" class="photo-preview">
          <img :src="selectedPhotoImageUrl" alt="街拍照片" />
        </div>
        <p><span>舒适度:</span> <span class="highlight">{{ selectedPhotoComfortScore }}</span> 分</p>
        <p><span>绿视率:</span> {{ formatRatioPercent(selectedFeature.properties.greenRatio) }}</p>
        <p><span>开敞度:</span> {{ formatRatioPercent(selectedFeature.properties.openness) }}</p>
        <p><span>围合度:</span> {{ formatRatioPercent(selectedFeature.properties.enclosure) }}</p>
        <p class="evaluation"><span>评价:</span> {{ selectedPhotoEvaluation }}</p>
      </div>
      
      <div class="info-content" v-else-if="selectedFeature.type === 'hotspot'">
        <p><span>区域:</span> {{ selectedHotspotCommunity }}</p>
        <p><span>等级:</span> 
          <span :class="`severity ${selectedHotspotSeverity}`">
            {{ selectedHotspotSeverity === 'critical' ? '急需治理' : '待治理' }}
          </span>
        </p>
        <p><span>照片数:</span> {{ selectedHotspotPhotoCount }} 张</p>
        <p><span>平均舒适度:</span> <span class="highlight">{{ selectedHotspotAvgComfort }}</span> 分</p>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { Aim, Close, Rank, View, TrendCharts } from '@element-plus/icons-vue'
import MapLoading from './MapLoading.vue'
import { getStreetPhotosNearby, getHotspotAlerts } from '@/api/admin'
import { DEMO_CENTER } from '@/constants/demoLocation'
import type { MapBounds, StreetPhotoItem } from '@/api/types'
import { rectangleToBounds } from '@/utils/mapData'

export interface SimulationModeState {
  toolId: string
  toolLabel: string
  actionType: string
  scenarioId: number
}

const emit = defineEmits<{
  boundsChange: [bounds: MapBounds]
  simulationPick: [payload: { lng: number; lat: number; mode: SimulationModeState }]
  ready: []
}>()

const mapTools = [
  { id: 'measure', label: '测量', icon: Rank },
  { id: 'viewshed', label: '可视域', icon: View },
  { id: 'skyline', label: '天际线', icon: TrendCharts },
]

const activeMapTool = ref<string | null>(null)
const mapInitialized = ref(false)
const showBuildings = ref(false)
const showRoads = ref(true)
const showStreetPhotos = ref(false)
const showHotspots = ref(false)
const cesiumContainer = ref<HTMLElement | null>(null)

let CesiumMod: typeof import('cesium') | null = null
let viewer: import('cesium').Viewer | null = null
let buildingTileset: import('cesium').Cesium3DTileset | null = null
let roadMvtLayer: import('cesium').ImageryLayer | null = null
let streetPhotoEntities: import('cesium').EntityCollection | null = null
let hotspotDataSource: import('cesium').GeoJsonDataSource | null = null
let moveTimer: number | null = null
let metricsTimer: number | null = null
let fetchSeq = 0
let lastBoundsKey = ''

const simulationMode = ref<SimulationModeState | null>(null)
const selectedFeature = ref<{ type: string; properties: Record<string, unknown> } | null>(null)
const infoWindowPos = ref({ x: 0, y: 0 })

const propString = (value: unknown, fallback = '—'): string =>
  typeof value === 'string' ? value : value != null ? String(value) : fallback

const propNumber = (value: unknown, fallback = 0): number => {
  if (typeof value === 'number' && !Number.isNaN(value)) return value
  const parsed = parseFloat(String(value))
  return Number.isNaN(parsed) ? fallback : parsed
}

const formatRatioPercent = (value: unknown): string => `${(propNumber(value) * 100).toFixed(1)}%`

const selectedPhotoImageUrl = computed(() => {
  if (selectedFeature.value?.type !== 'photo') return ''
  const url = selectedFeature.value.properties.imageUrl
  return typeof url === 'string' ? url : ''
})

const selectedPhotoComfortScore = computed(() => {
  if (selectedFeature.value?.type !== 'photo') return '—'
  return propNumber(selectedFeature.value.properties.comfortScore).toFixed(1)
})

const selectedPhotoEvaluation = computed(() => {
  if (selectedFeature.value?.type !== 'photo') return '—'
  return propString(selectedFeature.value.properties.evaluation)
})

const selectedHotspotCommunity = computed(() => {
  if (selectedFeature.value?.type !== 'hotspot') return '—'
  return propString(selectedFeature.value.properties.communityName)
})

const selectedHotspotSeverity = computed(() => {
  if (selectedFeature.value?.type !== 'hotspot') return 'warning'
  const severity = selectedFeature.value.properties.severity
  return severity === 'critical' ? 'critical' : 'warning'
})

const selectedHotspotPhotoCount = computed(() => {
  if (selectedFeature.value?.type !== 'hotspot') return 0
  return Math.round(propNumber(selectedFeature.value.properties.photoCount))
})

const selectedHotspotAvgComfort = computed(() => {
  if (selectedFeature.value?.type !== 'hotspot') return '—'
  return propNumber(selectedFeature.value.properties.avgComfortScore).toFixed(1)
})

async function getCesium() {
  if (!CesiumMod) {
    CesiumMod = await import('cesium')
  }
  return CesiumMod
}

onMounted(() => {
  requestAnimationFrame(() => {
    initMap()
  })
})

onBeforeUnmount(() => {
  if (moveTimer) clearTimeout(moveTimer)
  if (metricsTimer) clearTimeout(metricsTimer)
  if (viewer) {
    viewer.destroy()
    viewer = null
  }
})

const initMap = async () => {
  if (!cesiumContainer.value) return

  try {
    const Cesium = await getCesium()
    const ionToken = import.meta.env.VITE_CESIUM_ION_TOKEN as string | undefined
    if (ionToken?.trim()) {
      Cesium.Ion.defaultAccessToken = ionToken.trim()
    }

    const terrainProvider = new Cesium.EllipsoidTerrainProvider()

    viewer = new Cesium.Viewer(cesiumContainer.value, {
      terrainProvider,
      animation: false,
      baseLayerPicker: false,
      fullscreenButton: false,
      geocoder: false,
      homeButton: false,
      infoBox: false,
      sceneModePicker: false,
      selectionIndicator: false,
      timeline: false,
      navigationHelpButton: false,
      navigationInstructionsInitiallyVisible: false,
      requestRenderMode: true,
      maximumRenderTimeChange: Infinity,
      targetFrameRate: 30,
      useDefaultRenderLoop: true,
    })

    viewer.scene.globe.enableLighting = false
    viewer.scene.fog.enabled = false
    viewer.scene.globe.baseColor = Cesium.Color.fromCssColorString('#0b0f19')

    viewer.imageryLayers.removeAll()
    viewer.imageryLayers.addImageryProvider(
      new Cesium.UrlTemplateImageryProvider({
        url: 'https://basemaps.cartocdn.com/dark_all/{z}/{x}/{y}.png',
        credit: 'CartoDB',
      })
    )

    hotspotDataSource = new Cesium.GeoJsonDataSource('hotspots')
    viewer.dataSources.add(hotspotDataSource)

    // 预加载道路 MVT 图层 (初始显示)
    roadMvtLayer = viewer.imageryLayers.addImageryProvider(
      new Cesium.UrlTemplateImageryProvider({
        url: `${import.meta.env.VITE_API_BASE_URL}/admin/roads/tiles/{z}/{x}/{y}.mvt`,
        maximumLevel: 19,
        credit: 'CityDT Roads'
      })
    )
    roadMvtLayer.show = true

    // 道路图层着色
    // 注意：Cesium 的 ImageryLayer 不支持像 VectorTile 那样直接在前端通过 properties 着色。
    // 在生产方案中，通常由后端渲染 MVT 的样式（Mapnik/MapboxGL）或前端使用特定的 VectorTileProvider。
    // 此处我们先实现加载，样式由后端控制或预留前端着色接口。
    
    // 预加载建筑 3D Tiles (初始隐藏)
    try {
      buildingTileset = await Cesium.Cesium3DTileset.fromUrl(
        `${import.meta.env.VITE_API_BASE_URL}/tilesets/buildings/tileset.json`,
        {
          skipLevelOfDetail: true,
          baseScreenSpaceError: 1024,
          skipScreenSpaceErrorFactor: 16,
          skipLevels: 1,
          immediatelyLoadDesiredLevelOfDetail: false,
          loadSiblings: false,
          cullWithChildrenBounds: true
        }
      )
      viewer.scene.primitives.add(buildingTileset)
      buildingTileset.show = false
    } catch (e) {
      console.warn('3D Tiles loading failed, possibly no tileset found yet.', e)
    }
    
    streetPhotoEntities = new Cesium.EntityCollection()

    viewer.camera.moveEnd.addEventListener(onCameraMoveEnd)

    const handler = new Cesium.ScreenSpaceEventHandler(viewer.scene.canvas)
    handler.setInputAction((click: { position: import('cesium').Cartesian2 }) => {
      if (!viewer) return
      if (simulationMode.value) {
        const ray = viewer.camera.getPickRay(click.position)
        if (!ray) return
        const cartesian = viewer.scene.globe.pick(ray, viewer.scene)
        if (!cartesian) return
        const cartographic = Cesium.Cartographic.fromCartesian(cartesian)
        emit('simulationPick', {
          lng: Cesium.Math.toDegrees(cartographic.longitude),
          lat: Cesium.Math.toDegrees(cartographic.latitude),
          mode: simulationMode.value,
        })
        cancelSimulationMode()
        return
      }

      const pickedObject = viewer.scene.pick(click.position)
      if (Cesium.defined(pickedObject) && pickedObject.id) {
        const entity = pickedObject.id
        const properties = entity.properties
          ? (entity.properties.getValue(viewer.clock.currentTime) as Record<string, unknown>)
          : {}
        
        let type = 'building'
        if (properties.vitality !== undefined || properties.roadType !== undefined) {
          type = 'road'
        } else if (properties.photoId !== undefined) {
          type = 'photo'
        } else if (properties.severity !== undefined) {
          type = 'hotspot'
        }
        
        selectedFeature.value = { type, properties }
        infoWindowPos.value = { x: click.position.x + 12, y: click.position.y - 12 }
      } else {
        selectedFeature.value = null
      }
      viewer.scene.requestRender()
    }, Cesium.ScreenSpaceEventType.LEFT_CLICK)

    mapInitialized.value = true
    flyToDemo(false)
    emit('ready')
  } catch (e) {
    console.error('Cesium init failed', e)
  }
}

const boundsKey = (b: MapBounds) =>
  `${b.minLng.toFixed(3)},${b.minLat.toFixed(3)},${b.maxLng.toFixed(3)},${b.maxLat.toFixed(3)}`

const scheduleMetricsEmit = (bounds: MapBounds) => {
  if (metricsTimer) clearTimeout(metricsTimer)
  metricsTimer = window.setTimeout(() => {
    emit('boundsChange', bounds)
  }, 600)
}

const onCameraMoveEnd = () => {
  if (moveTimer) clearTimeout(moveTimer)
  moveTimer = window.setTimeout(fetchDataInView, 900)
}

const getViewBounds = (): MapBounds | null => {
  if (!viewer || !CesiumMod) return null
  const Cesium = CesiumMod
  const rectangle = viewer.camera.computeViewRectangle(
    viewer.scene.globe.ellipsoid,
    new Cesium.Rectangle()
  )
  if (!rectangle) return null
  return rectangleToBounds({
    west: Cesium.Math.toDegrees(rectangle.west),
    south: Cesium.Math.toDegrees(rectangle.south),
    east: Cesium.Math.toDegrees(rectangle.east),
    north: Cesium.Math.toDegrees(rectangle.north),
  })
}

const fetchDataInView = async () => {
  if (!viewer) return
  const bounds = getViewBounds()
  if (!bounds) return

  const key = boundsKey(bounds)
  if (key === lastBoundsKey) return
  lastBoundsKey = key

  scheduleMetricsEmit(bounds)

  const seq = ++fetchSeq
  try {
    if (showStreetPhotos.value) {
      const photosRes = await getStreetPhotosNearby(bounds)
      if (seq !== fetchSeq) return
      updateStreetPhotos(photosRes)
    } else if (streetPhotoEntities) {
      streetPhotoEntities.removeAll()
    }

    viewer?.scene.requestRender()
  } catch (e) {
    console.error('Failed to fetch map data', e)
  }
}

const onBuildingsToggle = () => {
  if (buildingTileset) {
    buildingTileset.show = showBuildings.value
  }
}

const onStreetPhotosToggle = () => {
  if (showStreetPhotos.value) {
    lastBoundsKey = ''
    fetchDataInView()
  } else if (streetPhotoEntities && viewer) {
    const currentViewer = viewer
    streetPhotoEntities.values.forEach((entity) => {
      currentViewer.entities.remove(entity)
    })
    streetPhotoEntities.removeAll()
  }
}

const onHotspotsToggle = async () => {
  if (!CesiumMod || !viewer) return
  
  if (showHotspots.value) {
    try {
      const hotspotsRes = await getHotspotAlerts()
      await updateHotspots(hotspotsRes)
    } catch (e) {
      console.error('Failed to fetch hotspots', e)
    }
  } else if (hotspotDataSource) {
    hotspotDataSource.entities.removeAll()
  }
}

const onRoadsToggle = () => {
  if (roadMvtLayer) {
    roadMvtLayer.show = showRoads.value
  }
}

const styleHotspots = (ds: import('cesium').GeoJsonDataSource) => {
  if (!CesiumMod) return
  const entities = ds.entities.values
  for (let i = 0; i < entities.length; i++) {
    const entity = entities[i]
    if (!entity.polygon) continue
    const severity = (entity.properties?.severity?.getValue() as string) || 'warning'
    
    const color = severity === 'critical' 
      ? CesiumMod.Color.fromCssColorString('rgba(244, 67, 54, 0.5)')
      : CesiumMod.Color.fromCssColorString('rgba(255, 193, 7, 0.4)')
    
    entity.polygon.material = new CesiumMod.ColorMaterialProperty(color)
    entity.polygon.outline = new CesiumMod.ConstantProperty(true)
    entity.polygon.outlineColor = new CesiumMod.ConstantProperty(
      severity === 'critical'
        ? CesiumMod.Color.fromCssColorString('#ff5252')
        : CesiumMod.Color.fromCssColorString('#ffc107')
    )
    entity.polygon.outlineWidth = new CesiumMod.ConstantProperty(2)
  }
}

const updateHotspots = async (geoJson: object) => {
  if (!hotspotDataSource) return
  hotspotDataSource.entities.removeAll()
  const ds = await hotspotDataSource.load(geoJson, { clampToGround: true })
  styleHotspots(ds)
}

const updateStreetPhotos = (photos: StreetPhotoItem[]) => {
  if (!viewer || !CesiumMod) return
  
  if (streetPhotoEntities) {
    streetPhotoEntities.values.forEach(entity => {
      viewer!.entities.remove(entity)
    })
    streetPhotoEntities.removeAll()
  }
  
  streetPhotoEntities = new CesiumMod.EntityCollection()
  
  for (const photo of photos) {
    const Cesium = CesiumMod
    const color = getComfortColor(photo.comfortScore)
    
    const entity = new Cesium.Entity({
      position: Cesium.Cartesian3.fromDegrees(photo.lng, photo.lat),
      point: {
        pixelSize: 16,
        color: color,
        outlineColor: Cesium.Color.WHITE,
        outlineWidth: 2,
        disableDepthTestDistance: Number.POSITIVE_INFINITY,
      },
      properties: {
        photoId: photo.id,
        imageUrl: photo.imageUrl,
        comfortScore: photo.comfortScore,
        greenRatio: photo.greenRatio,
        openness: photo.openness,
        enclosure: photo.enclosure,
        evaluation: photo.evaluation,
      }
    })
    
    streetPhotoEntities.add(entity)
    viewer.entities.add(entity)
  }
}

const getComfortColor = (score: number): import('cesium').Color => {
  const Cesium = CesiumMod!
  if (score >= 70) {
    return Cesium.Color.fromCssColorString('#4caf50')
  } else if (score >= 50) {
    return Cesium.Color.fromCssColorString('#ffeb3b')
  } else if (score >= 30) {
    return Cesium.Color.fromCssColorString('#ff9800')
  }
  return Cesium.Color.fromCssColorString('#f44336')
}

const flyToDemo = (animate = true) => {
  if (!viewer || !CesiumMod) return
  const Cesium = CesiumMod
  const dest = Cesium.Cartesian3.fromDegrees(DEMO_CENTER.lng, DEMO_CENTER.lat, 3200)
  const orientation = {
    heading: 0,
    pitch: Cesium.Math.toRadians(-48),
    roll: 0,
  }
  lastBoundsKey = ''
  if (animate) {
    viewer.camera.flyTo({
      destination: dest,
      orientation,
      duration: 1,
      complete: () => fetchDataInView(),
    })
  } else {
    viewer.camera.setView({ destination: dest, orientation })
    setTimeout(() => fetchDataInView(), 200)
  }
}

const closeInfoWindow = () => {
  selectedFeature.value = null
}

const getInfoWindowTitle = () => {
  if (!selectedFeature.value) return ''
  switch (selectedFeature.value.type) {
    case 'building': return '建筑信息'
    case 'road': return '道路信息'
    case 'photo': return '市民街拍'
    case 'hotspot': return '问题预警'
    default: return '信息'
  }
}

const highlightFeature = () => {}

const startSimulationMode = (mode: SimulationModeState) => {
  simulationMode.value = mode
  selectedFeature.value = null
}

const cancelSimulationMode = () => {
  simulationMode.value = null
}

defineExpose({
  highlightFeature,
  startSimulationMode,
  cancelSimulationMode,
  refreshMapData: () => {
    lastBoundsKey = ''
    fetchDataInView()
  },
  getViewBounds,
})
</script>

<style scoped>
.map-container {
  width: 100%;
  height: 100%;
  position: relative;
  background: #040810;
}

.map-placeholder {
  position: absolute;
  inset: 0;
  z-index: 2;
}

.map-toolbar {
  position: absolute;
  top: 16px;
  left: 50%;
  transform: translateX(-50%);
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 16px;
  background: rgba(10, 18, 30, 0.9);
  border: 1px solid rgba(0, 180, 255, 0.2);
  border-radius: 12px;
  backdrop-filter: blur(10px);
  z-index: 10;
}

.map-tool-btn {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 14px;
  background: transparent;
  border: 1px solid rgba(0, 180, 255, 0.3);
  border-radius: 8px;
  color: rgba(255, 255, 255, 0.8);
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s;
}

.map-tool-btn:hover {
  background: rgba(0, 180, 255, 0.15);
  border-color: rgba(0, 180, 255, 0.5);
}

.map-tool-btn--primary {
  background: linear-gradient(135deg, rgba(0, 180, 255, 0.3), rgba(0, 120, 200, 0.3));
  border-color: rgba(0, 180, 255, 0.5);
  color: #fff;
}

.map-tool-btn.active {
  background: rgba(0, 180, 255, 0.3);
  border-color: rgba(0, 180, 255, 0.7);
  color: #fff;
}

.toolbar-divider {
  width: 1px;
  height: 24px;
  background: rgba(255, 255, 255, 0.15);
}

.map-toggle {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 12px;
  cursor: pointer;
  color: rgba(255, 255, 255, 0.7);
  font-size: 13px;
  border-radius: 6px;
  transition: all 0.2s;
}

.map-toggle:hover {
  background: rgba(255, 255, 255, 0.05);
}

.map-toggle input[type="checkbox"] {
  width: 14px;
  height: 14px;
  cursor: pointer;
  accent-color: #00b4ff;
}

.sim-hint {
  position: absolute;
  bottom: 120px;
  left: 50%;
  transform: translateX(-50%);
  padding: 12px 20px;
  background: rgba(255, 152, 0, 0.9);
  border-radius: 8px;
  color: #fff;
  font-size: 14px;
  z-index: 10;
  display: flex;
  align-items: center;
  gap: 12px;
}

.sim-hint__cancel {
  padding: 4px 10px;
  background: rgba(255, 255, 255, 0.2);
  border: none;
  border-radius: 4px;
  color: #fff;
  font-size: 12px;
  cursor: pointer;
}

.sim-hint__cancel:hover {
  background: rgba(255, 255, 255, 0.3);
}

.info-window {
  position: absolute;
  min-width: 240px;
  max-width: 300px;
  background: rgba(10, 20, 35, 0.95);
  border: 1px solid rgba(0, 180, 255, 0.3);
  border-radius: 12px;
  backdrop-filter: blur(10px);
  z-index: 100;
  overflow: hidden;
}

.info-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 14px;
  background: rgba(0, 180, 255, 0.15);
  border-bottom: 1px solid rgba(0, 180, 255, 0.2);
  font-weight: 500;
  color: #fff;
}

.info-header .el-icon {
  cursor: pointer;
  padding: 2px;
  opacity: 0.7;
}

.info-header .el-icon:hover {
  opacity: 1;
}

.info-content {
  padding: 14px;
  color: rgba(255, 255, 255, 0.9);
  font-size: 13px;
}

.info-content p {
  margin: 6px 0;
  display: flex;
  gap: 8px;
}

.info-content p span:first-child {
  color: rgba(255, 255, 255, 0.5);
  min-width: 50px;
}

.info-content .highlight {
  color: #00d4ff;
  font-weight: 600;
}

.info-content .evaluation {
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
}

.info-content .severity {
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 500;
}

.info-content .severity.critical {
  background: rgba(244, 67, 54, 0.2);
  color: #ff5252;
}

.info-content .severity.warning {
  background: rgba(255, 193, 7, 0.2);
  color: #ffc107;
}

.photo-preview {
  margin-bottom: 12px;
  border-radius: 8px;
  overflow: hidden;
  max-height: 150px;
}

.photo-preview img {
  width: 100%;
  height: auto;
  display: block;
}
</style>
