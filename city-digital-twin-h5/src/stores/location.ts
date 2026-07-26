import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import type { MapBounds } from '@/api'

export const useLocationStore = defineStore('location', () => {
  // 状态
  const lng = ref<number>(121.5391) // 默认经度
  const lat = ref<number>(31.2244) // 默认纬度
  const address = ref<string>('')
  const isLocating = ref(false)
  const locationError = ref<string | null>(null)

  // 计算属性
  const hasLocation = computed(() => !!lng.value && !!lat.value)

  const currentLocation = computed(() => ({
    lng: lng.value,
    lat: lat.value,
    address: address.value,
  }))

  // Actions
  const setLocation = (location: {
    lng: number
    lat: number
    address?: string
  }) => {
    lng.value = location.lng
    lat.value = location.lat
    if (location.address) {
      address.value = location.address
    }
    locationError.value = null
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
    lng.value = 121.5391
    lat.value = 31.2244
    address.value = ''
    locationError.value = null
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
    // 计算属性
    hasLocation,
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
