<template>
  <div class="home-page">
    <div class="map-section" :class="{ 'panel-full': panelSnap === 'full' }">
      <LocationBar
        variant="float"
        :title="locationTitle"
        :subtitle="locationSubtitle"
        range-badge="500m"
        :stats="mapStatsLabel"
        :locating="isLocating"
        :analyzing="loading && !isMapDragging"
        :dragging="isMapDragging"
        @relocate="relocate"
      />
      <MapContainer
        ref="mapContainerRef"
        :center="mapCenter"
        :zoom="16"
        :markers="mapMarkers"
        :circles="queryCircles"
        @map-ready="onMapReady"
        @map-movestart="onMapMoveStart"
        @map-moveend="onMapMoveEnd"
        @marker-click="onMarkerClick"
      />
      <div class="map-crosshair" :class="{ dragging: isMapDragging }" aria-hidden="true">
        <span class="crosshair-v" />
        <span class="crosshair-h" />
        <span class="crosshair-ring" />
      </div>

      <transition name="coach-slide">
        <div v-if="showMapCoach" class="map-coach" @click="dismissCoach">
          <span class="coach-icon"><van-icon name="guide-o" /></span>
          <span class="coach-text">拖动地图选点，上拉查看活力分析</span>
          <van-icon name="cross" class="coach-close" />
        </div>
      </transition>

      <div v-if="mapFacilities.length" class="category-float">
        <div class="category-scroll">
          <button
            v-for="cat in facilityCategories"
            :key="cat.name"
            type="button"
            class="cat-chip"
            :class="{ active: activeCategory === cat.name }"
            @click="activeCategory = cat.name"
          >
            <span class="chip-dot" :style="{ background: cat.color }" />
            <span>{{ cat.label }}</span>
            <span v-if="cat.name !== 'all' && categoryCount(cat.name)" class="chip-count">
              {{ categoryCount(cat.name) }}
            </span>
          </button>
        </div>
      </div>

    </div>

    <div
      class="result-panel"
      :class="{
        collapsed: panelSnap === 'collapsed',
        dragging: isDraggingPanel,
      }"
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
        <div class="snap-dots" aria-label="面板高度">
          <button
            type="button"
            class="snap-dot"
            :class="{ active: panelSnap === 'collapsed' }"
            aria-label="收起"
            @click.stop="onSnapDotClick('collapsed', $event)"
          />
          <button
            type="button"
            class="snap-dot"
            :class="{ active: panelSnap === 'half' }"
            aria-label="半屏"
            @click.stop="onSnapDotClick('half', $event)"
          />
          <button
            type="button"
            class="snap-dot"
            :class="{ active: panelSnap === 'full' }"
            aria-label="全屏"
            @click.stop="onSnapDotClick('full', $event)"
          />
        </div>
        <span class="drag-hint-text">拖动调节 · 双击全屏</span>
      </div>

      <div v-show="panelExpanded" class="panel-body">
        <van-loading v-if="loading && !hasContent" size="20px" vertical class="panel-loading">
          正在分析周边活力…
        </van-loading>

        <template v-else-if="!hasVitalityData && facilityCount === 0">
          <div class="empty-block">
            <van-empty image="search" description="本位置暂无分析数据">
              <p class="empty-tip">
                以地图中心为圆心 500 米内暂无街景采样，无法计算活力分与绿视率。
                <template v-if="nearestDistanceText">{{ nearestDistanceText }}</template>
              </p>
              <van-button
                v-if="canJumpNearestSample"
                round
                type="primary"
                block
                @click="goNearestSample"
              >
                前往最近有数据的区域
              </van-button>
            </van-empty>
          </div>
        </template>

        <template v-else>
          <div
            v-if="loading && vitalityScore != null"
            class="hero-skeleton"
          >
            <van-skeleton title :row="3" />
          </div>

          <div
            v-else-if="hasVitalityData && vitalityScore != null"
            class="hero-block"
            :class="scoreLevelClass"
          >
            <div class="score-gauge">
              <svg viewBox="0 0 100 100" class="gauge-svg" aria-hidden="true">
                <circle class="gauge-track" cx="50" cy="50" r="42" />
                <circle
                  class="gauge-progress"
                  cx="50"
                  cy="50"
                  r="42"
                  :style="{ strokeDashoffset: gaugeOffset }"
                />
              </svg>
              <div class="gauge-center">
                <span class="gauge-num">{{ displayScore }}</span>
                <span class="gauge-label">活力分</span>
              </div>
            </div>
            <div class="hero-side">
              <span class="level-pill">{{ scoreLevelText }}</span>
              <p v-if="greenLabel" class="green-line">
                <van-icon name="flower-o" />
                {{ greenLabel }}
              </p>
              <div v-if="greenPercent != null" class="green-bar">
                <div class="green-fill" :style="{ width: greenPercent + '%' }" />
              </div>
              <p v-if="overallSuggestion" class="hero-quote">{{ overallSuggestion }}</p>
            </div>
          </div>

          <p v-else class="no-vitality-tip">
            <van-icon name="info-o" />
            500 米内暂无街景采样，无法计算活力分
          </p>

          <div v-if="insightItems.length" class="insight-grid">
            <div v-for="item in insightItems" :key="item.key" class="insight-card">
              <span class="insight-icon" :style="{ background: item.color }">
                <van-icon :name="item.icon" color="#fff" />
              </span>
              <span class="insight-title">{{ item.title }}</span>
              <span class="insight-text">{{ item.text }}</span>
            </div>
          </div>

          <div class="meta-row">
            <span v-if="streetSampleCount > 0" class="meta-pill">
              <van-icon name="photograph" />
              {{ streetSampleCount }} 处街景
            </span>
            <span v-if="facilityCount > 0" class="meta-pill">
              <van-icon name="shop-o" />
              {{ facilityCount }} 处设施
            </span>
          </div>

          <div class="action-bar">
            <button type="button" class="action-btn" @click="goLifeCircle">
              <van-icon name="clock-o" />
              生活圈
            </button>
            <button type="button" class="action-btn" @click="goFeedbackHere">
              <van-icon name="edit" />
              提建议
            </button>
            <button
              type="button"
              class="action-btn primary"
              :disabled="loading"
              @click="refreshAnalysis"
            >
              <van-icon name="replay" :class="{ spinning: loading }" />
              刷新
            </button>
          </div>

          <div class="section-head">
            <h3 class="list-title">附近舒适街道</h3>
            <span v-if="comfortStreets.length" class="list-count">
              {{ comfortStreets.length }} 条
            </span>
          </div>

          <div v-if="comfortStreets.length" class="comfort-streets-scroll">
            <div
              v-for="street in comfortStreets"
              :key="street.id"
              class="comfort-street-card"
              @click="navigateToStreet(street)"
            >
              <div class="street-score">
                <span class="score-value">{{ street.vitalityScore }}</span>
                <span class="score-label">活力分</span>
              </div>
              <div class="street-info">
                <h4 class="street-name">{{ street.name }}</h4>
                <div class="street-green-bar">
                  <span class="green-label">绿视率</span>
                  <div class="green-track">
                    <div
                      class="green-fill"
                      :style="{ width: street.greenViewRate + '%' }"
                    />
                  </div>
                  <span class="green-value">{{ street.greenViewRate }}%</span>
                </div>
                <p class="street-evaluation">{{ getStreetEvaluation(street.vitalityScore) }}</p>
              </div>
              <van-icon name="arrow" class="street-arrow" />
            </div>
          </div>

          <div class="section-head">
            <h3 class="list-title">附近设施</h3>
            <button
              v-if="filteredFacilityList.length > displayLimit && !showAllFacilities"
              type="button"
              class="more-link"
              @click="showAllFacilities = true"
            >
              展开 {{ filteredFacilityList.length }} 处
            </button>
            <button
              v-else-if="filteredFacilityList.length > displayLimit"
              type="button"
              class="more-link"
              @click="goLifeCircle"
            >
              生活圈查看
              <van-icon name="arrow" />
            </button>
            <span v-else-if="filteredFacilityList.length" class="list-count">
              {{ filteredFacilityList.length }} 处
            </span>
          </div>

          <van-empty
            v-if="filteredFacilityList.length === 0 && mapFacilities.length > 0"
            image="default"
            :description="`暂无${activeCategoryLabel}类设施`"
          >
            <van-button round type="primary" size="small" plain @click="activeCategory = 'all'">
              查看全部
            </van-button>
          </van-empty>

          <van-empty
            v-else-if="filteredFacilityList.length === 0"
            image="default"
            description="500 米内暂无设施"
          >
            <van-button round type="primary" size="small" plain @click="goLifeCircle">
              查看 15 分钟生活圈
            </van-button>
          </van-empty>

          <div v-else class="facility-list">
            <div
              v-for="item in displayedFacilities"
              :key="item.id"
              class="facility-item"
              :class="{ active: activeFacilityId === item.id, 'photo-item': (item as PhotoCardItem).isPhoto }"
              @click="openItem(item)"
            >
              <template v-if="(item as PhotoCardItem).isPhoto">
                <div class="photo-thumb">
                  <img
                    :src="resolveMediaUrl((item as PhotoCardItem).imageUrl)"
                    alt="街拍照片"
                    class="thumb-img"
                  />
                  <span
                    class="comfort-badge"
                    :style="{ background: getComfortColor((item as PhotoCardItem).comfortScore || 0) }"
                  >
                    {{ (item as PhotoCardItem).comfortScore }}分
                  </span>
                </div>
                <div class="facility-info">
                  <span class="facility-name">{{ (item as PhotoCardItem).address || '市民街拍' }}</span>
                  <p class="photo-evaluation">{{ (item as PhotoCardItem).evaluation || '暂无评价' }}</p>
                  <div class="distance-row">
                    <div class="distance-bar">
                      <div
                        class="distance-fill"
                        :style="{
                          width: distancePercent(item as HomeFacility) + '%',
                          background: '#1989fa',
                        }"
                      />
                    </div>
                    <span class="distance-text">{{ item.distance }}</span>
                  </div>
                </div>
                <van-icon name="arrow" class="facility-arrow" />
              </template>
              <template v-else>
                <span
                  class="facility-icon"
                  :style="{ background: categoryColor(item.category) }"
                >
                  <van-icon :name="categoryIcon(item.category)" color="#fff" />
                </span>
                <div class="facility-info">
                  <span class="facility-name">{{ item.name }}</span>
                  <div class="distance-row">
                    <div class="distance-bar">
                      <div
                        class="distance-fill"
                        :style="{
                          width: distancePercent(item) + '%',
                          background: categoryColor(item.category),
                        }"
                      />
                    </div>
                    <span class="distance-text">{{ item.distance }}</span>
                  </div>
                  <span class="facility-meta">{{ item.category }}</span>
                </div>
                <van-icon name="arrow" class="facility-arrow" />
              </template>
            </div>
          </div>
        </template>
      </div>

      <div v-show="!panelExpanded" class="panel-collapsed" @click="expandPanel">
        <template v-if="hasVitalityData && vitalityScore != null">
          <span class="collapsed-score">{{ displayScore }}</span>
          <span class="collapsed-desc">
            {{ scoreLevelText }}
            <template v-if="greenLabel"> · {{ greenLabel }}</template>
            <template v-if="topStreets.length"> · {{ topStreets.length }} 处设施</template>
          </span>
        </template>
        <template v-else-if="topStreets.length">
          <span>{{ topStreets.length }} 处附近设施</span>
        </template>
        <template v-else>
          <span>周边分析结果</span>
        </template>
        <span class="expand-hint">上拉展开 · 双击全屏</span>
      </div>
    </div>

    <van-popup v-model:show="showFacilityPopup" round position="bottom" :style="{ maxHeight: '48%' }">
      <div v-if="selectedFacility" class="popup-content">
        <div class="popup-handle" />
        <span
          class="popup-type-icon"
          :style="{ background: categoryColor(selectedFacility.category) }"
        >
          <van-icon :name="categoryIcon(selectedFacility.category)" color="#fff" />
        </span>
        <h3 class="popup-name">{{ selectedFacility.name }}</h3>
        <p class="popup-meta">
          <van-tag plain type="primary" size="medium">{{ selectedFacility.category }}</van-tag>
          <span v-if="selectedFacility.distance">{{ selectedFacility.distance }}</span>
        </p>
        <p v-if="selectedFacility.address" class="popup-address">
          <van-icon name="location-o" />
          {{ selectedFacility.address }}
        </p>
        <p v-else-if="hasVitalityData" class="popup-tip">
          基于 500 米范围街景与 POI 数据分析
        </p>
        <div class="popup-actions">
          <van-button round plain type="primary" size="small" @click="goLifeCircle">
            15 分钟生活圈
          </van-button>
          <van-button round plain type="primary" size="small" @click="goFeedbackHere">
            在此提建议
          </van-button>
          <van-button round type="primary" size="small" @click="showFacilityPopup = false">
            关闭
          </van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import MapContainer, { type MapMarkerItem } from '@/components/MapContainer.vue'
