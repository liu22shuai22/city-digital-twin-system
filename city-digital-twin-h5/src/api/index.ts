import request from '@/utils/request'
import { toSimplifiedPlaceName } from '@/utils/chineseText'
import type {
  AiChatRequestDto,
  AiChatResponseDto,
  FeedbackDetailDto,
  FeedbackListItemDto,
  ImageGenerationRequestDto,
  ImageGenerationResultDto,
  ScenarioDto,
  StreetPhotoItem,
  StreetPhotoUploadResult,
  UserStatsDto,
  UserProfileDto,
} from '@/api/types'

export type MapBounds = {
  minLng: number
  maxLng: number
  minLat: number
  maxLat: number
}

export type {
  AiChatRequestDto,
  AiChatResponseDto,
  FeedbackDetailDto,
  FeedbackListItemDto,
  ScenarioDto,
  StreetPhotoItem,
  StreetPhotoUploadResult,
  UserStatsDto,
  UserProfileDto,
} from '@/api/types'

// ... 其余现有接口保持不变 ...

// 获取用户统计信息 (积分、排名、数量等)
export const getUserStats = () => {
  return request<UserStatsDto>({
    url: '/public/user/stats',
    method: 'get',
  })
}

// 获取用户详细资料
export const getUserProfile = () => {
  return request<UserProfileDto>({
    url: '/public/user/profile',
    method: 'get',
  })
}

// 获取即将开启的方案
export const getUpcomingScenarios = () => {
  return request<ScenarioDto[]>({
    url: '/public/scenarios/upcoming',
    method: 'get',
  })
}

// 获取历史投票记录
export const getHistoryVotes = () => {
  return request<ScenarioDto[]>({
    url: '/public/scenarios/history',
    method: 'get',
  })
}

/** AI 助手对话（硅基流动 DeepSeek-V4-Flash，经后端代理） */
export const chatAi = (data: AiChatRequestDto, signal?: AbortSignal) => {
  return request<AiChatResponseDto>({
    url: '/public/ai/chat',
    method: 'post',
    data: {
      routePath: data.routePath ?? '',
      messages: data.messages ?? [],
    },
    timeout: 65000,
    skipErrorToast: true,
    signal,
  })
}

/** AI 图片生成（硅基流动 Kwai-Kolors/Kolors，经后端代理） */
export const generateImage = (data: ImageGenerationRequestDto) => {
  return request<ImageGenerationResultDto>({
    url: '/public/ai/image/generate',
    method: 'post',
    data: {
      prompt: data.prompt,
      negativePrompt: data.negativePrompt ?? '',
      imageSize: data.imageSize ?? '1024x1024',
    },
    timeout: 120000,
    skipErrorToast: true,
  })
}

// 获取周边活力数据
export const getAroundVitality = (params: { lng: number; lat: number }) => {
  return request({
    url: '/public/vitality/around',
    method: 'get',
    params
  })
}

// 获取周边设施数据 (15分钟生活圈)
export const getAroundFacilities = (params: { lng: number; lat: number; type?: string }) => {
  return request({
    url: '/public/facilities',
    method: 'get',
    params
  })
}

// 获取周边活力概览
export const getVitalityAround = (lng: number, lat: number, radius = 500) => {
  return request<{
    avgVitalityScore: number
    avgGreenRatio: number
    samplePointCount: number
    comfortStreets: Array<{
      id: number
      name: string
      vitalityScore: number
      greenViewRate: number
      lng: number
      lat: number
      distanceM: number
    }>
  }>({
    url: '/public/vitality/around',
    method: 'get',
    params: { lng, lat, radius },
  })
}

const categoryMap: Record<string, string> = {
  建议: 'suggestion',
  点赞: 'praise',
  投诉: 'complaint',
}

// 上传反馈图片
export const uploadFeedbackImage = (file: File) => {
  const formData = new FormData()
  formData.append('file', file)
  return request({
    url: '/public/upload/feedback-image',
    method: 'post',
    data: formData,
    timeout: 30000,
  }) as Promise<{ url: string; fileName: string }>
}

// 逆地理编码（传入 WGS-84 经纬度）
export const reverseGeocode = async (lng: number, lat: number) => {
  const geo = (await request({
    url: '/public/geocode/reverse',
    method: 'get',
    params: { lng, lat },
  })) as { address: string; city?: string; district?: string }
  return {
    ...geo,
    address: toSimplifiedPlaceName(geo.address),
    city: geo.city ? toSimplifiedPlaceName(geo.city) : geo.city,
    district: geo.district ? toSimplifiedPlaceName(geo.district) : geo.district,
  }
}

// 提交反馈建议
export const submitFeedback = (data: {
  lng: number
  lat: number
  content: string
  type: string
  image?: string
  address?: string
}) => {
  return request({
    url: '/public/feedback',
    method: 'post',
    data: {
      lng: data.lng,
      lat: data.lat,
      content: data.content,
      category: categoryMap[data.type] || 'suggestion',
      imageUrl: data.image || undefined,
      address: data.address || undefined,
    },
  })
}

// 获取我的反馈列表
export const getMyFeedbacks = () => {
  return request<FeedbackListItemDto[]>({
    url: '/public/my-feedbacks',
    method: 'get',
  })
}

// 获取改造方案列表
export const getScenarios = () => {
  return request<ScenarioDto[]>({
    url: '/public/scenarios',
    method: 'get',
  })
}

