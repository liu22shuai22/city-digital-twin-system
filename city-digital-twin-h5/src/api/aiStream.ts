import { getAuthToken } from '@/utils/token'
import type { AiChatRequestDto } from '@/api/types'
import type { AgentActionEvent } from '@/utils/agentActions'

export interface AiStreamEvent {
  type: 'reasoning' | 'answer' | 'done' | 'error' | 'heartbeat' | 'chain_step' | 'action'
  content?: string
  message?: string
  model?: string
  step?: number
  title?: string
  description?: string
  status?: string
  name?: string
  path?: string
  query?: Record<string, string>
  lng?: number
  lat?: number
  confirmType?: string
  summary?: string
  payload?: Record<string, unknown>
}

export interface AiChainStep {
  step: number
  title: string
  description: string
  status: 'thinking' | 'done' | 'tool_call' | 'error'
}

export interface AiStreamHandlers {
  onReasoning?: (text: string) => void
  onAnswer?: (text: string) => void
  onDone?: (model?: string) => void
  onChainStep?: (step: AiChainStep) => void
  onAction?: (action: AgentActionEvent) => void
}

const API_BASE = '/api'

function parseSseBlocks(buffer: string, handlers: AiStreamHandlers): string {
  const parts = buffer.split('\n\n')
  const rest = parts.pop() ?? ''

  for (const block of parts) {
    for (const line of block.split('\n')) {
      const trimmed = line.trim()
      if (!trimmed.startsWith('data:')) continue
      const json = trimmed.slice(5).trim()
      if (!json) continue
      let evt: AiStreamEvent
      try {
        evt = JSON.parse(json) as AiStreamEvent
      } catch {
        continue
      }
      if (evt.type === 'heartbeat') {
        continue
      }
      if (evt.type === 'action') {
        handlers.onAction?.({
          type: 'action',
          name: evt.name,
          path: evt.path,
          query: evt.query,
          lng: evt.lng,
          lat: evt.lat,
          confirmType: evt.confirmType,
          title: evt.title,
          summary: evt.summary,
          payload: evt.payload,
        })
      } else if (evt.type === 'chain_step' && evt.step !== undefined && evt.title && evt.status) {
        handlers.onChainStep?.({
          step: evt.step,
          title: evt.title,
          description: evt.description || '',
          status: evt.status as AiChainStep['status'],
        })
      } else if (evt.type === 'reasoning' && evt.content) {
        handlers.onReasoning?.(evt.content)
      } else if (evt.type === 'answer' && evt.content) {
        handlers.onAnswer?.(evt.content)
      } else if (evt.type === 'done') {
        handlers.onDone?.(evt.model)
      } else if (evt.type === 'error') {
        const msg = evt.message || '流式输出失败'
        const status =
          msg.includes('未配置') || msg.includes('已关闭') || msg.includes('SILICONFLOW')
            ? 503
            : 400
        throw { response: { status, data: { message: msg } } }
      }
    }
  }
  return rest
}

/** AI Agent 流式对话（SSE：工具步骤 + 客户端动作/确认卡 + 回答） */
export async function chatAiStream(
  data: AiChatRequestDto,
  handlers: AiStreamHandlers,
  signal?: AbortSignal
): Promise<void> {
  const token = getAuthToken()
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    Accept: 'text/event-stream',
  }
  if (token) {
    headers.Authorization = `Bearer ${token}`
  }

  const res = await fetch(`${API_BASE}/public/ai/chat/stream`, {
    method: 'POST',
    headers,
    body: JSON.stringify({
      routePath: data.routePath ?? '',
      messages: data.messages ?? [],
      currentLocation: data.currentLocation,
    }),
    signal,
  })

  if (!res.ok) {
    let message = res.statusText
    try {
      const body = (await res.json()) as { message?: string }
      if (body.message) message = body.message
    } catch {
      /* ignore */
    }
    throw { response: { status: res.status, data: { message } } }
  }

  const reader = res.body?.getReader()
  if (!reader) {
    throw { response: { status: 500, data: { message: '无法读取响应流' } } }
  }

  const decoder = new TextDecoder()
  let buffer = ''

  while (true) {
    const { done, value } = await reader.read()
    if (done) break
    buffer += decoder.decode(value, { stream: true })
    buffer = parseSseBlocks(buffer, handlers)
  }
  if (buffer.trim()) {
    parseSseBlocks(buffer + '\n\n', handlers)
  }
}
