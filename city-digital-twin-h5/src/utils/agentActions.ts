import type { Router } from 'vue-router'
import { showToast } from 'vant'
import { submitFeedback, voteScenario } from '@/api'
import { useLocationStore } from '@/stores/location'
import { getAuthToken } from '@/utils/token'

export interface AgentActionEvent {
  type: 'action'
  name?: string
  path?: string
  query?: Record<string, string>
  lng?: number
  lat?: number
  confirmType?: string
  title?: string
  summary?: string
  payload?: Record<string, unknown>
}

export interface AgentConfirmCard {
  confirmType: string
  title: string
  summary: string
  payload: Record<string, unknown>
  status: 'pending' | 'done' | 'cancelled' | 'failed'
  resultText?: string
}

/** 将 SSE action 转为确认卡（写操作）或立即执行（导航） */
export function handleAgentAction(
  action: AgentActionEvent,
  router: Router,
  onConfirmCard: (card: AgentConfirmCard) => void
) {
  if (!action || action.type !== 'action') return

  if (action.name === 'confirm' && action.confirmType) {
    onConfirmCard({
      confirmType: action.confirmType,
      title: action.title || '请确认',
      summary: action.summary || '',
      payload: action.payload || {},
      status: 'pending',
    })
    return
  }

  executeNavigate(action, router)
}

export async function executeConfirmCard(
  card: AgentConfirmCard,
  router: Router
): Promise<AgentConfirmCard> {
  if (card.status !== 'pending') return card

  if (!getAuthToken()) {
    showToast('请先登录后再确认')
    router.push({ path: '/login', query: { redirect: router.currentRoute.value.fullPath } })
    return { ...card, status: 'failed', resultText: '需要登录' }
  }

  try {
    if (card.confirmType === 'submit_feedback') {
      return await runSubmitFeedback(card, router)
    }
    if (card.confirmType === 'submit_vote') {
      return await runSubmitVote(card, router)
    }
    if (card.confirmType === 'open_photo') {
      const path = String(card.payload.path || '/photo')
      showToast('正在打开随手拍')
      router.push(path)
      return { ...card, status: 'done', resultText: '已打开拍摄页，请拍照或选图' }
    }
    showToast('未知确认类型')
    return { ...card, status: 'failed', resultText: '未知操作' }
  } catch (e: unknown) {
    const msg =
      (e as { response?: { data?: { message?: string } }; message?: string })?.response?.data
        ?.message ||
      (e as { message?: string })?.message ||
      '操作失败'
    showToast(msg)
    return { ...card, status: 'failed', resultText: msg }
  }
}

async function runSubmitFeedback(card: AgentConfirmCard, router: Router): Promise<AgentConfirmCard> {
  const p = card.payload
  const category = String(p.category || '建议')
  const content = String(p.content || '').trim()
  const locationStore = useLocationStore()
  let lng = Number(p.lng)
  let lat = Number(p.lat)
  let address = p.address != null ? String(p.address) : locationStore.address

  // 后端标明缺位置时，禁止用未选点的默认中心误提交
  if (p.needLocation === true) {
    if (!locationStore.hasPickedLocation) {
      showToast('请先到附近页选点后再确认')
      router.push('/home')
      return { ...card, status: 'failed', resultText: '缺少位置，已打开附近页' }
    }
    lng = locationStore.lng
    lat = locationStore.lat
    address = address || locationStore.address
  } else if (!Number.isFinite(lng) || !Number.isFinite(lat) || (lng === 0 && lat === 0)) {
    if (!locationStore.hasPickedLocation) {
      showToast('缺少位置，请先到附近页选点')
      router.push('/home')
      return { ...card, status: 'failed', resultText: '缺少位置，已打开附近页' }
    }
    lng = locationStore.lng
    lat = locationStore.lat
  }

  if (!content) {
    return { ...card, status: 'failed', resultText: '反馈内容为空' }
  }
  if (!Number.isFinite(lng) || !Number.isFinite(lat)) {
    showToast('缺少位置，请先到附近页选点')
    router.push('/home')
    return { ...card, status: 'failed', resultText: '缺少位置，已打开附近页' }
  }

  await submitFeedback({
    lng,
    lat,
    content,
    type: category,
    address: address || undefined,
  })
  showToast('反馈已提交')
  return { ...card, status: 'done', resultText: '已提交，可在「我的反馈」查看进度' }
}

async function runSubmitVote(card: AgentConfirmCard, router: Router): Promise<AgentConfirmCard> {
  const scenarioId = Number(card.payload.scenarioId)
  const voteType = String(card.payload.voteType || 'agree') as 'agree' | 'disagree'
  const comment = card.payload.comment != null ? String(card.payload.comment) : undefined
  if (!scenarioId) {
    return { ...card, status: 'failed', resultText: '方案无效' }
  }
  await voteScenario({ scenarioId, voteType, comment })
  showToast(voteType === 'agree' ? '已赞同' : '已反对')
  router.push(`/scenario/${scenarioId}`)
  return { ...card, status: 'done', resultText: '投票成功' }
}

function executeNavigate(action: AgentActionEvent, router: Router) {
  const path = action.path || '/home'
  const query = { ...(action.query || {}) }

  if (action.lng != null && action.lat != null) {
    query.lng = String(action.lng)
    query.lat = String(action.lat)
    try {
      const locationStore = useLocationStore()
      locationStore.setLocation({
        lng: action.lng,
        lat: action.lat,
        address: query.title || '助手定位',
      })
    } catch {
      /* ignore */
    }
  }

  showToast(`正在打开${pathLabel(path)}`)
  router.push({ path, query })
}

function pathLabel(path: string) {
  if (path.includes('life-circle')) return '生活圈'
  if (path.includes('feedback')) return '提建议'
  if (path.includes('profile')) return '我的'
  if (path.includes('photo-history')) return '街拍 / AI 生图'
  if (path.includes('photo')) return '随手拍'
  if (path.includes('scenario')) return '方案详情'
  return '附近'
}
