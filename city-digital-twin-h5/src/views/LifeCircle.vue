<template>
  <div class="life-circle-page">
    <div class="map-section">
      <LocationBar
        variant="float"
        :title="locationTitle"
        :subtitle="locationSubtitle"
        range-badge="1.17km"
        :stats="facilityStatsLabel"
        :locating="isLocating"
        :analyzing="loading && !isMapDragging"
        :dragging="isMapDragging"
        @relocate="relocate"
      />
      <MapContainer
        ref="mapContainerRef"
        :center="mapCenter"
        :zoom="15"
        :markers="markers"
        :circles="rangeCircles"
        @map-ready="onMapReady"
        @map-movestart="onMapMoveStart"
        @map-moveend="onMapMoveEnd"
        @marker-click="onMarkerClick"
      />
      <div class="map-crosshair" :class="{ dragging: isMapDragging }" aria-hidden="true">
        <span class="crosshair-ring" />
      </div>

      <div class="map-legend">
        <span class="legend-item"><i class="dot center" />查询中心</span>
        <span
          v-for="leg in legendCategories"
          :key="leg.label"
          class="legend-item"
        >
          <i class="dot" :style="{ background: leg.color }" />{{ leg.label }}
        </span>
      </div>

      <div class="category-float">
        <div class="category-scroll">
          <button
            v-for="cat in categories"
            :key="cat.name"
            type="button"
            class="cat-chip"
            :class="{ active: activeTab === cat.name }"
            @click="selectCategory(cat.name)"
          >
            <span class="chip-dot" :style="{ background: cat.color }" />
            <span>{{ cat.label }}</span>
          </button>
        </div>
      </div>
    </div>

    <div
      class="result-panel"
      :class="{ collapsed: panelSnap === 'collapsed', dragging: isDraggingPanel }"
      :style="{ height: panelHeightPx + 'px' }"
    >
      <div
        class="panel-drag"
        @touchstart.passive="onTouchStart"
        @touchmove="onTouchMove"
        @touchend="onTouchEnd"
        @mousedown="onMouseDown"
        @click="onHandleTap"
      >
        <span class="drag-bar" />
        <div class="snap-dots">
          <button
            type="button"
            class="snap-dot"
            :class="{ active: panelSnap === 'collapsed' }"
            @click.stop="onSnapDotClick('collapsed', $event)"
          />
          <button
            type="button"
            class="snap-dot"
            :class="{ active: panelSnap === 'half' }"
            @click.stop="onSnapDotClick('half', $event)"
          />
          <button
            type="button"
            class="snap-dot"
            :class="{ active: panelSnap === 'full' }"
            @click.stop="onSnapDotClick('full', $event)"
          />
        </div>
        <span class="drag-hint-text">拖动调节 · 双击全屏</span>
      </div>

      <div v-show="panelExpanded" class="panel-body">
        <van-loading v-if="loading && !facilities.length" size="20px" vertical class="panel-loading">
          正在加载周边设施…
        </van-loading>

        <template v-else>
          <div class="panel-head">
            <div class="stat-cards">
              <div class="stat-card primary">
                <van-icon name="clock-o" />
                <div>
                  <span class="stat-value">{{ walkMinutes }}</span>
                  <span class="stat-unit">分钟步行圈</span>
                </div>
              </div>
              <div class="stat-card">
                <van-icon name="location-o" />
                <div>
                  <span class="stat-value">{{ facilities.length }}</span>
                  <span class="stat-unit">处设施</span>
                </div>
              </div>
              <button type="button" class="refresh-btn" :disabled="loading" @click="fetchFacilities">
                <van-icon name="replay" :class="{ spinning: loading }" />
              </button>
            </div>

            <div v-if="categoryStats.length && activeTab === 'all'" class="type-tags">
              <span
                v-for="t in categoryStats"
                :key="t.label"
                class="type-tag"
                @click="filterByLabel(t.label)"
              >
                {{ t.label }} {{ t.count }}
              </span>
            </div>
          </div>

          <ExplorationEmptyState
            v-if="!facilities.length && !loading && showEmptyState"
            :category="activeTab"
            :category-label="getCategoryLabel(activeTab)"
            @explore="handleExplore"
            @switch="cycleCategory"
            @hot-search="handleHotSearch"
            @category-change="handleCategoryChange"
            @close="showEmptyState = false"
          />

          <div v-else class="facility-list">
            <div
              v-for="item in sortedFacilities"
              :key="item.id"
              class="facility-item"
              :class="{ active: activeFacilityId === item.id }"
              @click="openFacility(item)"
            >
              <span
                class="facility-icon"
                :style="{ background: categoryColor(item.categoryLabel) }"
              >
                <van-icon :name="categoryIcon(item.categoryLabel)" />
              </span>
              <div class="facility-info">
                <span class="facility-name">{{ item.name }}</span>
                <div class="distance-row">
                  <div class="distance-bar">
                    <div
                      class="distance-fill"
                      :style="{ width: distancePercent(item.distance) + '%' }"
                    />
                  </div>
                  <span class="distance-text">{{ formatDistance(item.distance) }}</span>
                </div>
                <span class="facility-meta">{{ item.categoryLabel }}</span>
              </div>
              <van-icon name="arrow" class="facility-arrow" />
            </div>
          </div>
        </template>
      </div>

      <div v-show="!panelExpanded" class="panel-collapsed" @click="expandPanel">
        <span>{{ walkMinutes }} 分钟圈 · {{ facilities.length }} 处设施</span>
        <span class="expand-hint">上拉展开 · 双击全屏</span>
      </div>
    </div>

    <van-popup v-model:show="showPopup" round position="bottom" :style="{ maxHeight: '45%' }">
      <div class="popup-content" v-if="selectedFacility">
        <div class="popup-handle" />
        <span
          class="popup-type-icon"
          :style="{ background: categoryColor(selectedFacility.categoryLabel) }"
        >
          <van-icon :name="categoryIcon(selectedFacility.categoryLabel)" color="#fff" />
        </span>
        <h3 class="popup-name">{{ selectedFacility.name }}</h3>
        <p class="popup-distance">
          <van-icon name="location-o" />
          距查询中心 {{ formatDistance(selectedFacility.distance) }}
        </p>
        <p v-if="selectedFacility.address" class="popup-address">{{ selectedFacility.address }}</p>
        <div class="popup-actions">
          <van-button round plain type="primary" size="small" @click="setAsQueryCenter(selectedFacility)">
            设为查询中心
          </van-button>
          <van-button round type="primary" size="small" @click="showPopup = false">
            关闭
          </van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import MapContainer, { type MapMarkerItem } from '@/components/MapContainer.vue'
