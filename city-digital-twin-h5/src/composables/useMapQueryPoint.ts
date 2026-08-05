import { ref, computed, nextTick, onBeforeUnmount } from 'vue'
import { showToast } from 'vant'
import { DEFAULT_MAP_CENTER } from '@/constants/mapCenter'
import { useLocationStore } from '@/stores/location'
import { wgs84ToGcj02, gcj02ToWgs84 } from '@/utils/coordTransform'
import { publishMapQueryPoint } from '@/composables/mapQueryPointBridge'

export interface SetQueryPointOptions {
  title?: string
  subtitle?: string
  /** 是否同步地图视野，默认 true */
  syncMap?: boolean
  /** 是否写入 location store，默认 true */
  updateStore?: boolean
  /** 是否算作用户已选点（GPS 失败回退默认中心应为 false） */
  picked?: boolean
}

const GEO_OPTS: PositionOptions = {
  enableHighAccuracy: true,
  timeout: 10000,
  maximumAge: 0,
}

/**
 * 地图页查询点：WGS 坐标 + GCJ 视野、GPS/拖动选点、与 location store 同步。
 * 业务拉数由页面在 setQueryPoint 外包一层完成。
 */
export function useMapQueryPoint(opts: {
  initialTitle?: string
  initialSubtitle?: string
  moveDebounceMs?: number
} = {}) {
  const locationStore = useLocationStore()
  const moveDebounceMs = opts.moveDebounceMs ?? 350

  const queryLng = ref(DEFAULT_MAP_CENTER.lng)
  const queryLat = ref(DEFAULT_MAP_CENTER.lat)
  const [initGcjLng, initGcjLat] = wgs84ToGcj02(DEFAULT_MAP_CENTER.lng, DEFAULT_MAP_CENTER.lat)
  const mapCenter = ref<[number, number]>([initGcjLat, initGcjLng])

  const locationTitle = ref(opts.initialTitle ?? '正在定位…')
  const locationSubtitle = ref(opts.initialSubtitle ?? '')
  const isMapDragging = ref(false)
  const isLocating = computed(() => locationTitle.value === '正在定位…')

  let mapReady = false
  let pendingSync = false
  let suppressMoveEnd = false
  let moveDebounce: ReturnType<typeof setTimeout> | null = null

  const syncMapCenter = () => {
    const [gcjLng, gcjLat] = wgs84ToGcj02(queryLng.value, queryLat.value)
    mapCenter.value = [gcjLat, gcjLng]
  }

  const applyMapView = () => {
    suppressMoveEnd = true
    syncMapCenter()
    setTimeout(() => {
      suppressMoveEnd = false
    }, 450)
  }

  /** 仅更新坐标/文案/地图视野；拉数由调用方负责 */
  const setQueryPoint = (lng: number, lat: number, options: SetQueryPointOptions = {}) => {
    const { title, subtitle, syncMap = true, updateStore = true, picked = true } = options
    queryLng.value = lng
    queryLat.value = lat
    if (title != null) locationTitle.value = title
    if (subtitle != null) locationSubtitle.value = subtitle

    if (updateStore) {
      const address =
        title && title !== '正在定位…' && title !== '地图选点' ? title : undefined
      locationStore.setLocation({ lng, lat, address }, { picked })
    }

    publishMapQueryPoint({
      lng,
      lat,
      title: title && title !== '正在定位…' ? title : undefined,
    })

    if (!syncMap) return

    if (mapReady) nextTick(applyMapView)
    else pendingSync = true
  }

  /**
   * GPS 定位。apply 应为页面封装后的 setQueryPoint（含拉数）。
   */
  const relocate = (
    labels: {
      gpsSubtitle: string
      fallbackSubtitle: string
      unsupportedMessage?: string
      failMessage?: string
    },
    apply: (lng: number, lat: number, options: SetQueryPointOptions) => void
  ) => {
    locationTitle.value = '正在定位…'
    if (!navigator.geolocation) {
      showToast(labels.unsupportedMessage ?? '浏览器不支持定位，请拖动地图选点')
      apply(queryLng.value, queryLat.value, {
        title: '地图选点',
        subtitle: labels.fallbackSubtitle,
        syncMap: true,
        picked: false,
      })
      return
    }
    navigator.geolocation.getCurrentPosition(
      (position) => {
        apply(position.coords.longitude, position.coords.latitude, {
          title: '当前位置',
          subtitle: labels.gpsSubtitle,
          picked: true,
        })
      },
      () => {
        showToast(labels.failMessage ?? '定位失败，请拖动地图选择位置')
        apply(queryLng.value, queryLat.value, {
          title: '地图选点',
          subtitle: labels.fallbackSubtitle,
          syncMap: true,
          picked: false,
        })
      },
      GEO_OPTS
    )
  }

  const goDefaultCenter = (
    subtitle: string,
    apply: (lng: number, lat: number, options: SetQueryPointOptions) => void
  ) => {
    apply(DEFAULT_MAP_CENTER.lng, DEFAULT_MAP_CENTER.lat, {
      title: DEFAULT_MAP_CENTER.label,
      subtitle,
      // 用户主动点选默认分析区，算已选点
      picked: true,
    })
    showToast(`已切换至${DEFAULT_MAP_CENTER.label}`)
  }

  const onMapReady = (afterReady?: () => void) => {
    mapReady = true
    afterReady?.()
    if (pendingSync) {
      pendingSync = false
      applyMapView()
    }
  }

  const onMapMoveStart = () => {
    isMapDragging.value = true
  }

  const onMapMoveEnd = (
    center: { lat: number; lng: number },
    onPick: (wgsLng: number, wgsLat: number) => void
  ) => {
    isMapDragging.value = false
    if (suppressMoveEnd) return
    if (moveDebounce) clearTimeout(moveDebounce)
    moveDebounce = setTimeout(() => {
      const [wgsLng, wgsLat] = gcj02ToWgs84(center.lng, center.lat)
      onPick(wgsLng, wgsLat)
    }, moveDebounceMs)
  }

  onBeforeUnmount(() => {
    if (moveDebounce) clearTimeout(moveDebounce)
    moveDebounce = null
    publishMapQueryPoint(null)
  })

  return {
    queryLng,
    queryLat,
    mapCenter,
    locationTitle,
    locationSubtitle,
    isMapDragging,
    isLocating,
    setQueryPoint,
    syncMapCenter,
    relocate,
    goDefaultCenter,
    onMapReady,
    onMapMoveStart,
    onMapMoveEnd,
  }
}