// 参与投票
export const voteScenario = (data: {
  scenarioId: number | string
  voteType: 'agree' | 'disagree'
  comment?: string
}) => {
  return request({
    url: '/public/vote',
    method: 'post',
    data: {
      scenarioId: Number(data.scenarioId),
      voteType: data.voteType,
      comment: data.comment,
    },
  })
}

// 获取方案详情
export const getScenarioDetail = (id: string | number) => {
  return request({
    url: `/public/scenarios/${id}`,
    method: 'get'
  })
}

// 获取反馈详情
export const getFeedbackDetail = (id: string | number) => {
  return request<FeedbackDetailDto>({
    url: `/public/feedbacks/${id}`,
    method: 'get',
  })
}

// 上传街拍照片
export const uploadStreetPhoto = (data: {
  lng: number
  lat: number
  image: File
}, onProgress?: (progress: number) => void) => {
  if (!isValidPhotoLocation(data.lng, data.lat)) {
    return Promise.reject(new Error('请先获取拍摄位置'))
  }

  const formData = new FormData()
  formData.append('lng', String(data.lng))
  formData.append('lat', String(data.lat))
  formData.append('image', data.image)
  
  return request<StreetPhotoUploadResult>({
    url: '/public/photos/upload',
    method: 'post',
    data: formData,
    timeout: 60000,
    onUploadProgress: (e) => {
      if (e.total && e.loaded && onProgress) {
        onProgress(Math.round((e.loaded / e.total) * 100))
      }
    },
  })
}

// 获取我的街拍照片列表
export const getMyPhotos = () => {
  return request<StreetPhotoItem[]>({
    url: '/public/photos/my',
    method: 'get',
  })
}

// 获取附近街拍照片
export const getStreetPhotosNearby = (bounds: MapBounds) => {
  return request<StreetPhotoItem[]>({
    url: '/public/photos/nearby',
    method: 'get',
    params: bounds,
  })
}

function isValidPhotoLocation(lng?: number, lat?: number) {
  if (lng == null || lat == null) return false
  if (Math.abs(lng) < 0.0001 && Math.abs(lat) < 0.0001) return false
  if (lng < -180 || lng > 180 || lat < -90 || lat > 90) return false
  return true
}

// 上传街拍照片进行分析
export const uploadPhoto = (data: {
  imageBase64: string
  lng: number
  lat: number
}) => {
  if (!isValidPhotoLocation(data.lng, data.lat)) {
    return Promise.reject(new Error('请先获取拍摄位置'))
  }

  const base64Data = data.imageBase64.split(',')[1]
  const mimeType = data.imageBase64.split(',')[0].split(':')[1].split(';')[0]
  const byteString = atob(base64Data)
  const arrayBuffer = new ArrayBuffer(byteString.length)
  const intArray = new Uint8Array(arrayBuffer)
  for (let i = 0; i < byteString.length; i++) {
    intArray[i] = byteString.charCodeAt(i)
  }
  const file = new Blob([arrayBuffer], { type: mimeType })
  
  const formData = new FormData()
  formData.append('lng', String(data.lng))
  formData.append('lat', String(data.lat))
  formData.append('image', file, 'photo.jpg')
  
  return request<StreetPhotoUploadResult>({
    url: '/public/photos/upload',
    method: 'post',
    data: formData,
    timeout: 60000,
  })
}

// 获取单张街拍（轮询分析结果）
export const getPhotoById = (id: number) => {
  return request<StreetPhotoItem>({
    url: `/public/photos/${id}`,
    method: 'get',
    timeout: 15000,
  })
}

/** 轮询等待 SegFormer 异步分析完成 */
export async function pollPhotoAnalysis(
  photoId: number,
  intervalMs = 1500,
  maxAttempts = 80
): Promise<StreetPhotoUploadResult> {
  for (let i = 0; i < maxAttempts; i++) {
    const photo = await getPhotoById(photoId)
    const status = photo.status || 'pending'
    if (status === 'completed' || status === 'failed') {
      return {
        photoId: photo.id,
        imageUrl: photo.imageUrl,
        greenRatio: photo.greenRatio,
        openness: photo.openness,
        enclosure: photo.enclosure,
        comfortScore: photo.comfortScore,
        evaluation: photo.evaluation || '',
        status,
      }
    }
    await new Promise((resolve) => setTimeout(resolve, intervalMs))
  }
  throw new Error('分析超时，请稍后在历史记录中查看')
}

export interface MyLocationResult {
  lng: number
  lat: number
  address: string
}

const formatCoordAddress = (lng: number, lat: number) =>
  `${lat.toFixed(4)}°N, ${lng.toFixed(4)}°E`

async function resolveLocationAddress(lng: number, lat: number): Promise<string> {
  try {
    const geo = await reverseGeocode(lng, lat)
    if (geo.address?.trim()) return geo.address.trim()
  } catch {
    /* 逆地理失败时用坐标兜底 */
  }
  return formatCoordAddress(lng, lat)
}

/** 获取 GPS 坐标并逆地理编码为可读地址 */
export const getMyLocation = (): Promise<MyLocationResult> => {
  return new Promise((resolve, reject) => {
    if (!('geolocation' in navigator)) {
      reject(new Error('geolocation_unsupported'))
      return
    }

    navigator.geolocation.getCurrentPosition(
      (position) => {
        const lng = position.coords.longitude
        const lat = position.coords.latitude
        resolveLocationAddress(lng, lat).then((address) => {
          resolve({ lng, lat, address })
        })
      },
      () => {
        reject(new Error('geolocation_failed'))
      },
      { enableHighAccuracy: true, timeout: 10000, maximumAge: 60000 }
    )
  })
}
