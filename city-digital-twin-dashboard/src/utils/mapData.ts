import type { GeoJsonFeatureCollection, VitalityMapItem } from '@/api/types'

export function rectangleToBounds(rect: {
  west: number
  south: number
  east: number
  north: number
}) {
  return {
    minLng: rect.west,
    minLat: rect.south,
    maxLng: rect.east,
    maxLat: rect.north,
  }
}

export function enrichRoadsWithVitality(
  roads: GeoJsonFeatureCollection,
  vitalityList: VitalityMapItem[]
): GeoJsonFeatureCollection {
  const scoreByRoad = new Map<number, number>()
  for (const item of vitalityList) {
    if (item.roadId != null && item.vitalityScore != null) {
      scoreByRoad.set(item.roadId, item.vitalityScore)
    }
  }
  return {
    ...roads,
    features: (roads.features || []).map((f) => {
      const props = { ...(f.properties || {}) } as Record<string, unknown>
      const roadId = (props.id as number) ?? (props.roadId as number)
      if (roadId != null && scoreByRoad.has(roadId)) {
        const raw = scoreByRoad.get(roadId)!
        props.vitality = normalizeVitalityScore(raw)
      }
      return { ...f, properties: props }
    }),
  }
}

export const SIM_TOOL_ACTION: Record<string, string> = {
  tree: 'plant_tree',
  sidewalk: 'widen_sidewalk',
  facility: 'add_park',
  traffic: 'remove_barrier',
}

/** 后端活力分可能是 0–1 或 0–100，统一为展示分（0–100） */
export function normalizeVitalityScore(score: number) {
  if (score <= 1 && score >= 0) return score * 100
  return Math.min(100, Math.max(0, score))
}

export function vitalityLevel(score: number): 'low' | 'mid' | 'high' {
  const s = normalizeVitalityScore(score)
  if (s <= 30) return 'low'
  if (s <= 60) return 'mid'
  return 'high'
}

export function vitalityLevelLabel(score: number) {
  const lv = vitalityLevel(score)
  if (lv === 'low') return '偏低'
  if (lv === 'mid') return '中等'
  return '良好'
}

export function formatFeedbackTime(iso?: string) {
  if (!iso) return '—'
  const d = new Date(iso)
  if (Number.isNaN(d.getTime())) return iso
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  const h = String(d.getHours()).padStart(2, '0')
  const min = String(d.getMinutes()).padStart(2, '0')
  return `${m}-${day} ${h}:${min}`
}

export function feedbackStatusLabel(status: string) {
  if (status === 'reviewed') return '已处理'
  if (status === 'closed') return '已关闭'
  return '待处理'
}
