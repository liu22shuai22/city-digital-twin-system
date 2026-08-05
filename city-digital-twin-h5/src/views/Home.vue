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

    </div>

    <div
      class="result-panel"
      :class="{
        collapsed: panelSnap === 'collapsed',
        dragging: isDraggingPanel,
      }"
      :style="{ height: panelHeightPx + 'px' }"
    >
      <BottomPanelHandle
        :panel-snap="panelSnap"
        @touchstart="onTouchStart"
        @touchmove="onTouchMove"
        @touchend="onTouchEnd"
        @mousedown="onMouseDown"
        @tap="onHandleTap"
        @snap="onSnapDotClick"
      />

      <div v-show="panelExpanded" class="panel-body">
        <van-loading v-if="loading && !hasContent" size="20px" vertical class="panel-loading">
          正在分析周边活力…
        </van-loading>

        <template v-else-if="!hasVitalityData && !highComfortPhotos.length">
          <AnalysisEmptyState
            :primary-label="
              canJumpNearestSample
                ? '前往最近有数据的区域'
                : `前往${CITY_NAME}默认区域`
            "
            @primary="canJumpNearestSample ? goNearestSample() : goDefaultCenter()"
          >
            <template #tip>
              以地图中心为圆心 500 米内暂无街景采样。可拖动地图选点，或前往最近有数据的区域。
              <template v-if="nearestDistanceText">{{ nearestDistanceText }}</template>
            </template>
          </AnalysisEmptyState>
        </template>

        <template v-else>
          <div
            v-if="loading && vitalityScore != null"
            class="hero-skeleton"
          >
            <van-skeleton title :row="3" />
          </div>

          <HomeVitalityHero
            v-else-if="hasVitalityData && vitalityScore != null"
            :display-score="displayScore"
            :gauge-offset="gaugeOffset"
            :level-class="scoreLevelClass"
            :level-text="scoreLevelText"
            :green-label="greenLabel"
            :green-percent="greenPercent"
            :suggestion="overallSuggestion"
          />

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
            <span v-if="comfortStreets.length" class="meta-pill">
              <van-icon name="guide-o" />
              {{ comfortStreets.length }} 条舒适街道
            </span>
          </div>

          <div class="action-bar">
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

          <button type="button" class="life-circle-cta" @click="goLifeCircle">
            <span class="cta-icon">
              <van-icon name="clock-o" />
            </span>
            <span class="cta-text">
              <strong>去生活圈看配套设施</strong>
              <em>医院、学校、公园等请在 15 分钟步行圈查看</em>
            </span>
            <van-icon name="arrow" class="cta-arrow" />
          </button>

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
              <div
                class="street-score"
                :style="{ background: getComfortScoreGradient(street.vitalityScore) }"
              >
                <span class="score-value">{{ formatVitalityScore(street.vitalityScore) }}</span>
                <span class="score-label">活力分</span>
              </div>
              <div class="street-info">
                <h4 class="street-name">{{ street.name }}</h4>
                <div class="street-green-bar">
                  <span class="green-label">绿视率</span>
                  <div class="green-track">
                    <div
                      class="green-fill"
                      :style="{ width: Math.min(100, formatGreenRate(street.greenViewRate)) + '%' }"
                    />
                  </div>
                  <span class="green-value">{{ formatGreenRate(street.greenViewRate) }}%</span>
                </div>
                <p class="street-evaluation">{{ getStreetEvaluation(street.vitalityScore) }}</p>
              </div>
              <van-icon name="arrow" class="street-arrow" />
            </div>
          </div>

          <div v-if="highComfortPhotos.length" class="section-head">
            <h3 class="list-title">附近街拍</h3>
            <span class="list-count">{{ highComfortPhotos.length }} 张</span>
          </div>

          <div v-if="highComfortPhotos.length" class="facility-list">
            <div
              v-for="item in displayedPhotos"
              :key="item.id"
              class="facility-item photo-item"
              @click="focusPhoto(item)"
            >
              <div class="photo-thumb">
                <img
                  :src="resolveMediaUrl(item.imageUrl)"
                  alt="街拍照片"
                  class="thumb-img"
                />
                <span
                  class="comfort-badge"
                  :style="{ background: getComfortColor(item.comfortScore || 0) }"
                >
                  {{ item.comfortScore }}分
                </span>
              </div>
              <div class="facility-info">
                <span class="facility-name">{{ item.address || '市民街拍' }}</span>
                <p class="photo-evaluation">{{ item.evaluation || '暂无评价' }}</p>
                <div class="distance-row">
                  <div class="distance-bar">
                    <div
                      class="distance-fill"
                      :style="{
                        width: distancePercent(item) + '%',
                        background: '#1989fa',
                      }"
                    />
                  </div>
                  <span class="distance-text">{{ item.distance }}</span>
                </div>
              </div>
              <van-icon name="arrow" class="facility-arrow" />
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
            <template v-if="comfortStreets.length"> · {{ comfortStreets.length }} 条街道</template>
          </span>
        </template>
        <template v-else-if="highComfortPhotos.length">
          <span>{{ highComfortPhotos.length }} 张附近街拍</span>
        </template>
        <template v-else>
          <span>周边活力分析</span>
        </template>
        <span class="expand-hint">上拉展开 · 双击全屏</span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import MapContainer, { type MapMarkerItem } from '@/components/MapContainer.vue'