import LocationBar from '@/components/LocationBar.vue'
import { getAroundVitality, getAroundFacilities, getStreetPhotosNearby } from '@/api'
import { showToast } from 'vant'
import { wgs84ToGcj02, gcj02ToWgs84 } from '@/utils/coordTransform'
import { DEFAULT_MAP_CENTER } from '@/constants/demoLocation'
import { resolveMediaUrl } from '@/utils/mediaUrl'
import {
  categoryColor,
  categoryIcon,
  distanceBucketPercent,
  FACILITY_CATEGORIES,
  formatFacilityDistanceM,
  matchesCategoryFilter,
} from '@/utils/facilityCategory'
import { useBottomPanel } from '@/composables/useBottomPanel'
import { useLocation } from '@/composables/useLocationStore'

const QUERY_RADIUS_M = 500
const GAUGE_CIRCUMFERENCE = 2 * Math.PI * 42
const COACH_KEY = 'home_map_coach_seen'
const PANEL_STORAGE_KEY = 'home_panel_snap'
const DISPLAY_LIMIT = 5

const facilityCategories = FACILITY_CATEGORIES

const { setLocation } = useLocation()

interface MapFacility {
  id: number
  name: string
  lng: number
  lat: number
  distance: number
  categoryLabel: string
  address?: string
}

