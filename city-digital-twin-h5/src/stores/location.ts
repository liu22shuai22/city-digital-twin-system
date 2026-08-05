import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import type { MapBounds } from '@/api'
import { DEFAULT_MAP_CENTER } from '@/constants/mapCenter'

function isDefaultCenter(lng: number, lat: number) {
  return (
    Math.abs(lng - DEFAULT_MAP_CENTER.lng) < 1e-5 &&
    Math.abs(lat - DEFAULT_MAP_CENTER.lat) < 1e-5
  )
}

export const useLocationStore = defineStore('location', () => {
  // 默认与部署城市中心一致（GPS 失败时的 fallback）
  const lng = ref<number>(DEFAULT_MAP_CENTER.lng)
  const lat = ref<number>(DEFAULT_MAP_CENTER.lat)
  const address = ref<string>('')
  const isLocating = ref(false)
  const locationError = ref<string | null>(null)
  /** 用户是否已主动选点（GPS 成功 / 拖图 / 助手定位）；默认中心不算 */
  const picked = ref(false)

  // 计算属性
  const hasLocation = computed(() => !!lng.value && !!lat.value)
  /** 已选点，或坐标已偏离默认中心（兼容 GPS 已写入但 picked 丢失的情况） */
  const hasPickedLocation = computed(
    () => picked.value || !isDefaultCenter(lng.value, lat.value)
  )

  const currentLocation = computed(() => ({
    lng: lng.value,
    lat: lat.value,
    address: address.value,
  }))

  // Actions
  const setLocation = (
    location: {
      lng: number
      lat: number
      address?: string
    },
    options?: { picked?: boolean }
  ) => {
    lng.value = location.lng
    lat.value = location.lat
    if (location.address) {
      address.value = location.address
    }
    locationError.value = null

    // 明确要求不计入选点（如 GPS 失败回退默认中心）
    if (options?.picked === false && isDefaultCenter(location.lng, location.lat)) {
      picked.value = false
      return
    }
    // 主动选点，或坐标已离开默认中心 → 视为可用定位
    if (options?.picked !== false || !isDefaultCenter(location.lng, location.lat)) {
      picked.value = true
    }
  }

  const setAddress = (addr: string) => {
    address.value = addr
  }

  const setLocating = (loading: boolean) => {
    isLocating.value = loading
  }

  const setError = (error: string | null) => {
    locationError.value = error
  }

  const clearLocation = () => {
    lng.value = DEFAULT_MAP_CENTER.lng
    lat.value = DEFAULT_MAP_CENTER.lat
    address.value = ''
    locationError.value = null
    picked.value = false
  }

  const getBounds = (radius = 500): MapBounds => {
    const r = radius / 111000 // 约等于米转度
    return {
      minLng: lng.value - r,
      maxLng: lng.value + r,
      minLat: lat.value - r,
      maxLat: lat.value + r,
    }
  }

  return {
    // 状态
    lng,
    lat,
    address,
    isLocating,
    locationError,
    picked,
    // 计算属性
    hasLocation,
    hasPickedLocation,
    currentLocation,
    // Actions
    setLocation,
    setAddress,
    setLocating,
    setError,
    clearLocation,
    getBounds,
  }
})
