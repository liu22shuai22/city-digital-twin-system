import request from './request'
import type {
  AdminOperationLogRow,
  DataImportLogRow,
  FairnessReport,
  GeoJsonFeatureCollection,
  HotspotProperties,
  MapBounds,
  PageResult,
  PublicFeedbackRow,
  ScenarioRow,
  SimulationResult,
  SimulationScenarioDetail,
  StreetPhotoItem,
  SysConfigRow,
  VitalityMapItem,
} from './types'

export function getFeedbacks(params: {
  page: number
  size: number
  status?: string
}) {
  return request<PageResult<PublicFeedbackRow>>({
    url: '/admin/feedbacks',
    method: 'get',
    params,
  })
}

export function updateFeedback(id: number, data: { status: string; resultDesc?: string }) {
  return request<PublicFeedbackRow>({
    url: `/admin/feedbacks/${id}`,
    method: 'put',
    data,
  })
}

export function generateAIReply(id: number) {
  return request<{ content: string; model: string; feedbackId: number }>({
    url: `/admin/feedbacks/${id}/ai-reply`,
    method: 'post',
  })
}

export function getConfigs() {
  return request<SysConfigRow[]>({
    url: '/admin/config',
    method: 'get',
  })
}

export function updateConfig(data: { configKey: string; configValue: string }) {
  return request<SysConfigRow>({
    url: '/admin/config',
    method: 'put',
    data,
  })
}

export function getConfigHistory() {
  return request<{
    id: number
    configKey: string
    oldValue: string
    newValue: string
    modifyBy: string
    modifyTime: string
  }[]>({
    url: '/admin/config/history',
    method: 'get',
  })
}

export function resetConfigs() {
  return request({
    url: '/admin/config/reset',
    method: 'post',
  })
}

export function getImportLogs(params: {
  page: number
  size: number
  tableName?: string
}) {
  return request<PageResult<DataImportLogRow>>({
    url: '/admin/logs/import',
    method: 'get',
    params,
  })
}

export function triggerImport() {
  return request<DataImportLogRow>({
    url: '/admin/data-import/trigger',
    method: 'post',
  })
}

export function getOperationLogs(params: {
  page: number
  size: number
  adminUser?: string
  startTime?: string
  endTime?: string
}) {
  return request<PageResult<AdminOperationLogRow>>({
    url: '/admin/logs/operation',
    method: 'get',
    params,
  })
}

export function deleteOperationLogs(ids: number[]) {
  return request({
    url: '/admin/logs/operation/batch',
    method: 'delete',
    data: ids,
  })
}

export function clearAllOperationLogs() {
  return request({
    url: '/admin/logs/operation/clear',
    method: 'delete',
  })
}

export function getVitalityMap(bounds: MapBounds) {
  return request<VitalityMapItem[]>({
    url: '/admin/vitality/map',
    method: 'get',
    params: bounds,
  })
}

export function getBuildings(bounds: MapBounds) {
  return request<GeoJsonFeatureCollection>({
    url: '/admin/buildings',
    method: 'get',
    params: bounds,
  })
}

export function getRoads(bounds: MapBounds) {
  return request<GeoJsonFeatureCollection>({
    url: '/admin/roads',
    method: 'get',
    params: bounds,
  })
}

export function getSimulationScenarios() {
  return request<ScenarioRow[]>({
    url: '/admin/simulation/scenarios',
    method: 'get',
  })
}

export function getSimulationScenarioDetail(id: number) {
  return request<SimulationScenarioDetail>({
    url: `/admin/simulation/scenarios/${id}/detail`,
    method: 'get',
  })
}

export function modifySimulation(data: {
  scenarioId: number
  actionType: string
  lng: number
  lat: number
  radius?: number
  params?: Record<string, unknown>
}) {
  return request<SimulationResult>({
    url: '/admin/simulation/modify',
    method: 'post',
    data,
  })
}

export function getFairnessReport(facilityType: string) {
  return request<FairnessReport>({
    url: `/admin/fairness/report/${encodeURIComponent(facilityType)}`,
    method: 'get',
    skipErrorToast: true,
  })
}

export function getStreetPhotosNearby(bounds: MapBounds) {
  return request<StreetPhotoItem[]>({
    url: '/api/public/photos/nearby',
    method: 'get',
    params: bounds,
  })
}

export function getHotspotAlerts() {
  return request<GeoJsonFeatureCollection<HotspotProperties>>({
    url: '/api/admin/alerts/hotspots',
    method: 'get',
  })
}

export function getSafetyScore(lng: number, lat: number) {
  return request<{
    score: number
    surveillanceScore: number
    incidentScore: number
    environmentScore: number
    details: string
  }>({
    url: '/api/admin/safety/evaluate',
    method: 'get',
    params: { lng, lat },
  })
}