interface HomeFacility {
  id: number
  name: string
  category: string
  distance: string
  distanceM?: number
  lat?: number
  lng?: number
  address?: string
}

interface StreetPhoto {
  id: number
  lng: number
  lat: number
  imageUrl: string
  comfortScore: number
  evaluation?: string
  address?: string
  distanceM?: number
}

interface ComfortStreet {
  id: number
  name: string
  vitalityScore: number
  greenViewRate: number
  lng: number
  lat: number
  distanceM: number
}

const router = useRouter()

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
const queryLng = ref(DEFAULT_MAP_CENTER.lng)
const queryLat = ref(DEFAULT_MAP_CENTER.lat)
const [initGcjLng, initGcjLat] = wgs84ToGcj02(DEFAULT_MAP_CENTER.lng, DEFAULT_MAP_CENTER.lat)
const mapCenter = ref<[number, number]>([initGcjLat, initGcjLng])

const locationTitle = ref('正在定位…')
const locationSubtitle = ref('分析范围 · 拖动地图选点')
const hasVitalityData = ref(false)
const vitalityScore = ref<number | null>(null)
const greenLabel = ref('')
const greenViewDesc = ref('')
const popularityDesc = ref('')
const overallSuggestion = ref('')
const streetSampleCount = ref(0)
const facilityCount = ref(0)
const nearestDistanceText = ref('')
const nearestSampleLng = ref<number | null>(null)
const nearestSampleLat = ref<number | null>(null)
const topStreets = ref<HomeFacility[]>([])
const mapFacilities = ref<MapFacility[]>([])
const streetPhotos = ref<StreetPhoto[]>([])
const comfortStreets = ref<ComfortStreet[]>([])
const loading = ref(false)
const mapMarkers = ref<MapMarkerItem[]>([])
const queryCircles = ref<
  Array<{ lat: number; lng: number; radiusM: number; color?: string; fillColor?: string }>
>([])
const isMapDragging = ref(false)
const showMapCoach = ref(false)
const activeFacilityId = ref<number | null>(null)
const showFacilityPopup = ref(false)
const selectedFacility = ref<HomeFacility | null>(null)
const activeCategory = ref('all')
const showAllFacilities = ref(false)
const displayScore = ref(0)



let mapReady = false
let fetchSeq = 0
let scoreAnimFrame = 0
let pendingRelocate = false
let suppressMoveEnd = false
let moveDebounce: ReturnType<typeof setTimeout> | null = null

const hasContent = computed(
  () => hasVitalityData.value || facilityCount.value > 0 || topStreets.value.length > 0
)

const displayLimit = DISPLAY_LIMIT

const activeCategoryLabel = computed(
  () => facilityCategories.find((c) => c.name === activeCategory.value)?.label || ''
)

const filteredMapFacilities = computed(() =>
  mapFacilities.value.filter((f) =>
    matchesCategoryFilter(f.categoryLabel, activeCategory.value)
  )
)

const isLocating = computed(() => locationTitle.value === '正在定位…')

const canJumpNearestSample = computed(
  () =>
    nearestSampleLng.value != null &&
    nearestSampleLat.value != null &&
    !hasVitalityData.value
)

const mapStatsLabel = computed(() => {
  const total = mapFacilities.value.length
  if (!total) return ''
  const n = filteredMapFacilities.value.length
  return `${n}/${total} 处`
})

interface PhotoCardItem {
  id: number
  name: string
  category: string
  distance: string
  distanceM?: number
  lat?: number
  lng?: number
  address?: string
  imageUrl?: string
  comfortScore?: number
  evaluation?: string
  isPhoto: boolean
}

const getComfortColor = (score: number): string => {
  if (score >= 70) return '#07c160'
  if (score >= 50) return '#ffd666'
  if (score >= 30) return '#ff976a'
  return '#ee0a24'
}

const getStreetEvaluation = (score: number): string => {
  if (score >= 80) return '绿树成荫，走着特别舒服'
  if (score >= 60) return '绿化不错，散步挺惬意'
  if (score >= 40) return '还行，但还有改善空间'
  return '绿化较少，希望多种点树'
}