import LocationBar from '@/components/LocationBar.vue'
import { getAroundFacilities } from '@/api'
import { showToast } from 'vant'
import { wgs84ToGcj02, gcj02ToWgs84 } from '@/utils/coordTransform'
import { DEFAULT_MAP_CENTER } from '@/constants/demoLocation'
import {
  FACILITY_CATEGORIES,
  FACILITY_LEGEND,
  LABEL_TO_CATEGORY,
  categoryColor,
  categoryIcon,
} from '@/utils/facilityCategory'
import { useBottomPanel } from '@/composables/useBottomPanel'
import ExplorationEmptyState from '@/components/ExplorationEmptyState.vue'

const QUERY_WALK_M = 1170
const PANEL_STORAGE_KEY = 'life_circle_panel_snap'

const categories = FACILITY_CATEGORIES
const legendCategories = FACILITY_LEGEND
const labelToCategory = LABEL_TO_CATEGORY

const {
  panelSnap,
  panelHeightPx,
  panelExpanded,
  isDraggingPanel,
  expandPanel,
  onTouchStart,
  onTouchMove,
  onTouchEnd,
  onMouseDown,
  onHandleTap,
  onSnapDotClick,
} = useBottomPanel({ initialSnap: 'half', headerPx: 52, storageKey: PANEL_STORAGE_KEY })

