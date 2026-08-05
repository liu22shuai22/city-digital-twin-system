import type { Ref } from 'vue'
import type { AiChainStep } from '@/api/aiStream'
import type { AgentConfirmCard } from '@/utils/agentActions'

export interface StreamUiMessage {
  id: string
  role: 'user' | 'assistant'
  content: string
  reasoning?: string
  time: number
  isRouteTip?: boolean
  isWelcome?: boolean
  isStopped?: boolean
  chainSteps?: AiChainStep[]
  confirmCard?: AgentConfirmCard
  reasoningTime?: number
  reasoningExpanded?: boolean
}

/**
 * 管理单次 SSE 会话中 assistant 消息的创建与增量更新，消除多个 on* 回调的复制粘贴。
 */
export function createAiStreamSession<T extends StreamUiMessage>(options: {
  messages: Ref<T[]>
  streamMsgId: string
  onScroll?: () => void
  onStarted?: () => void
}) {
  const { messages, streamMsgId, onScroll, onStarted } = options
  let started = false
  let reasoningContent = ''
  const startTime = Date.now()

  const ensureMessage = (patch: Partial<StreamUiMessage>) => {
    if (!started) {
      started = true
      onStarted?.()
      messages.value.push({
        id: streamMsgId,
        role: 'assistant',
        content: '',
        time: Date.now(),
        chainSteps: [],
        ...patch,
      } as T)
    } else {
      const idx = messages.value.findIndex((m) => m.id === streamMsgId)
      if (idx < 0) return
      const cur = messages.value[idx]
      if (patch.content != null) cur.content = (cur.content || '') + patch.content
      if (patch.reasoning != null) {
        cur.reasoning = (cur.reasoning || '') + patch.reasoning
      }
      if (patch.confirmCard != null) cur.confirmCard = patch.confirmCard
      if (patch.chainSteps != null) cur.chainSteps = patch.chainSteps
      if (patch.reasoningExpanded != null) cur.reasoningExpanded = patch.reasoningExpanded
      if (patch.reasoningTime != null) cur.reasoningTime = patch.reasoningTime
    }
    onScroll?.()
  }

  return {
    get started() {
      return started
    },
    get reasoningContent() {
      return reasoningContent
    },
    appendReasoning(chunk: string) {
      reasoningContent += chunk
      ensureMessage({
        reasoning: chunk,
        content: started ? undefined : '',
        reasoningExpanded: true,
      })
    },
    appendAnswer(chunk: string) {
      if (!started) {
        ensureMessage({
          content: chunk,
          reasoning: reasoningContent || undefined,
        })
      } else {
        ensureMessage({ content: chunk })
      }
    },
    setConfirmCard(card: AgentConfirmCard) {
      ensureMessage({ confirmCard: card, content: started ? undefined : '' })
    },
    upsertChainStep(step: AiChainStep) {
      if (!started) {
        ensureMessage({ chainSteps: [step], content: '' })
        return
      }
      const idx = messages.value.findIndex((m) => m.id === streamMsgId)
      if (idx < 0) return
      const steps = [...(messages.value[idx].chainSteps || [])]
      const existingIndex = steps.findIndex((s) => s.step === step.step)
      if (existingIndex >= 0) steps[existingIndex] = step
      else steps.push(step)
      messages.value[idx].chainSteps = steps
      onScroll?.()
    },
    markDone() {
      const idx = messages.value.findIndex((m) => m.id === streamMsgId)
      if (idx >= 0) {
        messages.value[idx].reasoningTime = Math.round((Date.now() - startTime) / 1000)
      }
    },
    ensureFallbackContent(text: string) {
      const idx = messages.value.findIndex((m) => m.id === streamMsgId)
      if (idx >= 0 && !messages.value[idx].content.trim()) {
        messages.value[idx].content = text
      }
    },
  }
}

export async function raceWithTimeout<T>(
  promise: Promise<T>,
  timeoutMs: number,
  onTimeout: () => void
): Promise<T> {
  let timer: ReturnType<typeof setTimeout> | undefined
  const timeoutPromise = new Promise<never>((_, reject) => {
    timer = setTimeout(() => {
      onTimeout()
      reject(new Error('stream timeout'))
    }, timeoutMs)
  })
  try {
    return await Promise.race([promise, timeoutPromise])
  } finally {
    if (timer) clearTimeout(timer)
  }
}