const highComfortPhotos = computed(() => {
  return streetPhotos.value
    .filter((p) => p.comfortScore > 70)
    .map((p) => ({
      id: p.id,
      name: '市民街拍',
      category: '街拍',
      distance: formatFacilityDistanceM(p.distanceM ?? 0),
      distanceM: p.distanceM,
      lat: p.lat,
      lng: p.lng,
      address: p.address,
      imageUrl: p.imageUrl,
      comfortScore: p.comfortScore,
      evaluation: p.evaluation,
      isPhoto: true,
    }))
    .sort((a, b) => (a.distanceM ?? 0) - (b.distanceM ?? 0))
})

const mergedFacilityList = computed((): (HomeFacility | PhotoCardItem)[] => {
  const fromMap = filteredMapFacilities.value
    .map((f) => ({
      id: f.id,
      name: f.name,
      category: f.categoryLabel,
      distance: formatFacilityDistanceM(f.distance),
      distanceM: f.distance,
      lat: f.lat,
      lng: f.lng,
      address: f.address,
      isPhoto: false,
    }))
    .sort((a, b) => (a.distanceM ?? 0) - (b.distanceM ?? 0))

  const photos = highComfortPhotos.value

  const merged: (HomeFacility | PhotoCardItem)[] = []
  let photoIndex = 0
  let facilityIndex = 0

  while (photoIndex < photos.length || facilityIndex < fromMap.length) {
    if (photoIndex < photos.length && facilityIndex < fromMap.length) {
      const photoDist = photos[photoIndex].distanceM ?? 0
      const facilityDist = fromMap[facilityIndex].distanceM ?? 0
      if (photoDist <= facilityDist) {
        merged.push(photos[photoIndex++])
      } else {
        merged.push(fromMap[facilityIndex++])
      }
    } else if (photoIndex < photos.length) {
      merged.push(photos[photoIndex++])
    } else {
      merged.push(fromMap[facilityIndex++])
    }
  }

  if (merged.length) return merged

  return topStreets.value
    .filter((f) => matchesCategoryFilter(f.category, activeCategory.value))
    .map((f) => ({ ...enrichFacility(f), isPhoto: false }))
})

const filteredFacilityList = computed(() => mergedFacilityList.value)

const displayedFacilities = computed(() => {
  const list = filteredFacilityList.value
  return showAllFacilities.value ? list : list.slice(0, DISPLAY_LIMIT)
})

const categoryCount = (tab: string) =>
  mapFacilities.value.filter((f) => matchesCategoryFilter(f.categoryLabel, tab)).length

const greenPercent = computed(() => {
  const m = greenLabel.value.match(/([\d.]+)\s*%/)
  return m ? Math.min(100, Math.round(parseFloat(m[1]))) : null
})

const gaugeOffset = computed(() => {
  const s = displayScore.value
  return GAUGE_CIRCUMFERENCE * (1 - Math.min(100, Math.max(0, s)) / 100)
})

const animateScore = (target: number) => {
  cancelAnimationFrame(scoreAnimFrame)
  const from = displayScore.value
  const duration = 520
  const t0 = performance.now()
  const step = (now: number) => {
    const p = Math.min(1, (now - t0) / duration)
    const ease = 1 - Math.pow(1 - p, 3)
    displayScore.value = Math.round(from + (target - from) * ease)
    if (p < 1) scoreAnimFrame = requestAnimationFrame(step)
  }
  scoreAnimFrame = requestAnimationFrame(step)
}

const scoreLevelText = computed(() => {
  const s = vitalityScore.value
  if (s == null) return ''
  if (s >= 70) return '活力较高'
  if (s >= 45) return '活力适中'
  return '活力偏低'
})

const scoreLevelClass = computed(() => {
  const s = vitalityScore.value
  if (s == null) return ''
  if (s >= 70) return 'level-high'
  if (s >= 45) return 'level-mid'
  return 'level-low'
})

const insightItems = computed(() => {
  const items: { key: string; title: string; text: string; icon: string; color: string }[] = []
  if (greenViewDesc.value) {
    items.push({
      key: 'green',
      title: '绿荫',
      text: greenViewDesc.value,
      icon: 'flower-o',
      color: '#07c160',
    })
  }
  if (popularityDesc.value) {
    items.push({
      key: 'pop',
      title: '人气',
      text: popularityDesc.value,
      icon: 'friends-o',
      color: '#1989fa',
    })
  }
  if (overallSuggestion.value && !hasVitalityData.value) {
    items.push({
      key: 'tip',
      title: '建议',
      text: overallSuggestion.value,
      icon: 'bulb-o',
      color: '#ff976a',
    })
  }
  return items
})

const enrichFacility = (f: HomeFacility): HomeFacility => {
  const full = mapFacilities.value.find((m) => m.name === f.name)
  if (!full) return f
  return {
    ...f,
    id: full.id,
    distanceM: full.distance,
    lat: full.lat,
    lng: full.lng,
    address: full.address,
    category: full.categoryLabel || f.category,
  }
}

const distancePercent = (item: HomeFacility) => {
  if (item.distanceM != null) {
    return Math.min(100, Math.round((item.distanceM / QUERY_RADIUS_M) * 100))
  }
  return distanceBucketPercent(item.distance, QUERY_RADIUS_M)
}

const buildMapMarkers = (gcjLat: number, gcjLng: number): MapMarkerItem[] => {
  const list: MapMarkerItem[] = filteredMapFacilities.value.map((f) => {
    const [mLng, mLat] = wgs84ToGcj02(f.lng, f.lat)
    return {
      id: f.id,
      lat: mLat,
      lng: mLng,
      name: f.name,
      color: categoryColor(f.categoryLabel),
      highlighted: f.id === activeFacilityId.value,
      popup: `${f.name}（${f.categoryLabel}）`,
      isPhoto: false,
    }
  })

  streetPhotos.value.forEach((photo) => {
    const [photoLng, photoLat] = wgs84ToGcj02(photo.lng, photo.lat)
    list.push({
      id: `photo-${photo.id}`,
      lat: photoLat,
      lng: photoLng,
      name: '市民街拍',
      color: getComfortColor(photo.comfortScore),
      popup: `<div style="padding:4px;"><div style="font-weight:600;color:#323233;">舒适度：${photo.comfortScore}分</div><div style="font-size:12px;color:#646566;margin-top:4px;">${photo.evaluation || '暂无评价'}</div></div>`,
      isPhoto: true,
      icon: 'camera',
    })
  })

  if (!isMapDragging.value) {
    list.push({ lat: gcjLat, lng: gcjLng, isCenter: true, popup: '分析中心' })
  }
  return list
}