const mapContainerRef = ref<InstanceType<typeof MapContainer> | null>(null)

const refreshMapSize = () => {
  nextTick(() => {
    mapContainerRef.value?.invalidateMap?.()
  })
}

watch(panelHeightPx, refreshMapSize)
watch(isDraggingPanel, (dragging, wasDragging) => {
  if (wasDragging && !dragging) refreshMapSize()
})

interface FacilityItem {
  id: number
  name: string
  distance: number
  categoryLabel: string
  address?: string
  lat: number
  lng: number
}

const route = useRoute()

const queryLng = ref(DEFAULT_MAP_CENTER.lng)
const queryLat = ref(DEFAULT_MAP_CENTER.lat)
const [initGcjLng, initGcjLat] = wgs84ToGcj02(DEFAULT_MAP_CENTER.lng, DEFAULT_MAP_CENTER.lat)
const mapCenter = ref<[number, number]>([initGcjLat, initGcjLng])

const locationTitle = ref('15分钟生活圈')
const locationSubtitle = ref('步行圈范围 · 拖动地图改中心')
const isMapDragging = ref(false)
const activeTab = ref('all')
const markers = ref<MapMarkerItem[]>([])
const rangeCircles = ref<
  Array<{ lat: number; lng: number; radiusM: number; color?: string; fillColor?: string }>
>([])
const walkRadius = ref(QUERY_WALK_M)
const facilities = ref<FacilityItem[]>([])
const loading = ref(false)
const activeFacilityId = ref<number | null>(null)

const showPopup = ref(false)
const selectedFacility = ref<FacilityItem | null>(null)
const showEmptyState = ref(true)

const walkMinutes = computed(() => Math.max(1, Math.round(walkRadius.value / 80)))

const isLocating = computed(() => locationTitle.value === '正在定位…')

const facilityStatsLabel = computed(() => {
  const n = facilities.value.length
  return n > 0 ? `${n} 处` : ''
})

const sortedFacilities = computed(() =>
  [...facilities.value].sort((a, b) => a.distance - b.distance)
)

const categoryStats = computed(() => {
  const map = new Map<string, number>()
  for (const f of facilities.value) {
    const label = f.categoryLabel || '其他'
    map.set(label, (map.get(label) || 0) + 1)
  }
  return [...map.entries()]
    .map(([label, count]) => ({ label, count }))
    .sort((a, b) => b.count - a.count)
})

const formatDistance = (m: number) => {
  if (m >= 1000) return `${(m / 1000).toFixed(1)} 公里`
  return `${Math.round(m)} 米`
}

const distancePercent = (m: number) =>
  Math.min(100, Math.round((m / walkRadius.value) * 100))

let mapReady = false
let pendingSync = false
let suppressMoveEnd = false
let moveDebounce: ReturnType<typeof setTimeout> | null = null

const syncMapCenter = () => {
  const [gcjLng, gcjLat] = wgs84ToGcj02(queryLng.value, queryLat.value)
  mapCenter.value = [gcjLat, gcjLng]
}

const setQueryPoint = (
  lng: number,
  lat: number,
  title?: string,
  subtitle?: string,
  syncMap = true,
  keepHighlight = false
) => {
  queryLng.value = lng
  queryLat.value = lat
  if (title) locationTitle.value = title
  if (subtitle) locationSubtitle.value = subtitle
  if (!keepHighlight) activeFacilityId.value = null

  if (syncMap) {
    const apply = () => {
      suppressMoveEnd = true
      syncMapCenter()
      setTimeout(() => {
        suppressMoveEnd = false
      }, 450)
    }
    if (mapReady) nextTick(apply)
    else pendingSync = true
  }

  fetchFacilities()
}

const selectCategory = (name: string) => {
  if (activeTab.value === name) return
  activeTab.value = name
  fetchFacilities()
}

const filterByLabel = (label: string) => {
  const cat = labelToCategory[label]
  if (cat) selectCategory(cat)
}

