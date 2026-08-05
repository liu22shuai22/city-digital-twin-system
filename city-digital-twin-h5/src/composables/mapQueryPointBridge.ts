import { readonly, shallowRef } from 'vue'

export type ActiveMapQueryPoint = {
  lng: number
  lat: number
  title?: string
}

/**
 * 附近/生活圈地图查询点桥接：页面与全局 AiAssistant 是兄弟节点，
 * 不能靠 provide/inject，用模块级状态保证助手读到与顶栏一致的坐标。
 */
const activePoint = shallowRef<ActiveMapQueryPoint | null>(null)

export function publishMapQueryPoint(point: ActiveMapQueryPoint | null) {
  activePoint.value = point
}

export function useActiveMapQueryPoint() {
  return readonly(activePoint)
}