const syncMapCenter = () => {
  const [gcjLng, gcjLat] = wgs84ToGcj02(queryLng.value, queryLat.value)
  mapCenter.value = [gcjLat, gcjLng]
}

const updateMapOverlays = () => {
  const [gcjLng, gcjLat] = wgs84ToGcj02(queryLng.value, queryLat.value)
  queryCircles.value = [
    {
      lat: gcjLat,
      lng: gcjLng,
      radiusM: QUERY_RADIUS_M,
      color: '#1989fa',
      fillColor: '#1989fa',
    },
  ]
  mapMarkers.value = buildMapMarkers(gcjLat, gcjLng)
}

watch(activeFacilityId, () => updateMapOverlays())
watch(activeCategory, () => {
  activeFacilityId.value = null
  showAllFacilities.value = false
  updateMapOverlays()
})

const setQueryPoint = (
  lng: number,
  lat: number,
  title: string,
  subtitle?: string,
  syncMap = true
) => {
  queryLng.value = lng
  queryLat.value = lat
  locationTitle.value = title
  locationSubtitle.value = subtitle ?? '分析范围 · 拖动地图可改位置'
  
  // 更新位置 store，供 AI 助手使用
  setLocation(lng, lat, title !== '正在定位…' && title !== '地图选点' ? title : undefined)
  
  activeFacilityId.value = null
  activeCategory.value = 'all'
  showAllFacilities.value = false
  updateMapOverlays()
  fetchData(lng, lat)

  if (!syncMap) return

  const applyView = () => {
    suppressMoveEnd = true
    syncMapCenter()
    setTimeout(() => {
      suppressMoveEnd = false
    }, 450)
  }

  if (mapReady) nextTick(applyView)
  else pendingRelocate = true
}

const dismissCoach = () => {
  showMapCoach.value = false
  try {
    localStorage.setItem(COACH_KEY, '1')
  } catch {
    /* ignore */
  }
}

const refreshAnalysis = () => {
  fetchData(queryLng.value, queryLat.value)
}

const openFacility = (item: HomeFacility) => {
  const enriched = enrichFacility(item)
  activeFacilityId.value = enriched.id
  selectedFacility.value = enriched
  showFacilityPopup.value = true
  updateMapOverlays()
}

const openItem = (item: HomeFacility | PhotoCardItem) => {
  if ((item as PhotoCardItem).isPhoto) {
    const photoItem = item as PhotoCardItem
    if (photoItem.lat != null && photoItem.lng != null) {
      const [gcjLng, gcjLat] = wgs84ToGcj02(photoItem.lng, photoItem.lat)
      mapCenter.value = [gcjLat, gcjLng]
      activeFacilityId.value = null
      updateMapOverlays()
      showToast('已定位到街拍位置')
    }
  } else {
    openFacility(item as HomeFacility)
  }
}

const onMarkerClick = (marker: MapMarkerItem) => {
  const id = typeof marker.id === 'number' ? marker.id : parseInt(String(marker.id), 10)
  if (!id || Number.isNaN(id)) return
  const found =
    filteredMapFacilities.value.find((f) => f.id === id) ||
    mapFacilities.value.find((f) => f.id === id)
  if (!found) return
  const listItem = mergedFacilityList.value.find((f) => f.id === found.id) || {
    id: found.id,
    name: found.name,
    category: found.categoryLabel,
    distance: formatFacilityDistanceM(found.distance),
    distanceM: found.distance,
    lat: found.lat,
    lng: found.lng,
    address: found.address,
  }
  openFacility(listItem)
}

const navigationQuery = () => ({
  lng: String(queryLng.value),
  lat: String(queryLat.value),
  title: locationTitle.value,
})

const goLifeCircle = () => {
  const q: Record<string, string> = { ...navigationQuery() }
  if (activeCategory.value !== 'all') q.category = activeCategory.value
  router.push({ path: '/life-circle', query: q })
}

const goFeedbackHere = () => {
  showFacilityPopup.value = false
  router.push({ path: '/feedback', query: navigationQuery() })
}

onMounted(() => {
  try {
    showMapCoach.value = !localStorage.getItem(COACH_KEY)
  } catch {
    showMapCoach.value = true
  }
  relocate()
})

onBeforeUnmount(() => {
  if (moveDebounce) clearTimeout(moveDebounce)
  cancelAnimationFrame(scoreAnimFrame)
})

const onMapReady = () => {
  mapReady = true
  updateMapOverlays()
  refreshMapSize()
  if (pendingRelocate) {
    pendingRelocate = false
    suppressMoveEnd = true
    syncMapCenter()
    setTimeout(() => {
      suppressMoveEnd = false
    }, 450)
  }
}

const onMapMoveStart = () => {
  isMapDragging.value = true
  updateMapOverlays()
  if (showMapCoach.value) dismissCoach()
}

const onMapMoveEnd = (center: { lat: number; lng: number }) => {
  isMapDragging.value = false
  if (suppressMoveEnd) return
  if (moveDebounce) clearTimeout(moveDebounce)
  moveDebounce = setTimeout(() => {
    const [wgsLng, wgsLat] = gcj02ToWgs84(center.lng, center.lat)
    setQueryPoint(wgsLng, wgsLat, '地图选点', undefined, false)
  }, 350)
}

const goNearestSample = () => {
  const lng = nearestSampleLng.value
  const lat = nearestSampleLat.value
  if (lng == null || lat == null) {
    showToast('暂无可用街景数据')
    return
  }
  setQueryPoint(lng, lat, '最近数据区', '以最近街景采样为中心 · 500 米')
  showToast('已移至最近有数据的区域')
}

const navigateToStreet = (street: ComfortStreet) => {
  const [gcjLng, gcjLat] = wgs84ToGcj02(street.lng, street.lat)
  mapCenter.value = [gcjLat, gcjLng]
  showToast(`已定位到${street.name}`)
}