onMounted(() => {
  const qCat = String(route.query.category ?? '')
  if (qCat && categories.some((c) => c.name === qCat)) {
    activeTab.value = qCat
  }

  const qLng = parseFloat(String(route.query.lng ?? ''))
  const qLat = parseFloat(String(route.query.lat ?? ''))
  if (!Number.isNaN(qLng) && !Number.isNaN(qLat)) {
    const title = (route.query.title as string) || '来自附近'
    setQueryPoint(qLng, qLat, title, radiusSubtitle())
    return
  }
  relocate()
})

onBeforeUnmount(() => {
  if (moveDebounce) clearTimeout(moveDebounce)
})

const radiusSubtitle = () =>
  `步行圈半径约 ${(walkRadius.value / 1000).toFixed(1)} 公里`

const onMapReady = () => {
  mapReady = true
  refreshMapSize()
  if (pendingSync) {
    pendingSync = false
    suppressMoveEnd = true
    syncMapCenter()
    setTimeout(() => {
      suppressMoveEnd = false
    }, 450)
  }
}

const onMapMoveStart = () => {
  isMapDragging.value = true
}

const onMapMoveEnd = (center: { lat: number; lng: number }) => {
  isMapDragging.value = false
  if (suppressMoveEnd) return
  if (moveDebounce) clearTimeout(moveDebounce)
  moveDebounce = setTimeout(() => {
    const [wgsLng, wgsLat] = gcj02ToWgs84(center.lng, center.lat)
    setQueryPoint(wgsLng, wgsLat, '地图选点', radiusSubtitle(), false)
  }, 350)
}

const relocate = () => {
  locationTitle.value = '正在定位…'
  if (!navigator.geolocation) {
    showToast('浏览器不支持定位，请拖动地图选点')
    setQueryPoint(
      queryLng.value,
      queryLat.value,
      '地图选点',
      radiusSubtitle(),
      true
    )
    return
  }
  navigator.geolocation.getCurrentPosition(
    (pos) => {
      setQueryPoint(
        pos.coords.longitude,
        pos.coords.latitude,
        '当前位置',
        `基于 GPS · ${radiusSubtitle()}`
      )
    },
    () => {
      showToast('定位失败，请拖动地图选择位置')
      setQueryPoint(
        queryLng.value,
        queryLat.value,
        '地图选点',
        radiusSubtitle(),
        true
      )
    },
    { enableHighAccuracy: true, timeout: 10000, maximumAge: 0 }
  )
}

const buildMarkers = (
  list: FacilityItem[],
  gcjLat: number,
  gcjLng: number,
  showCenter = true
): MapMarkerItem[] => {
  const facilityMarkers: MapMarkerItem[] = list.map((f) => {
    const [mLng, mLat] = wgs84ToGcj02(f.lng, f.lat)
    return {
      id: f.id,
      lat: mLat,
      lng: mLng,
      name: f.name,
      distance: f.distance,
      categoryLabel: f.categoryLabel,
      color: categoryColor(f.categoryLabel),
      highlighted: f.id === activeFacilityId.value,
      popup: `${f.name}（${f.categoryLabel}）`,
    }
  })
  const result = [...facilityMarkers]
  if (showCenter) {
    result.push({ lat: gcjLat, lng: gcjLng, isCenter: true, popup: '查询中心' })
  }
  return result
}

const refreshMarkers = () => {
  if (!facilities.value.length && !queryLng.value) return
  const [gcjLng, gcjLat] = wgs84ToGcj02(queryLng.value, queryLat.value)
  markers.value = buildMarkers(facilities.value, gcjLat, gcjLng, !isMapDragging.value)
}

watch(activeFacilityId, () => {
  refreshMarkers()
})