import LocationBar from '@/components/LocationBar.vue'
import BottomPanelHandle from '@/components/BottomPanelHandle.vue'
import AnalysisEmptyState from '@/components/AnalysisEmptyState.vue'
import HomeVitalityHero from '@/components/HomeVitalityHero.vue'
import { getAroundVitality, getStreetPhotosNearby } from '@/api'
import { showToast } from 'vant'
import { wgs84ToGcj02 } from '@/utils/coordTransform'
import { CITY_NAME } from '@/constants/mapCenter'
import { resolveMediaUrl } from '@/utils/mediaUrl'
import {
  distanceBucketPercent,
  formatFacilityDistanceM,
} from '@/utils/facilityCategory'
import { useBottomPanel } from '@/composables/useBottomPanel'
import {
  useMapQueryPoint,
  type SetQueryPointOptions,
} from '@/composables/useMapQueryPoint'

const QUERY_RADIUS_M = 500
const GAUGE_CIRCUMFERENCE = 2 * Math.PI * 42
const COACH_KEY = 'home_map_coach_seen'
const PANEL_STORAGE_KEY = 'home_panel_snap'
const DISPLAY_LIMIT = 5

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

interface PhotoCardItem {
  id: number
  name: string
  distance: string
  distanceM?: number
  lat?: number
  lng?: number
  address?: string
  imageUrl?: string
  comfortScore?: number
  evaluation?: string
}

const router = useRouter()
const route = useRoute()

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
const {
  queryLng,
  queryLat,
  mapCenter,
  locationTitle,
  locationSubtitle,
  isMapDragging,
  isLocating,
  setQueryPoint: applyQueryPoint,
  relocate: relocateBase,
  goDefaultCenter: goDefaultCenterBase,
  onMapReady: onMapReadyBase,
  onMapMoveStart: onMapMoveStartBase,
  onMapMoveEnd: onMapMoveEndBase,
} = useMapQueryPoint({
  initialTitle: '正在定位…',
  initialSubtitle: '分析范围 · 拖动地图选点',
})

const hasVitalityData = ref(false)
const vitalityScore = ref<number | null>(null)
const greenLabel = ref('')
const greenViewDesc = ref('')
const popularityDesc = ref('')
const overallSuggestion = ref('')
const streetSampleCount = ref(0)
const nearestDistanceText = ref('')
const nearestSampleLng = ref<number | null>(null)
const nearestSampleLat = ref<number | null>(null)
const streetPhotos = ref<StreetPhoto[]>([])
const comfortStreets = ref<ComfortStreet[]>([])
const loading = ref(false)
const mapMarkers = ref<MapMarkerItem[]>([])
const queryCircles = ref<
  Array<{ lat: number; lng: number; radiusM: number; color?: string; fillColor?: string }>
>([])
const showMapCoach = ref(false)
const displayScore = ref(0)

let fetchSeq = 0
let scoreAnimFrame = 0

const hasContent = computed(
  () => hasVitalityData.value || highComfortPhotos.value.length > 0 || comfortStreets.value.length > 0
)

const canJumpNearestSample = computed(
  () =>
    nearestSampleLng.value != null &&
    nearestSampleLat.value != null &&
    !hasVitalityData.value
)