const relocate = () => {
  locationTitle.value = '正在定位…'
  if (!navigator.geolocation) {
    showToast('浏览器不支持定位，请拖动地图选点')
    setQueryPoint(
      queryLng.value,
      queryLat.value,
      '地图选点',
      '分析范围 · 拖动地图可改位置',
      true
    )
    return
  }
  navigator.geolocation.getCurrentPosition(
    (position) => {
      setQueryPoint(
        position.coords.longitude,
        position.coords.latitude,
        '当前位置',
        '基于 GPS · 500 米范围'
      )
    },
    () => {
      showToast('定位失败，请拖动地图选择分析位置')
      setQueryPoint(
        queryLng.value,
        queryLat.value,
        '地图选点',
        '分析范围 · 拖动地图可改位置',
        true
      )
    },
    { enableHighAccuracy: true, timeout: 10000, maximumAge: 0 }
  )
}

interface VitalityAroundRes {
  hasVitalityData?: boolean
  vitalityScore?: number | null
  greenViewLabel?: string
  greenViewDescription?: string
  popularityDescription?: string
  nearbyFacilities?: Array<{ name: string; category: string; distance: string }>
  comfortStreets?: ComfortStreet[]
  overallSuggestion?: string
  streetSampleCount?: number
  facilityCount?: number
  nearestSampleDistanceM?: number
  nearestSampleLng?: number | null
  nearestSampleLat?: number | null
}

const applyVitalityData = (res: VitalityAroundRes) => {
  hasVitalityData.value = res.hasVitalityData === true
  const score = res.vitalityScore ?? null
  vitalityScore.value = score
  if (score != null) animateScore(score)
  else displayScore.value = 0
  greenLabel.value = res.greenViewLabel || ''
  greenViewDesc.value = res.greenViewDescription || ''
  popularityDesc.value = res.popularityDescription || ''
  overallSuggestion.value = res.overallSuggestion || ''
  streetSampleCount.value = res.streetSampleCount ?? 0
  facilityCount.value = res.facilityCount ?? 0

  nearestSampleLng.value = res.nearestSampleLng ?? null
  nearestSampleLat.value = res.nearestSampleLat ?? null

  if (res.nearestSampleDistanceM != null && res.nearestSampleDistanceM > 0) {
    const km = res.nearestSampleDistanceM >= 1000
    const text = km
      ? `${(res.nearestSampleDistanceM / 1000).toFixed(1)} 公里`
      : `${Math.round(res.nearestSampleDistanceM)} 米`
    nearestDistanceText.value = `距最近街景采样约 ${text}。`
  } else {
    nearestDistanceText.value = ''
  }

  // 使用后端返回的舒适街道
  comfortStreets.value = res.comfortStreets || []
  topStreets.value = (res.comfortStreets || []).map((street) => ({
    id: street.id,
    name: street.name,
    category: 'street',
    distance: `${Math.round(street.distanceM)}m`,
    distanceM: street.distanceM,
    lat: street.lat,
    lng: street.lng,
  }))
}

const fetchData = async (lng: number, lat: number) => {
  const seq = ++fetchSeq
  loading.value = true
  try {
    const [vitRes] = await Promise.all([
      getAroundVitality({ lng, lat }) as Promise<VitalityAroundRes>,
      fetchMapFacilities(lng, lat, seq),
      fetchStreetPhotos(lng, lat, seq),
    ])
    if (seq !== fetchSeq) return
    applyVitalityData(vitRes)
    updateMapOverlays()
  } catch {
    if (seq !== fetchSeq) return
    hasVitalityData.value = false
    vitalityScore.value = null
    greenViewDesc.value = ''
    popularityDesc.value = ''
    overallSuggestion.value = ''
    topStreets.value = []
    mapFacilities.value = []
    streetPhotos.value = []
    facilityCount.value = 0
    streetSampleCount.value = 0
    nearestDistanceText.value = ''
    nearestSampleLng.value = null
    nearestSampleLat.value = null
    showToast('数据获取失败，请确认后端已启动')
  } finally {
    if (seq === fetchSeq) loading.value = false
  }
}

const fetchStreetPhotos = async (lng: number, lat: number, seq: number) => {
  try {
    const radiusDeg = QUERY_RADIUS_M / 111000
    const bounds = {
      minLng: lng - radiusDeg,
      maxLng: lng + radiusDeg,
      minLat: lat - radiusDeg,
      maxLat: lat + radiusDeg,
    }
    const res = (await getStreetPhotosNearby(bounds)) as {
      photos?: Array<{
        id: number
        lng: number
        lat: number
        imageUrl: string
        comfortScore: number
        evaluation?: string
        address?: string
        distanceM?: number
      }>
    }
    if (seq !== fetchSeq) return
    const photos = (res.photos || []).map((p) => ({
      ...p,
      distanceM: p.distanceM || Math.round(Math.sqrt(Math.pow(p.lng - lng, 2) + Math.pow(p.lat - lat, 2)) * 111000),
    }))
    streetPhotos.value = photos
    updateMapOverlays()
  } catch {
    if (seq !== fetchSeq) return
    streetPhotos.value = []
    updateMapOverlays()
  }
}

