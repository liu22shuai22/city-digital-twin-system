/** POI 分类：附近页 / 生活圈页共用 */

export interface FacilityCategoryDef {
  name: string
  label: string
  icon: string
  color: string
}

export const FACILITY_CATEGORIES: FacilityCategoryDef[] = [
  { name: 'all', label: '全部', icon: 'apps-o', color: '#1989fa' },
  { name: 'hospital', label: '医院', icon: 'plus', color: '#ee0a24' },
  { name: 'school', label: '学校', icon: 'bookmark-o', color: '#7232dd' },
  { name: 'park', label: '公园', icon: 'flower-o', color: '#07c160' },
  { name: 'supermarket', label: '超市', icon: 'shopping-cart-o', color: '#ff976a' },
  { name: 'bus', label: '公交', icon: 'logistics', color: '#1989fa' },
]

export const FACILITY_LEGEND = FACILITY_CATEGORIES.filter((c) => c.name !== 'all')

export const POI_COLORS: Record<string, string> = {
  医院: '#ee0a24',
  学校: '#7232dd',
  公园: '#07c160',
  超市: '#ff976a',
  公交: '#1989fa',
  公交站: '#1989fa',
  地铁站: '#1989fa',
  餐厅: '#ff976a',
  健身房: '#7232dd',
  消防站: '#ee0a24',
  派出所: '#1989fa',
}

export const LABEL_TO_CATEGORY: Record<string, string> = {
  医院: 'hospital',
  学校: 'school',
  公园: 'park',
  超市: 'supermarket',
  公交: 'bus',
  公交站: 'bus',
  地铁站: 'bus',
  餐厅: 'supermarket',
  健身房: 'school',
}

const LABEL_TO_ICON: Record<string, string> = {
  医院: 'plus',
  学校: 'bookmark-o',
  公园: 'flower-o',
  超市: 'shopping-cart-o',
  公交: 'logistics',
  公交站: 'logistics',
  地铁站: 'guide-o',
  餐厅: 'shop-o',
  健身房: 'fire-o',
}

export function categoryColor(label: string) {
  return POI_COLORS[label] || '#969799'
}

export function categoryIcon(label: string) {
  return LABEL_TO_ICON[label] || 'location-o'
}

export function categoryKeyFromLabel(label: string) {
  return LABEL_TO_CATEGORY[label] || ''
}

export function matchesCategoryFilter(categoryLabel: string, tab: string) {
  if (tab === 'all') return true
  return categoryKeyFromLabel(categoryLabel) === tab
}

/** 米 → 展示文案（与后端区间风格一致） */
export function formatFacilityDistanceM(m: number) {
  if (m >= 1000) return `${(m / 1000).toFixed(1)} 公里`
  if (m < 100) return '100米内'
  if (m < 300) return '300米内'
  if (m < 500) return '500米内'
  return '500米外'
}

/** 后端返回的区间文案 → 进度条百分比（相对 maxM） */
export function distanceBucketPercent(distance: string, maxM = 500) {
  if (!distance) return 50
  if (distance.includes('100米')) return Math.round((100 / maxM) * 100)
  if (distance.includes('300米')) return Math.round((300 / maxM) * 100)
  if (distance.includes('500米内')) return Math.round((500 / maxM) * 100)
  if (distance.includes('500米外')) return 100
  const km = distance.match(/([\d.]+)\s*公里/)
  if (km) return Math.min(100, Math.round(((parseFloat(km[1]) * 1000) / maxM) * 100))
  const m = distance.match(/([\d.]+)\s*米/)
  if (m) return Math.min(100, Math.round((parseFloat(m[1]) / maxM) * 100))
  return 50
}
