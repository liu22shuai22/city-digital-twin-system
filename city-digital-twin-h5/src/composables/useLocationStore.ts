import { ref, provide, inject } from 'vue'
import type { LocationDto } from '@/api/types'

const LOCATION_KEY = Symbol('location')

export function useLocationStore() {
  const currentLocation = ref<LocationDto | null>(null)

  const setLocation = (lng: number, lat: number, address?: string) => {
    currentLocation.value = { lng, lat, address }
  }

  const clearLocation = () => {
    currentLocation.value = null
  }

  return {
    currentLocation,
    setLocation,
    clearLocation
  }
}

export function provideLocationStore() {
  const store = useLocationStore()
  provide(LOCATION_KEY, store)
  return store
}

export function useLocation() {
  const store = inject<ReturnType<typeof useLocationStore>>(LOCATION_KEY)
  if (!store) {
    throw new Error('useLocation must be used within a provider')
  }
  return store
}