/** 城市孪生 AI 助手：本地规则兜底 + /api/public/ai/chat 大模型 */

import type { AxiosError } from 'axios'

export interface ChatMessage {
  id: string
  role: 'user' | 'assistant'
  content: string
  reasoning?: string
  time: number
  isRouteTip?: boolean
  isWelcome?: boolean
  isFallback?: boolean
  isStopped?: boolean
  chainSteps?: { step: number; action: string; result: string; status: string }[]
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

const FAQ: Array<{ keys: string[]; answer: string }> = [
  {
    keys: ['活力', '活力分', '分数'],
    answer:
      '「活力分」综合 500 米内街景采样：\n· 绿视率约占 30%\n· 街景活力约占 70%\n拖动地图对准位置即可重新分析；无数据时会提示距最近采样点距离。',
  },
  {
    keys: ['绿视', '绿荫', '绿化'],
    answer: '绿视率来自街景绿植占比，反映遮阳与步行舒适度，结果卡片会显示百分比与描述。',
  },
  {
    keys: ['生活圈', '步行', '15分钟', '十五分钟'],
    answer:
      '生活圈以查询中心为圆心，半径约 1.17 公里（约 15 分钟步行）。\n· 可筛选医院、学校、公园等\n· 点击设施查看详情\n· 支持设为新的查询中心',
  },
  {
    keys: ['提建议', '反馈', '投诉', '点赞'],
    answer:
      '提建议流程：\n· 选择分类\n· 地图标记位置（逆地理地址）\n· 填写说明并可上传照片\n提交后在「我的」-「我的反馈」查看进度。',
  },
  {
    keys: ['投票', '方案', '改造'],
    answer: '在「我的」-「参与投票」查看开放方案，进入详情后可赞同或反对并留言。',
  },
  {
    keys: ['演示', '数据', '没有数据', '暂无'],
    answer: '拖动地图对准位置即可分析；若 500 米内无街景采样，会提示距最近数据距离，可点「前往最近有数据的区域」。',
  },
  {
    keys: ['定位', 'gps', '位置'],
    answer: '点击顶栏定位钮获取 GPS；定位失败时请拖动地图十字准心选点，松手后自动分析。',
  },
  {
    keys: ['500', '范围', '米'],
    answer: '「附近」为 500 米分析圈；「生活圈」为更大步行圈，两页可共享同一查询中心。',
  },
]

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

export function replyForMessage(text: string, routePath: string) {
  const q = text.trim().toLowerCase()
  if (!q) return '请输入你想了解的问题～'

  if (/你好|您好|嗨|hello|hi/.test(q)) {
    return greetingForRoute(routePath)
  }

  if (/谢谢|感谢/.test(q)) {
    return '不客气，有需要随时问我。也可以点下方常见问题快速了解。'
  }

  for (const item of FAQ) {
    if (item.keys.some((k) => text.includes(k))) {
      return item.answer
    }
  }

  return (
    '暂未匹配到相关问题，可以试试：\n' +
    '· 活力分怎么算的？\n' +
    '· 生活圈范围多大？\n' +
    '· 怎么提建议？\n' +
    '· 如何参与投票？'
  )
}

export function extractApiErrorMessage(error: unknown): string {
  const err = error as AxiosError<{ message?: string }> & { message?: string }
  const data = err.response?.data
  if (data && typeof data === 'object' && 'message' in data && data.message) {
    return String(data.message).trim()
  }
  return (err.message || '').trim()
}

/** AI 未配置 / 已关闭 / 流式已失败时，不再重复请求非流式接口 */
export function shouldSkipAiApiFallback(error: unknown): boolean {
  const err = error as AxiosError<{ message?: string }>
  const status = err.response?.status
  const msg = extractApiErrorMessage(error)

  if (status === 503) return true
  if (status === 401 || status === 429) return true
  if (msg.includes('SILICONFLOW') || msg.includes('未配置') || msg.includes('已关闭')) return true
  if (msg.includes('模型服务异常') || msg.includes('调用 AI 失败')) return true
  if (msg.includes('模型返回内容为空') || msg.includes('流式输出失败')) return true
  if (msg.includes('对话条数') || msg.includes('用户消息')) return true
  return false
}

export function isAiNotConfiguredError(error: unknown): boolean {
  const status = (error as AxiosError)?.response?.status
  const msg = extractApiErrorMessage(error)
  return (
    status === 503 ||
    msg.includes('未配置') ||
    msg.includes('SILICONFLOW') ||
    msg.includes('已关闭')
  )
}

/** 将 API 错误转为用户可读提示 */
export function formatAiError(error: unknown): string {
  const err = error as AxiosError<{ message?: string }>
  const status = err.response?.status
  const msg = extractApiErrorMessage(error)

  if (status === 401) return '登录已过期，请重新登录'
  if (status === 429) return msg || '请求过于频繁，请稍后再试'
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
    isFallback?: boolean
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
  '活力分怎么算的？',
  '生活圈范围多大？',
  '怎么提建议？',
  '如何参与投票？',
  '没有数据怎么办？',
]

export const CHAT_STORAGE_KEY = 'ai_chat_v1'
