/** MyBatis-Plus 分页结构（后端直出） */
export interface PageResult<T> {
  records: T[]
  total: number
  size: number
  current: number
  pages?: number
}

export interface AdminLoginResult {
  token: string
  id: number
  nickname: string
  role: string
}

export interface AdminUserInfo {
  id: number
  username: string
  nickname: string
  role: string
  phone?: string
  avatarUrl?: string
}

export interface PublicFeedbackRow {
  id: number
  userToken?: string
  userId?: number
  content: string
  category: string
  address?: string
  imageUrl?: string
  status: string
  createdAt: string
}

export interface SysConfigRow {
  id: number
  configKey: string
  configValue: string
  description?: string
  updatedAt?: string
}

export interface DataImportLogRow {
  id: number
  tableName: string
  sourceDesc?: string
  recordCount?: number
  importTime?: string
  status: string
}

export interface AdminOperationLogRow {
  id: number
  adminUser: string
  operation: string
  targetType?: string
  targetId?: number
  details?: string
  createdAt?: string
}

export interface MapBounds {
  minLng: number
  minLat: number
  maxLng: number
  maxLat: number
}

export interface VitalityMapItem {
  roadId: number
  vitalityScore: number
  color?: string
}

export interface GeoJsonFeatureCollection<P = Record<string, unknown>> {
  type: string
  features: Array<{
    type: string
    geometry: unknown
    properties: P
  }>
}

export interface ScenarioRow {
  id: number
  name: string
  description?: string
  isBaseline?: number
  createdAt?: string
  updatedAt?: string
}

export interface SimulationPointProps {
  pointId?: number
  greenRatio?: number
  openness?: number
  enclosure?: number
  poiMix?: number
  vitalityScore?: number
}

export interface ModificationResultRow {
  pointId: number
  actionType?: string
  oldVitalityScore?: number
  newVitalityScore?: number
  oldGreenRatio?: number
  newGreenRatio?: number
}

export interface SimulationResult {
  scenarioId: number
  scenarioName?: string
  actionType?: string
  affectedPointsCount?: number
  affectedPoints?: ModificationResultRow[]
  message?: string
}

export interface FairnessReport {
  facilityType?: string
  giniCoefficient?: number
  averageDistance?: number
  p20Distance?: number
  blindSpotRatio?: number
}

export interface SimulationScenarioDetail {
  scenario: ScenarioRow
  snapshotGeoJson?: GeoJsonFeatureCollection<SimulationPointProps>
}

export interface StreetPhotoItem {
  id: number
  userId?: number
  lng: number
  lat: number
  imageUrl: string
  greenRatio?: number
  openness?: number
  enclosure?: number
  comfortScore: number
  evaluation?: string
  createdAt?: string
}

export interface HotspotProperties {
  communityId: number
  communityName: string
  severity: 'critical' | 'warning'
  photoCount: number
  avgComfortScore: number
}