const fetchFacilities = async () => {
  loading.value = true
  showEmptyState.value = true
  try {
    const res = (await getAroundFacilities({
      lng: queryLng.value,
      lat: queryLat.value,
      type: activeTab.value === 'all' ? '' : activeTab.value,
    })) as {
      walkRadiusMeters?: number
      facilities?: Array<{
        id: number
        name: string
        lng: number
        lat: number
        distance: number
        categoryLabel: string
        address?: string
      }>
    }

    walkRadius.value = res.walkRadiusMeters || QUERY_WALK_M
    const [gcjLng, gcjLat] = wgs84ToGcj02(queryLng.value, queryLat.value)
    rangeCircles.value = [
      {
        lat: gcjLat,
        lng: gcjLng,
        radiusM: walkRadius.value,
        color: '#1989fa',
        fillColor: '#1989fa',
      },
    ]

    const list = res.facilities || []
    facilities.value = list.map((f) => ({
      id: f.id,
      name: f.name,
      distance: f.distance,
      categoryLabel: f.categoryLabel,
      address: f.address,
      lat: f.lat,
      lng: f.lng,
    }))

    refreshMarkers()
  } catch {
    facilities.value = []
    markers.value = []
    rangeCircles.value = []
    showToast('设施数据加载失败')
  } finally {
    loading.value = false
  }
}

const selectFacility = (item: FacilityItem) => {
  activeFacilityId.value = item.id
  refreshMarkers()
}

const openFacility = (item: FacilityItem) => {
  selectFacility(item)
  selectedFacility.value = item
  showPopup.value = true
}

const setAsQueryCenter = (item: FacilityItem) => {
  showPopup.value = false
  setQueryPoint(
    item.lng,
    item.lat,
    item.name,
    `已设为查询中心 · ${item.categoryLabel} · ${radiusSubtitle()}`,
    true,
    true
  )
  activeFacilityId.value = item.id
  showToast('已更新查询中心并刷新设施')
}

const onMarkerClick = (marker: MapMarkerItem) => {
  if (!marker.name || marker.id == null) return
  const found = facilities.value.find((f) => f.id === marker.id)
  if (found) {
    expandPanel()
    selectFacility(found)
    openFacility(found)
  }
}

// 探索路线处理
const handleExplore = (_route: any[]) => {
  showToast({
    message: '🎲 探索路线已生成，正在规划你的 City Walk！',
    position: 'bottom',
    duration: 2000,
  })
  // 可以在这里添加地图路线绘制逻辑
}

// 循环切换分类
const cycleCategory = () => {
  const categoryCycle = ['all', 'park', 'supermarket', 'school', 'hospital']
  const currentIndex = categoryCycle.indexOf(activeTab.value)
  const nextIndex = (currentIndex + 1) % categoryCycle.length
  selectCategory(categoryCycle[nextIndex])
  showToast({
    message: `已切换到${getCategoryLabel(categoryCycle[nextIndex])}搜索`,
    position: 'bottom',
    duration: 1500,
  })
}

// 处理热门搜索
const handleHotSearch = (keyword: string) => {
  showToast({
    message: `正在搜索「${keyword}」...`,
    position: 'bottom',
    duration: 1500,
  })
}

// 处理分类变更
const handleCategoryChange = (category: string) => {
  selectCategory(category)
  showToast({
    message: `正在搜索附近${getCategoryLabel(category)}...`,
    position: 'bottom',
    duration: 1500,
  })
}

const getCategoryLabel = (key: string): string => {
  if (key === 'all') return '全部设施'
  const cat = categories.find((c) => c.name === key)
  return cat?.label || '设施'
}
</script>

<style scoped>
.life-circle-page {
  height: 100%;
  display: flex;
  flex-direction: column;
  padding-bottom: var(--app-tabbar-reserve);
  background: #eef1f6;
  overflow: hidden;
}

.map-section {
  flex: 1;
  min-height: 140px;
  position: relative;
  overflow: hidden;
}

.map-section :deep(.map-container) {
  position: absolute;
  inset: 0;
  z-index: 1;
}

.map-crosshair {
  position: absolute;
  left: 50%;
  top: 50%;
  width: 28px;
  height: 28px;
  margin: -14px 0 0 -14px;
  z-index: 450;
  pointer-events: none;
  display: flex;
  align-items: center;
  justify-content: center;
}

