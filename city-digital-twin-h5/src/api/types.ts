/** 公开接口 DTO（与后端字段对齐） */

export interface ScenarioDto {
  id: number
  name: string
  description?: string
  agreeCount?: number
  disagreeCount?: number
  isUpcoming?: boolean
  isHistory?: boolean
  waitDays?: number
  hasVoted?: boolean
  ongoing?: boolean
  date?: string
}

export interface UserStatsDto {
  points: number
  ranking: number
  voteCount: number
  feedbackCount: number
}

export interface FeedbackListItemDto {
  id: number
  type: string
  status: string
  statusLabel?: string
  content: string
  time?: string
  address?: string
  imageUrl?: string
  adminReply?: string
}

export interface FeedbackDetailDto extends FeedbackListItemDto {
  lng?: number
  lat?: number
}

export interface AiChatMessageDto {
  role: 'user' | 'assistant'
  content: string
}

export interface LocationDto {
  lng: number
  lat: number
  address?: string
}

export interface AiChatRequestDto {
  routePath?: string
  messages: AiChatMessageDto[]
  currentLocation?: LocationDto
}

export interface AiChatResponseDto {
  content: string
  model?: string
}

export interface StreetPhotoItem {
  id: number
  lng: number
  lat: number
  imageUrl: string
  greenRatio?: number
  openness?: number
  enclosure?: number
  comfortScore?: number
  evaluation?: string
  address?: string
  status?: 'pending' | 'completed' | 'failed' | string
  createdAt?: string
}

export interface StreetPhotoUploadResult {
  photoId?: number
  imageUrl: string
  greenRatio?: number
  openness?: number
  enclosure?: number
  comfortScore?: number
  evaluation: string
  status: 'pending' | 'completed' | 'failed' | string
}

export interface ImageGenerationRequestDto {
  prompt: string
  negativePrompt?: string
  imageSize?: string
  /** 基于本人街拍做图生图（改造想象） */
  photoId?: number
}

export interface ImageGenerationResultDto {
  id?: number
  imageUrl: string
  prompt: string
  originalPrompt?: string
  model: string
  mode?: 'txt2img' | 'img2img' | string
  sourcePhotoId?: number
  processingTimeMs: number
  createdAt?: string
}

export interface UserProfileDto {
  userId: number
  nickname: string
  avatar?: string
  phone?: string
  joinTime?: string
  points?: number
  ranking?: number
}

export interface PhotoAnalysisResult {
  comfortScore: number
  greenRatio: number
  openness: number
  enclosure: number
  evaluation: string
}