const mapStatsLabel = computed(() => {
  if (hasVitalityData.value && vitalityScore.value != null) {
    return `活力 ${Math.round(vitalityScore.value)}`
  }
  if (comfortStreets.value.length) {
    return `${comfortStreets.value.length} 条街道`
  }
  return ''
})

const getComfortColor = (score: number): string => {
  if (score >= 70) return '#07c160'
  if (score >= 50) return '#ffd666'
  if (score >= 30) return '#ff976a'
  return '#ee0a24'
}

/** 活力分色块渐变：高/中/低区分，避免 52 分也显示成高活力绿色 */
const getComfortScoreGradient = (score: number): string => {
  if (score >= 70) return 'linear-gradient(135deg, #07c160, #10b981)'
  if (score >= 50) return 'linear-gradient(135deg, #f5a623, #f7c948)'
  if (score >= 30) return 'linear-gradient(135deg, #ff976a, #ffb089)'
  return 'linear-gradient(135deg, #ee0a24, #ff6b6b)'
}

const formatGreenRate = (rate: number | null | undefined): number => {
  if (rate == null || Number.isNaN(rate)) return 0
  return Math.round(rate)
}

const formatVitalityScore = (score: number | null | undefined): string => {
  if (score == null || Number.isNaN(score)) return '--'
  return Number.isInteger(score) ? String(score) : score.toFixed(1)
}

const getStreetEvaluation = (score: number): string => {
  if (score >= 80) return '绿树成荫，走着特别舒服'
  if (score >= 60) return '绿化不错，散步挺惬意'
  if (score >= 40) return '还行，但还有改善空间'
  return '绿化较少，希望多种点树'
}

const highComfortPhotos = computed((): PhotoCardItem[] => {
  return streetPhotos.value
    .filter((p) => p.comfortScore > 70)
    .map((p) => ({
      id: p.id,
      name: '市民街拍',
      distance: formatFacilityDistanceM(p.distanceM ?? 0),
      distanceM: p.distanceM,
      lat: p.lat,
      lng: p.lng,
      address: p.address,
      imageUrl: p.imageUrl,
      comfortScore: p.comfortScore,
      evaluation: p.evaluation,
    }))
    .sort((a, b) => (a.distanceM ?? 0) - (b.distanceM ?? 0))
})

const displayedPhotos = computed(() => highComfortPhotos.value.slice(0, DISPLAY_LIMIT))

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

const distancePercent = (item: { distanceM?: number; distance: string }) => {
  if (item.distanceM != null) {
    return Math.min(100, Math.round((item.distanceM / QUERY_RADIUS_M) * 100))
  }
  return distanceBucketPercent(item.distance, QUERY_RADIUS_M)
}