.crosshair-ring {
  width: 22px;
  height: 22px;
  border: 2px solid #1989fa;
  border-radius: 50%;
  box-shadow: 0 0 0 4px rgba(25, 137, 250, 0.15);
  animation: pulse 2s ease-in-out infinite;
  transition: border-color 0.2s, box-shadow 0.2s;
}

.map-crosshair.dragging .crosshair-ring {
  border-color: #ff976a;
  box-shadow: 0 0 0 4px rgba(255, 151, 106, 0.35);
  animation: pulse-fast 0.8s ease-in-out infinite;
}

@keyframes pulse-fast {
  0%,
  100% {
    transform: scale(1);
  }
  50% {
    transform: scale(1.12);
  }
}

@keyframes pulse {
  0%,
  100% {
    transform: scale(1);
    opacity: 1;
  }
  50% {
    transform: scale(1.08);
    opacity: 0.85;
  }
}

.map-loading {
  position: absolute;
  left: 50%;
  top: 50%;
  transform: translate(-50%, -20px);
  z-index: 465;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 14px;
  background: rgba(0, 0, 0, 0.55);
  color: #fff;
  font-size: 12px;
  border-radius: 20px;
}

.map-legend {
  position: absolute;
  left: 12px;
  bottom: 10px;
  z-index: 455;
  display: flex;
  flex-wrap: wrap;
  gap: 5px 8px;
  max-width: calc(100% - 24px);
  padding: 7px 11px;
  background: rgba(255, 255, 255, 0.94);
  backdrop-filter: blur(8px);
  border-radius: 14px;
  border: 1px solid rgba(255, 255, 255, 0.85);
  font-size: 10px;
  color: #646566;
  box-shadow: 0 2px 14px rgba(15, 40, 90, 0.1);
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 6px;
}

.legend-item .dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  display: inline-block;
}

.legend-item .dot.center {
  background: #1989fa;
  border: 2px solid #fff;
  box-shadow: 0 0 0 1px #1989fa;
}

.legend-item .dot {
  border: 1px solid rgba(255, 255, 255, 0.8);
}

.category-float {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 46px;
  z-index: 458;
  padding: 0 10px;
  pointer-events: none;
}

.category-scroll {
  display: flex;
  gap: 6px;
  overflow-x: auto;
  padding: 4px 2px;
  pointer-events: auto;
  scrollbar-width: none;
}
.category-scroll::-webkit-scrollbar {
  display: none;
}

.cat-chip {
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 7px 12px;
  border: 1px solid rgba(255, 255, 255, 0.8);
  border-radius: 20px;
  font-size: 12px;
  color: #323233;
  background: rgba(255, 255, 255, 0.94);
  backdrop-filter: blur(8px);
  box-shadow: 0 2px 14px rgba(15, 40, 90, 0.1);
}

.cat-chip.active {
  color: #fff;
  background: linear-gradient(90deg, #1989fa, #3aa1ff);
  font-weight: 600;
  box-shadow: 0 2px 12px rgba(25, 137, 250, 0.4);
}

.cat-chip.active .chip-dot {
  border-color: #fff;
}

.chip-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  border: 1.5px solid rgba(0, 0, 0, 0.08);
}

/* Result panel */
.result-panel {
  flex-shrink: 0;
  background: #fff;
  border-radius: 20px 20px 0 0;
  margin-top: -18px;
  box-shadow: 0 -8px 28px rgba(15, 35, 80, 0.12);
  z-index: 470;
  display: flex;
  flex-direction: column;
  transition: height 0.25s cubic-bezier(0.33, 1, 0.68, 1);
  touch-action: none;
}

.result-panel.dragging {
  transition: none;
}

.panel-drag {
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 10px 0 8px;
  cursor: grab;
  user-select: none;
  touch-action: none;
}

.drag-bar {
  width: 40px;
  height: 4px;
  background: #dcdee0;
  border-radius: 2px;
}

.snap-dots {
  display: flex;
  gap: 8px;
  margin-top: 8px;
}

.snap-dot {
  width: 8px;
  height: 8px;
  padding: 0;
  border: none;
  border-radius: 50%;
  background: #ebedf0;
  cursor: pointer;
}

