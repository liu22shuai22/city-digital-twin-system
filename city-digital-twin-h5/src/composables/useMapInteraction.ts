import { ref, watch, onUnmounted } from 'vue'
import { useLocationStore } from '@/stores/location'
import { debounce } from '@/utils/debounce'

export const useMapInteraction = () => {
  const locationStore = useLocationStore()
  const isMapDragging = ref(false)
  const isLocating = ref(false)

  const onMapMoveStart = () => {
    isMapDragging.value = true
  }

  const handleMapMoveEnd = (center: { lat: number; lng: number }) => {
    isMapDragging.value = false
    locationStore.setLocation({
      lng: center.lng,
      lat: center.lat,
    })
  }

  const onMapMoveEnd = debounce(handleMapMoveEnd, 200)

  const relocate = async () => {
    isLocating.value = true
    try {
      if ('geolocation' in navigator) {
        const position = await new Promise<GeolocationPosition>((resolve, reject) => {
          navigator.geolocation.getCurrentPosition(resolve, reject, {
            enableHighAccuracy: true,
            timeout: 10000,
          })
        })
        locationStore.setLocation({
          lng: position.coords.longitude,
          lat: position.coords.latitude,
        })
      }
    } catch {
      // 使用默认位置
    } finally {
      isLocating.value = false
    }
  }

  watch(
    () => locationStore.isLocating,
    (val) => {
      isLocating.value = val
    }
  )

  onUnmounted(() => {
    // 清理防抖函数
  })

  return {
    isMapDragging,
    isLocating,
    mapCenter: {
      get: () => [locationStore.lng, locationStore.lat] as [number, number],
      set: (val: [number, number]) => locationStore.setLocation({ lng: val[0], lat: val[1] }),
    },
    onMapMoveStart,
    onMapMoveEnd,
    relocate,
    locationStore,
  }
}