const fetchMapFacilities = async (lng: number, lat: number, seq: number) => {
  try {
    const res = (await getAroundFacilities({ lng, lat, type: '' })) as {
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
    if (seq !== fetchSeq) return
    mapFacilities.value = (res.facilities || [])
      .filter((f) => f.distance <= QUERY_RADIUS_M)
      .sort((a, b) => a.distance - b.distance)
      .slice(0, 24)
    updateMapOverlays()
  } catch {
    if (seq !== fetchSeq) return
    mapFacilities.value = []
    updateMapOverlays()
  }
}
</script>

<style scoped>
.home-page {
  height: 100%;
  display: flex;
  flex-direction: column;
  padding-bottom: var(--app-tabbar-reserve);
  background: #e8ecf2;
  overflow: hidden;
}

.map-section {
  flex: 1;
  min-height: 140px;
  position: relative;
  overflow: hidden;
  transition: opacity 0.2s;
}

.map-section :deep(.map-container) {
  position: absolute;
  inset: 0;
  z-index: 1;
}

.map-section.panel-full {
  opacity: 0.92;
}

.map-crosshair {
  position: absolute;
  left: 50%;
  top: 50%;
  width: 32px;
  height: 32px;
  margin: -16px 0 0 -16px;
  z-index: 450;
  pointer-events: none;
}

.crosshair-ring {
  position: absolute;
  inset: 5px;
  border: 2px solid #1989fa;
  border-radius: 50%;
  box-shadow: 0 0 0 4px rgba(25, 137, 250, 0.12);
  animation: pulse 2s ease-in-out infinite;
}

.crosshair-v,
.crosshair-h {
  position: absolute;
  background: #1989fa;
  border-radius: 1px;
}

.crosshair-v {
  left: 50%;
  top: 0;
  width: 2px;
  height: 100%;
  margin-left: -1px;
  opacity: 0.5;
}

.crosshair-h {
  top: 50%;
  left: 0;
  height: 2px;
  width: 100%;
  margin-top: -1px;
  opacity: 0.5;
}

.map-crosshair.dragging .crosshair-ring {
  border-color: #ff976a;
  box-shadow: 0 0 0 5px rgba(255, 151, 106, 0.3);
  animation: pulse-fast 0.7s ease-in-out infinite;
}

.map-crosshair.dragging .crosshair-v,
.map-crosshair.dragging .crosshair-h {
  background: #ff976a;
}

@keyframes pulse {
  50% {
    transform: scale(1.06);
    opacity: 0.88;
  }
}

@keyframes pulse-fast {
  50% {
    transform: scale(1.1);
  }
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.25s;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

.map-coach {
  position: absolute;
  left: 12px;
  right: 12px;
  top: calc(max(8px, env(safe-area-inset-top, 0px)) + 62px);
  z-index: 465;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 9px 12px;
  background: rgba(255, 255, 255, 0.94);
  backdrop-filter: blur(10px);
  color: #646566;
  font-size: 12px;
  line-height: 1.35;
  border-radius: 14px;
  border: 1px solid rgba(25, 137, 250, 0.12);
  box-shadow: 0 4px 16px rgba(15, 40, 90, 0.08);
}

.coach-icon {
  width: 28px;
  height: 28px;
  border-radius: 8px;
  background: #ecf5ff;
  color: #1989fa;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 15px;
  flex-shrink: 0;
}

.coach-text {
  flex: 1;
  min-width: 0;
}

.coach-close {
  font-size: 14px;
  color: #c8c9cc;
  flex-shrink: 0;
}

.coach-slide-enter-active,
.coach-slide-leave-active {
  transition:
    opacity 0.28s ease,
    transform 0.28s ease;
}

.coach-slide-enter-from,
.coach-slide-leave-to {
  opacity: 0;
  transform: translateY(-6px);
}

/* Panel */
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

.result-panel.collapsed .panel-body {
  display: none;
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

.panel-drag:active {
  cursor: grabbing;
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
  transition: background 0.2s, transform 0.2s;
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

.category-float {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 8px;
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
}

.chip-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  border: 1.5px solid rgba(0, 0, 0, 0.08);
}

.cat-chip.active .chip-dot {
  border-color: #fff;
}

.chip-count {
  font-size: 10px;
  opacity: 0.85;
  min-width: 14px;
  text-align: center;
}

.hero-skeleton {
  padding: 12px;
  margin-bottom: 12px;
  background: #f7f8fa;
  border-radius: 16px;
}

.panel-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 0 16px 16px;
  -webkit-overflow-scrolling: touch;
}

.panel-collapsed {
  padding: 2px 16px 14px;
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: #323233;
  cursor: pointer;
}

.collapsed-score {
  font-size: 22px;
  font-weight: 800;
  color: #1989fa;
  line-height: 1;
}

.collapsed-desc {
  flex: 1;
  min-width: 0;
  color: #646566;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.expand-hint {
  font-size: 11px;
  color: #969799;
  flex-shrink: 0;
}

.panel-loading,
.empty-block {
  padding: 24px 0;
}

.empty-tip {
  font-size: 13px;
  color: #969799;
  line-height: 1.55;
  margin: 0 0 14px;
  text-align: center;
}

.hero-block {
  display: flex;
  gap: 14px;
  padding: 14px;
  margin-bottom: 12px;
  border-radius: 16px;
  background: linear-gradient(135deg, #ecf5ff 0%, #f8fbff 100%);
}

.hero-block.level-high {
  background: linear-gradient(135deg, #e8f8ef 0%, #f4fcf7 100%);
}

.hero-block.level-mid {
  background: linear-gradient(135deg, #fff7e8 0%, #fffcf5 100%);
}

.hero-block.level-low {
  background: linear-gradient(135deg, #f2f3f5 0%, #fafafa 100%);
}

.score-gauge {
  position: relative;
  width: 96px;
  height: 96px;
  flex-shrink: 0;
}

.gauge-svg {
  width: 100%;
  height: 100%;
  transform: rotate(-90deg);
}

.gauge-track {
  fill: none;
  stroke: rgba(0, 0, 0, 0.06);
  stroke-width: 8;
}

.gauge-progress {
  fill: none;
  stroke: #1989fa;
  stroke-width: 8;
  stroke-linecap: round;
  stroke-dasharray: 263.89;
  transition: stroke-dashoffset 0.6s ease;
}

.hero-block.level-high .gauge-progress {
  stroke: #07c160;
}

.hero-block.level-mid .gauge-progress {
  stroke: #ed6a0c;
}

.hero-block.level-low .gauge-progress {
  stroke: #969799;
}

.gauge-center {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

.gauge-num {
  font-size: 28px;
  font-weight: 800;
  line-height: 1;
  color: #323233;
}

.gauge-label {
  font-size: 11px;
  color: #969799;
  margin-top: 2px;
}

.hero-side {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.level-pill {
  align-self: flex-start;
  font-size: 12px;
  font-weight: 600;
  color: #323233;
  padding: 3px 10px;
  background: rgba(255, 255, 255, 0.75);
  border-radius: 10px;
}

.green-line {
  margin: 0;
  font-size: 13px;
  color: #07c160;
  display: flex;
  align-items: center;
  gap: 4px;
  font-weight: 500;
}

.green-bar {
  height: 4px;
  background: rgba(7, 193, 96, 0.15);
  border-radius: 2px;
  overflow: hidden;
}

.green-fill {
  height: 100%;
  background: #07c160;
  border-radius: 2px;
  transition: width 0.5s ease;
}

.hero-quote {
  margin: 4px 0 0;
  font-size: 13px;
  line-height: 1.45;
  color: #646566;
}

.no-vitality-tip {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: #969799;
  margin-bottom: 12px;
  padding: 10px 12px;
  background: #f7f8fa;
  border-radius: 10px;
}

.insight-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
  margin-bottom: 12px;
}

.insight-card {
  padding: 10px;
  background: #f7f8fa;
  border-radius: 12px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.insight-card:nth-child(3) {
  grid-column: 1 / -1;
}

.insight-icon {
  width: 26px;
  height: 26px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
}

.insight-title {
  font-size: 11px;
  font-weight: 600;
  color: #969799;
}

.insight-text {
  font-size: 12px;
  line-height: 1.4;
  color: #323233;
}

.meta-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 10px;
}

.meta-pill {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 11px;
  color: #646566;
  padding: 4px 10px;
  background: #f2f3f5;
  border-radius: 12px;
}

.action-bar {
  display: flex;
  gap: 8px;
  margin-bottom: 14px;
}

.action-btn {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  padding: 10px 6px;
  border: none;
  border-radius: 12px;
  background: #f7f8fa;
  font-size: 11px;
  color: #646566;
  cursor: pointer;
}

.action-btn .van-icon {
  font-size: 18px;
  color: #323233;
}

.action-btn.primary {
  background: linear-gradient(135deg, #1989fa, #3aa1ff);
  color: #fff;
}

.action-btn.primary .van-icon {
  color: #fff;
}

.action-btn:disabled {
  opacity: 0.6;
}

.action-btn .spinning {
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

.section-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.list-title {
  font-size: 15px;
  font-weight: 600;
  color: #323233;
  margin: 0;
}

.list-count,
.more-link {
  font-size: 12px;
  color: #1989fa;
  font-weight: 500;
}

.more-link {
  border: none;
  background: none;
  display: inline-flex;
  align-items: center;
  gap: 2px;
  padding: 0;
  cursor: pointer;
}

.facility-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding-bottom: 4px;
}

.facility-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px;
  background: #f7f8fa;
  border-radius: 14px;
  cursor: pointer;
  transition: background 0.15s, box-shadow 0.15s;
}

.facility-item.active {
  background: #ecf5ff;
  box-shadow: inset 0 0 0 1px rgba(25, 137, 250, 0.35);
}

.facility-icon {
  width: 40px;
  height: 40px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  font-size: 18px;
}

.facility-info {
  flex: 1;
  min-width: 0;
}

.facility-name {
  display: block;
  font-size: 14px;
  font-weight: 600;
  color: #323233;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.distance-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 6px 0 4px;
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
  border-radius: 2px;
  transition: width 0.4s ease;
}

.distance-text {
  font-size: 11px;
  color: #969799;
  flex-shrink: 0;
}

.facility-meta {
  font-size: 11px;
  color: #969799;
}

.facility-arrow {
  color: #c8c9cc;
  font-size: 14px;
  flex-shrink: 0;
}

/* Popup */
.popup-content {
  padding: 8px 20px 24px;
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
  width: 48px;
  height: 48px;
  border-radius: 14px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  margin-bottom: 10px;
}

.popup-name {
  font-size: 18px;
  font-weight: 600;
  color: #323233;
  margin: 0 0 10px;
}

.popup-meta {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  font-size: 13px;
  color: #646566;
  margin-bottom: 10px;
}

.popup-address,
.popup-tip {
  font-size: 13px;
  color: #969799;
  line-height: 1.5;
  margin: 0 0 16px;
  display: flex;
  align-items: flex-start;
  justify-content: center;
  gap: 4px;
  text-align: left;
}

.popup-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: center;
}

.comfort-streets-scroll {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-bottom: 16px;
}

.comfort-street-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px;
  background: linear-gradient(135deg, #e8f8ef 0%, #f4fcf7 100%);
  border-radius: 16px;
  cursor: pointer;
  transition: transform 0.15s, box-shadow 0.15s;
  border: 1px solid rgba(7, 193, 96, 0.1);
}

.comfort-street-card:active {
  transform: scale(0.98);
  box-shadow: 0 2px 10px rgba(7, 193, 96, 0.15);
}

.street-score {
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 60px;
  height: 60px;
  background: linear-gradient(135deg, #07c160, #10b981);
  border-radius: 14px;
  color: #fff;
}

.score-value {
  font-size: 22px;
  font-weight: 800;
  line-height: 1;
}

.score-label {
  font-size: 9px;
  opacity: 0.9;
  margin-top: 2px;
}

.street-info {
  flex: 1;
  min-width: 0;
}

.street-name {
  margin: 0 0 6px;
  font-size: 15px;
  font-weight: 600;
  color: #323233;
}

.street-green-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.green-label {
  font-size: 11px;
  color: #646566;
  flex-shrink: 0;
}

.green-track {
  flex: 1;
  height: 6px;
  background: rgba(7, 193, 96, 0.2);
  border-radius: 3px;
  overflow: hidden;
}

.green-value {
  font-size: 12px;
  font-weight: 600;
  color: #07c160;
  flex-shrink: 0;
  min-width: 36px;
  text-align: right;
}

.street-evaluation {
  margin: 0;
  font-size: 13px;
  color: #646566;
  line-height: 1.4;
}

.street-arrow {
  flex-shrink: 0;
  color: #c8c9cc;
  font-size: 14px;
}

.facility-item.photo-item {
  padding: 10px;
}

.photo-thumb {
  position: relative;
  width: 64px;
  height: 64px;
  border-radius: 12px;
  overflow: hidden;
  flex-shrink: 0;
}

.thumb-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.comfort-badge {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 2px 4px;
  font-size: 10px;
  font-weight: 600;
  color: #fff;
  text-align: center;
  background: rgba(0, 0, 0, 0.5);
}

.photo-evaluation {
  margin: 4px 0;
  font-size: 12px;
  color: #646566;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.facility-item.photo-item .facility-info {
  padding-right: 8px;
}
</style>