.snap-dot.active {
  background: #1989fa;
  transform: scale(1.25);
}

.drag-hint-text {
  font-size: 10px;
  color: #c8c9cc;
  margin-top: 4px;
}

.panel-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 0 14px 14px;
  -webkit-overflow-scrolling: touch;
}

.panel-collapsed {
  padding: 4px 16px 12px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 13px;
  color: #323233;
  font-weight: 500;
}

.expand-hint {
  font-size: 11px;
  color: #969799;
  font-weight: 400;
}

.panel-loading {
  padding: 24px 0;
}

.stat-cards {
  display: flex;
  align-items: stretch;
  gap: 8px;
  margin-bottom: 10px;
}

.stat-card {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  background: #f7f8fa;
  border-radius: 12px;
  color: #646566;
}

.stat-card.primary {
  background: linear-gradient(135deg, #ecf5ff, #f5faff);
  color: #1989fa;
}

.stat-card .van-icon {
  font-size: 20px;
  flex-shrink: 0;
}

.stat-value {
  display: block;
  font-size: 18px;
  font-weight: 700;
  line-height: 1.2;
  color: #323233;
}

.stat-card.primary .stat-value {
  color: #1989fa;
}

.stat-unit {
  font-size: 11px;
  color: #969799;
}

.refresh-btn {
  width: 44px;
  border: none;
  border-radius: 12px;
  background: #f7f8fa;
  color: #1989fa;
  font-size: 18px;
  flex-shrink: 0;
}

.refresh-btn:disabled {
  opacity: 0.5;
}

.refresh-btn .spinning {
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

.type-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 4px;
}

.type-tag {
  font-size: 11px;
  padding: 3px 8px;
  background: #f2f3f5;
  color: #646566;
  border-radius: 10px;
}

.type-tag:active {
  background: #e8f4ff;
  color: #1989fa;
}

.facility-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.facility-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px;
  background: #fafbfc;
  border-radius: 14px;
  border: 1.5px solid transparent;
  transition: border-color 0.15s, background 0.15s;
}

.facility-item.active {
  border-color: #1989fa;
  background: #f0f8ff;
}

.facility-item:active {
  opacity: 0.92;
}

.facility-icon {
  width: 40px;
  height: 40px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 20px;
  flex-shrink: 0;
}

.facility-info {
  flex: 1;
  min-width: 0;
}

.facility-name {
  font-size: 14px;
  font-weight: 600;
  color: #323233;
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  margin-bottom: 6px;
}

.distance-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
}

.distance-bar {
  flex: 1;
  height: 4px;
  background: #ebedf0;
  border-radius: 2px;
  overflow: hidden;
}

.distance-fill {
  height: 100%;
  background: linear-gradient(90deg, #1989fa, #69b9ff);
  border-radius: 2px;
  min-width: 4px;
}

.distance-text {
  font-size: 11px;
  color: #1989fa;
  font-weight: 500;
  flex-shrink: 0;
  min-width: 42px;
  text-align: right;
}

.facility-meta {
  font-size: 11px;
  color: #969799;
}

.facility-arrow {
  color: #c8c9cc;
  flex-shrink: 0;
}

/* Popup */
.popup-content {
  padding: 4px 20px 28px;
  text-align: center;
}

.popup-handle {
  width: 36px;
  height: 4px;
  background: #dcdee0;
  border-radius: 2px;
  margin: 0 auto 16px;
}

.popup-type-icon {
  width: 52px;
  height: 52px;
  border-radius: 16px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 26px;
}

.popup-name {
  font-size: 18px;
  font-weight: 600;
  color: #323233;
  margin: 14px 0 8px;
}

.popup-distance {
  font-size: 14px;
  color: #646566;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
}

.popup-address {
  font-size: 13px;
  color: #969799;
  margin: 8px 0 16px;
  line-height: 1.5;
}

.popup-actions {
  display: flex;
  justify-content: center;
  gap: 12px;
  flex-wrap: wrap;
}
</style>
