/** 城市孪生 AI 助手：欢迎语、快捷问题 + /api/public/ai/chat 大模型 */

import type { AxiosError } from 'axios'

export interface ChatMessage {
  id: string
  role: 'user' | 'assistant'
  content: string
  reasoning?: string
  time: number
  isRouteTip?: boolean
  isWelcome?: boolean
  isStopped?: boolean
  chainSteps?: { step: number; title: string; description: string; status: string }[]
}

export interface PageShortcut {
  path: string
  label: string
  icon: string
  color: string
}

export const PAGE_SHORTCUTS: PageShortcut[] = [
  { path: '/home', label: '附近', icon: 'home-o', color: '#667eea' },
  { path: '/life-circle', label: '生活圈', icon: 'location-o', color: '#11998e' },
  { path: '/feedback', label: '提建议', icon: 'edit', color: '#1989fa' },
  { path: '/profile', label: '我的', icon: 'user-o', color: '#ed6a0c' },
]

const GREETINGS: Record<string, string> = {
  '/home': '拖动地图选点，查看 500 米内的活力分、绿视率与周边设施。',
  '/life-circle': '拖动地图改查询中心，浏览约 15 分钟步行圈内的设施分布。',
  '/feedback': '在地图上标记位置，提交建议 / 点赞 / 投诉，支持拍照与地址解析。',
  '/profile': '查看投票与反馈，在「个人设置」中修改昵称、手机号与密码。',
}

/** 是否为无底部 Tabbar 的详情页 */
export function isDetailRoute(path: string) {
  return /\/scenario\//.test(path) || /\/feedback\/[^/]+/.test(path)
}

export function pageNameForRoute(path: string) {
  if (path.includes('home')) return '「附近」'
  if (path.includes('life-circle')) return '「生活圈」'
  if (/\/scenario\//.test(path)) return '「方案详情」'
  if (/\/feedback\/[^/]+/.test(path)) return '「反馈详情」'
  if (path === '/feedback' || path.endsWith('/feedback')) return '「提建议」'
  if (path.includes('profile')) return '「我的」'
  return '当前页面'
}

export function greetingForRoute(path: string) {
  if (/\/scenario\//.test(path)) {
    return '可查看方案说明并投票；每人每方案仅能投一次，支持赞同或反对并留言。'
  }
  if (/\/feedback\/[^/]+/.test(path)) {
    return '可查看本条反馈的位置、分类、说明与处理进度。'
  }
  return GREETINGS[path] || '我是城市孪生助手，可解答附近活力、生活圈、提建议与投票等问题。'
}

export function greetingTitle(path: string) {
  if (path.includes('home')) return '欢迎使用附近分析'
  if (path.includes('life-circle')) return '欢迎使用生活圈'
  if (/\/scenario\//.test(path)) return '改造方案详情'
  if (/\/feedback\/[^/]+/.test(path)) return '反馈详情'
  if (path === '/feedback') return '欢迎使用提建议'
  if (path.includes('profile')) return '欢迎使用市民中心'
  return '欢迎使用城市孪生'
}

export function extractApiErrorMessage(error: unknown): string {
  const err = error as AxiosError<{ message?: string }> & { message?: string }
  const data = err.response?.data
  if (data && typeof data === 'object' && 'message' in data && data.message) {
    return String(data.message).trim()
  }
  return (err.message || '').trim()
}

/** 将 API 错误转为用户可读提示 */
export function formatAiError(error: unknown): string {
  const err = error as AxiosError<{ message?: string }>
  const status = err.response?.status
  const msg = extractApiErrorMessage(error)

  if (status === 401) return '登录已过期，请重新登录'
  if (status === 429) return msg || '请求过于频繁，请稍后再试'
  if (msg.includes('timeout') || msg.includes('超时') || msg.includes('ECONNABORTED')) {
    return '查询耗时较长，请稍后重试或换个更简短的问题'
  }
  if (msg.includes('对话条数') || msg.includes('用户消息')) {
    return '对话无效，请清空后重试'
  }
  if (msg) return msg.length > 80 ? `${msg.slice(0, 80)}…` : msg
  return '网络异常，请稍后重试'
}

/** 将回复拆成段落与列表项，便于卡片内排版 */
export function parseReplyBlocks(text: string) {
  const lines = text.split('\n').map((l) => l.trim()).filter(Boolean)
  const blocks: Array<{ type: 'p' | 'li'; text: string }> = []

  for (const line of lines) {
    if (/^[·•\-]\s*/.test(line)) {
      blocks.push({ type: 'li', text: line.replace(/^[·•\-]\s*/, '') })
    } else {
      blocks.push({ type: 'p', text: line })
    }
  }
  return blocks
}

/** 与后端 AiChatRequestDto @Size(max=24) 保持一致 */
export const MAX_CHAT_PAYLOAD_MESSAGES = 24

export function buildChatPayload(
  items: Array<{
    role: 'user' | 'assistant'
    content: string
    isWelcome?: boolean
    isRouteTip?: boolean
  }>
): Array<{ role: 'user' | 'assistant'; content: string }> {
  return items
    .filter(
      (m) =>
        !m.isWelcome &&
        !m.isRouteTip &&
        m.content.trim()
    )
    .map((m) => ({ role: m.role, content: m.content.trim() }))
    .slice(-MAX_CHAT_PAYLOAD_MESSAGES)
}

export const QUICK_QUESTIONS = [
  '这个助手能帮我做什么？',
  '附近为什么显示暂无数据？',
  '帮我投诉路边坑洼，拟一份反馈',
  '有哪些方案可以投票？我想投赞成',
  '帮我打开生活圈看看附近医院',
  '这里活力分怎么样？',
  '我想拍一张街景分析一下',
]

export const CHAT_STORAGE_KEY = 'ai_chat_v1'

/** 是否依赖地图选点（活力 / 设施 / 生活圈 / 反馈位置等） */
export function needsMapPoint(text: string) {
  const t = text.trim()
  if (!t) return false
  return /活力|绿视|附近|设施|生活圈|步行圈|公园|医院|学校|超市|投诉|提建议|反馈|这里|这儿|当前位置|查一下|选点/.test(
    t
  )
}