const buildMapMarkers = (gcjLat: number, gcjLng: number): MapMarkerItem[] => {
  const list: MapMarkerItem[] = []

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

const setQueryPoint = (
  lng: number,
  lat: number,
  title: string,
  subtitle?: string,
  syncMap = true,
  picked = true
) => {
  applyQueryPoint(lng, lat, {
    title,
    subtitle: subtitle ?? '分析范围 · 拖动地图可改位置',
    syncMap,
    picked,
  })
  updateMapOverlays()
  fetchData(lng, lat)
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

const focusPhoto = (item: PhotoCardItem) => {
  if (item.lat == null || item.lng == null) return
  const [gcjLng, gcjLat] = wgs84ToGcj02(item.lng, item.lat)
  mapCenter.value = [gcjLat, gcjLng]
  showToast('已定位到街拍位置')
}

const onMarkerClick = (marker: MapMarkerItem) => {
  const idStr = String(marker.id ?? '')
  if (!marker.isPhoto && !idStr.startsWith('photo-')) return
  const photoId = Number(idStr.replace(/^photo-/, ''))
  if (!photoId || Number.isNaN(photoId)) return
  const photo = streetPhotos.value.find((p) => p.id === photoId)
  if (!photo) return
  focusPhoto({
    id: photo.id,
    name: '市民街拍',
    distance: formatFacilityDistanceM(photo.distanceM ?? 0),
    distanceM: photo.distanceM,
    lat: photo.lat,
    lng: photo.lng,
    address: photo.address,
    imageUrl: photo.imageUrl,
    comfortScore: photo.comfortScore,
    evaluation: photo.evaluation,
  })
}

const navigationQuery = () => ({
  lng: String(queryLng.value),
  lat: String(queryLat.value),
  title: locationTitle.value,
})

const goLifeCircle = () => {
  router.push({ path: '/life-circle', query: navigationQuery() })
}

const goFeedbackHere = () => {
  router.push({ path: '/feedback', query: navigationQuery() })
}

onMounted(() => {
  try {
    showMapCoach.value = !localStorage.getItem(COACH_KEY)
  } catch {
    showMapCoach.value = true
  }

  const qLng = parseFloat(String(route.query.lng ?? ''))
  const qLat = parseFloat(String(route.query.lat ?? ''))
  if (!Number.isNaN(qLng) && !Number.isNaN(qLat)) {
    const title = String(route.query.title || '助手定位')
    setQueryPoint(qLng, qLat, title, '来自孪生助手 · 500 米')
    return
  }
  relocate()
})

onBeforeUnmount(() => {
  cancelAnimationFrame(scoreAnimFrame)
})

const onMapReady = () => {
  onMapReadyBase(() => {
    updateMapOverlays()
    refreshMapSize()
  })
}

const onMapMoveStart = () => {
  onMapMoveStartBase()
  updateMapOverlays()
  if (showMapCoach.value) dismissCoach()
}

const onMapMoveEnd = (center: { lat: number; lng: number }) => {
  onMapMoveEndBase(center, (wgsLng, wgsLat) => {
    setQueryPoint(wgsLng, wgsLat, '地图选点', undefined, false)
  })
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

const goDefaultCenter = () => {
  goDefaultCenterBase('默认分析区 · 500 米', (lng, lat, options: SetQueryPointOptions) => {
    setQueryPoint(
      lng,
      lat,
      options.title || '',
      options.subtitle,
      options.syncMap !== false,
      options.picked !== false
    )
  })
}

const navigateToStreet = (street: ComfortStreet) => {
  const [gcjLng, gcjLat] = wgs84ToGcj02(street.lng, street.lat)
  mapCenter.value = [gcjLat, gcjLng]
  showToast(`已定位到${street.name}`)
}

const relocate = () => {
  relocateBase(
    {
      gpsSubtitle: '基于 GPS · 500 米范围',
      fallbackSubtitle: '分析范围 · 拖动地图可改位置',
      failMessage: '定位失败，请拖动地图选择分析位置',
    },
    (lng, lat, options) => {
      setQueryPoint(
        lng,
        lat,
        options.title || '地图选点',
        options.subtitle,
        options.syncMap !== false,
        options.picked !== false
      )
    }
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

  comfortStreets.value = (res.comfortStreets || []).map((street) => ({
    ...street,
    name: street.name?.trim() || '附近街景采样点',
    vitalityScore: Number(street.vitalityScore ?? 0),
    greenViewRate: Math.round(Number(street.greenViewRate ?? 0)),
  }))
}

const fetchData = async (lng: number, lat: number) => {
  const seq = ++fetchSeq
  loading.value = true
  try {
    const [vitRes] = await Promise.all([
      getAroundVitality({ lng, lat }) as Promise<VitalityAroundRes>,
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
    comfortStreets.value = []
    streetPhotos.value = []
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
    // 附属图层失败不打断主分析
    if (seq !== fetchSeq) return
    streetPhotos.value = []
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

.panel-loading {
  padding: 24px 0;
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

.life-circle-cta {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
  margin: 0 0 14px;
  padding: 14px 14px;
  border: 1px solid #d6ebff;
  border-radius: 14px;
  background: linear-gradient(135deg, #f0f7ff, #e8f4ff);
  text-align: left;
  cursor: pointer;
}

.cta-icon {
  width: 40px;
  height: 40px;
  border-radius: 12px;
  background: #1989fa;
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  flex-shrink: 0;
}

.cta-text {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.cta-text strong {
  font-size: 14px;
  font-weight: 600;
  color: #1989fa;
}

.cta-text em {
  font-style: normal;
  font-size: 12px;
  color: #646566;
  line-height: 1.35;
}

.cta-arrow {
  color: #1989fa;
  font-size: 16px;
  flex-shrink: 0;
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
