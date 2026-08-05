<template>
  <div v-if="!hideFab" class="ai-assistant norem" :class="{ 'no-tabbar': !withTabbar }">
    <transition name="entry-fade">
      <button
        v-show="!panelOpen"
        type="button"
        class="assistant-entry"
        :class="{ compact: entryCompact, generating: isGenerating }"
        aria-label="打开城市孪生助手"
        @click="openPanel"
      >
        <span class="entry-icon">
          <van-icon name="guide-o" />
        </span>
        <span v-if="!entryCompact" class="entry-label">孪生助手</span>
      </button>
    </transition>

    <transition name="float-rise">
      <div v-show="panelOpen" class="float-shell" role="dialog" aria-label="城市孪生助手">
        <div class="float-panel">
          <header class="panel-head">
            <div class="head-gradient">
              <span class="deco d1" />
              <span class="deco d2" />
            </div>
            <div class="head-row">
              <div class="head-brand">
                <span class="brand-icon"><van-icon name="guide-o" /></span>
                <div>
                  <h3 class="brand-title">孪生助手</h3>
                  <p class="brand-desc">能帮你办事</p>
                </div>
              </div>
              <div class="head-actions">
                <button
                  v-if="displayMessages.length > 0"
                  type="button"
                  class="head-btn"
                  aria-label="清空对话"
                  @click="clearChat"
                >
                  <van-icon name="delete-o" />
                </button>
                <button type="button" class="head-btn" aria-label="收起" @click="panelOpen = false">
                  <van-icon name="arrow-down" />
                </button>
              </div>
            </div>
          </header>

          <div ref="messageListRef" class="message-scroll">
            <article v-if="showWelcome" class="welcome-card">
              <p class="welcome-title">{{ welcomeTitle }}</p>
              <p class="welcome-text">{{ welcomeText }}</p>
              <div class="shortcut-grid">
                <button
                  v-for="item in pageShortcuts"
                  :key="item.path"
                  type="button"
                  class="shortcut-item"
                  :class="{ active: route.path === item.path }"
                  @click="goPage(item.path)"
                >
                  <span class="shortcut-icon" :style="{ background: item.color }">
                    <van-icon :name="item.icon" color="#fff" />
                  </span>
                  <span class="shortcut-label">{{ item.label }}</span>
                </button>
              </div>
            </article>

            <transition-group name="msg-fade" tag="div" class="msg-list">
              <div
                v-for="msg in displayMessages"
                :key="msg.id"
                class="msg-block"
                :class="[msg.role, { 'is-tip': msg.isRouteTip }]"
              >
                <article v-if="msg.role === 'assistant'" class="reply-card">
                  <div class="reply-head">
                    <span class="reply-badge">
                      <van-icon name="bulb-o" />
                      助手
                    </span>
                    <span v-if="msg.isRouteTip" class="tip-tag">页面提示</span>
                    <span v-else-if="msg.isStopped" class="tip-tag stopped">已停止</span>
                  </div>
                  
                  <!-- 深度思考：类似 DeepSeek「已思考（用时 N 秒）」可折叠 -->
                  <div v-if="msg.reasoning" class="reasoning-section">
                    <button
                      type="button"
                      class="reasoning-toggle"
                      @click="toggleReasoning(msg.id)"
                    >
                      <van-icon name="bulb-o" size="14" class="reasoning-icon" />
                      <span class="reasoning-label">
                        {{
                          streaming && msg.id === streamMsgIdActive && !msg.content.trim()
                            ? '思考中…'
                            : msg.reasoningTime != null
                              ? `已思考（用时 ${msg.reasoningTime} 秒）`
                              : '已思考'
                        }}
                      </span>
                      <van-icon
                        :name="isReasoningExpanded(msg) ? 'arrow-up' : 'arrow-down'"
                        size="12"
                        class="reasoning-chevron"
                      />
                    </button>
                    <div v-show="isReasoningExpanded(msg)" class="reasoning-content">
                      <template
                        v-for="(block, bi) in msg.reasoningBlocks"
                        :key="`${msg.id}-r-${bi}`"
                      >
                        <p v-if="block.type === 'p'" class="reasoning-p">{{ block.text }}</p>
                        <ul v-else class="reasoning-ul">
                          <li>{{ block.text }}</li>
                        </ul>
                      </template>
                    </div>
                  </div>
                  
                  <!-- Agent 执行步骤 -->
                  <div
                    v-if="msg.chainSteps && msg.chainSteps.length > 0"
                    class="agent-chain-section"
                  >
                    <div class="chain-header">
                      <van-icon name="apps-o" size="14" />
                      <span class="chain-label">正在办事</span>
                    </div>
                    <div class="chain-steps">
                      <div 
                        v-for="step in msg.chainSteps" 
                        :key="step.step"
                        class="chain-step"
                        :class="getStepClass(step)"
                      >
                        <div class="step-icon">
                          <van-icon :name="getStepIcon(step)" size="14" />
                        </div>
                        <div class="step-content">
                          <div class="step-title">{{ step.title }}</div>
                          <div v-if="step.description" class="step-desc">{{ step.description }}</div>
                        </div>
                        <div v-if="step.status === 'done'" class="step-status">
                          <van-icon name="checked" size="14" />
                        </div>
                      </div>
                    </div>
                  </div>
                  
                  <div class="reply-body">
                    <p v-if="!msg.content.trim() && streaming && msg.id === streamMsgIdActive" class="reply-p reply-placeholder">
                      正在查询实时数据并生成回复…
                    </p>
                    <template
                      v-for="(block, bi) in msg.contentBlocks"
                      :key="`${msg.id}-c-${bi}`"
                    >
                      <p v-if="block.type === 'p'" class="reply-p">{{ block.text }}</p>
                      <ul v-else class="reply-ul">
                        <li>{{ block.text }}</li>
                      </ul>
                    </template>
                  </div>

                  <!-- 写操作确认卡：点确认才真正提交/投票/去拍照 -->
                  <div v-if="msg.confirmCard" class="confirm-card" :class="msg.confirmCard.status">
                    <div class="confirm-head">
                      <van-icon name="shield-o" size="16" />
                      <span>{{ msg.confirmCard.title }}</span>
                    </div>
                    <p class="confirm-summary">{{ msg.confirmCard.summary }}</p>
                    <p v-if="msg.confirmCard.resultText" class="confirm-result">
                      {{ msg.confirmCard.resultText }}
                    </p>
                    <div v-if="msg.confirmCard.status === 'pending'" class="confirm-actions">
                      <button
                        type="button"
                        class="confirm-btn ghost"
                        :disabled="confirmBusyId === msg.id"
                        @click="cancelConfirm(msg.id)"
                      >
                        取消
                      </button>
                      <button
                        type="button"
                        class="confirm-btn primary"
                        :disabled="confirmBusyId === msg.id"
                        @click="acceptConfirm(msg.id)"
                      >
                        {{ confirmBusyId === msg.id ? '处理中…' : confirmPrimaryLabel(msg.confirmCard) }}
                      </button>
                    </div>
                    <div v-else class="confirm-status-tag">
                      {{
                        msg.confirmCard.status === 'done'
                          ? '已完成'
                          : msg.confirmCard.status === 'cancelled'
                            ? '已取消'
                            : '未成功'
                      }}
                    </div>
                  </div>
                </article>
                <div v-else class="user-pill">{{ msg.content }}</div>
              </div>
            </transition-group>

            <article v-if="typing && !streaming" class="reply-card typing-card">
              <div class="typing-dots"><span /><span /><span /></div>
              <span class="typing-label">正在思考…</span>
            </article>
          </div>

          <section class="quick-section">
            <div class="quick-scroll">
              <button
                v-for="q in quickQuestions"
                :key="q"
                type="button"
                class="quick-chip"
                :disabled="isGenerating"
                @click="sendQuick(q)"
              >
                {{ q }}
              </button>
            </div>
          </section>

          <footer class="composer">
            <div class="composer-inner" :class="{ focused: inputFocused }">
              <van-field
                v-model="inputText"
                rows="1"
                autosize
                type="textarea"
                maxlength="300"
                placeholder="问我办事：查活力、提建议、投票、街拍…"
                class="composer-field"
                @focus="inputFocused = true"
                @blur="inputFocused = false"
                @keypress.enter.prevent="sendUserMessage"
              />
              <button
                v-if="isGenerating"
                type="button"
                class="send-circle stop-circle"
                aria-label="停止生成"
                @click="stopGeneration"
              >
                <van-icon name="stop-circle-o" />
              </button>
              <button
                v-else
                type="button"
                class="send-circle"
                :class="{ ready: !!inputText.trim() }"
                :disabled="!inputText.trim()"
                aria-label="发送"
                @click="sendUserMessage"
              >
                <van-icon name="arrow-up" />
              </button>
            </div>
          </footer>
        </div>
      </div>
    </transition>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, nextTick, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from 'vant'
import { chatAiStream, type AiChainStep } from '@/api/aiStream'
import {
  greetingForRoute,
  greetingTitle,
  parseReplyBlocks,
  buildChatPayload,
  formatAiError,
  pageNameForRoute,
  isDetailRoute,
  QUICK_QUESTIONS,
  PAGE_SHORTCUTS,
  CHAT_STORAGE_KEY,
  needsMapPoint,
} from '@/utils/aiAssistant'
import { executeConfirmCard, handleAgentAction, type AgentConfirmCard } from '@/utils/agentActions'
import { createAiStreamSession, raceWithTimeout } from '@/utils/aiStreamSession'
import { storeToRefs } from 'pinia'
import { useLocationStore } from '@/stores/location'
import { useActiveMapQueryPoint } from '@/composables/mapQueryPointBridge'
import { DEFAULT_MAP_CENTER } from '@/constants/mapCenter'

const ENTRY_COMPACT_KEY = 'ai_entry_compact'
const MAX_MESSAGES = 24
const MAX_STORAGE_AGE_MS = 7 * 24 * 60 * 60 * 1000

function isDefaultMapCenter(lng: number, lat: number) {
  return (
    Math.abs(lng - DEFAULT_MAP_CENTER.lng) < 1e-5 &&
    Math.abs(lat - DEFAULT_MAP_CENTER.lat) < 1e-5
  )
}

interface UiMessage {
  id: string
  role: 'user' | 'assistant'
  content: string
  reasoning?: string
  reasoningTime?: number
  reasoningExpanded?: boolean
  time: number
  isRouteTip?: boolean
  isWelcome?: boolean
  isStopped?: boolean
  chainSteps?: AiChainStep[]
  confirmCard?: AgentConfirmCard
}

const route = useRoute()
const router = useRouter()
const { currentLocation, hasPickedLocation } = storeToRefs(useLocationStore())
/** 附近/生活圈地图当前查询点（与顶栏一致；优先于 store） */
const mapQueryPoint = useActiveMapQueryPoint()

/**
 * 助手请求用的坐标：优先地图查询点。
 * 仅默认城市中心且用户未主动选点（GPS/拖图/点选默认区）时不传，避免「假定位」。
 */
const resolveAssistantLocation = () => {
  const map = mapQueryPoint.value
  if (map) {
    const mapUsable = hasPickedLocation.value || !isDefaultMapCenter(map.lng, map.lat)
    if (mapUsable) {
      const title = map.title?.trim()
      const addressFromMap =
        title && title !== '地图选点' && title !== '当前位置' ? title : undefined
      return {
        lng: map.lng,
        lat: map.lat,
        address: addressFromMap || currentLocation.value.address || title || undefined,
      }
    }
  }
  if (hasPickedLocation.value) {
    return {
      lng: currentLocation.value.lng,
      lat: currentLocation.value.lat,
      address: currentLocation.value.address || undefined,
    }
  }
  return undefined
}

const hasUsableLocation = () => resolveAssistantLocation() != null

const panelOpen = ref(false)
const inputText = ref('')
const inputFocused = ref(false)
const typing = ref(false)
const streaming = ref(false)
let streamAbort: AbortController | null = null
let stopByUser = false
const messageListRef = ref<HTMLElement | null>(null)
const hasPendingTip = ref(false)
const quickQuestions = QUICK_QUESTIONS
const pageShortcuts = PAGE_SHORTCUTS
const confirmBusyId = ref<string | null>(null)

const entryCompact = ref(false)
try {
  entryCompact.value = !!localStorage.getItem(ENTRY_COMPACT_KEY)
} catch {
  entryCompact.value = false
}

let msgSeq = 0
const nextId = () => `m-${++msgSeq}-${Date.now()}`

const messages = ref<UiMessage[]>([])

const withTabbar = computed(() => !isDetailRoute(route.path))

/** 拍摄页全屏操作时隐藏；街拍历史 / AI 生图页保留入口 */
const hideFab = computed(
  () => route.path === '/photo' || route.path.endsWith('/photo')
)

const welcomeTitle = computed(() => greetingTitle(route.path))
const welcomeText = computed(() => greetingForRoute(route.path))

const showWelcome = computed(
  () => messages.value.length === 0 || messages.value.every((m) => m.isWelcome)
)

const displayMessages = computed(() =>
  messages.value
    .filter((m) => !m.isWelcome)
    .map((m) => ({
      ...m,
      contentBlocks: m.content ? parseReplyBlocks(m.content) : [],
      reasoningBlocks: m.reasoning ? parseReplyBlocks(m.reasoning) : [],
    }))
)

const isGenerating = computed(() => typing.value || streaming.value)

const streamMsgIdActive = ref<string | null>(null)

const isReasoningExpanded = (msg: { reasoningExpanded?: boolean }) => msg.reasoningExpanded !== false

const toggleReasoning = (id: string) => {
  const idx = messages.value.findIndex((m) => m.id === id)
  if (idx < 0) return
  const cur = messages.value[idx]
  cur.reasoningExpanded = !(cur.reasoningExpanded !== false)
}

const getStepClass = (step: AiChainStep) => {
  return {
    'step-thinking': step.status === 'thinking',
    'step-done': step.status === 'done',
    'step-tool': step.status === 'tool_call',
    'step-error': step.status === 'error',
  }
}

const getStepIcon = (step: AiChainStep) => {
  switch (step.status) {
    case 'thinking': return 'clock-o'
    case 'done': return 'success'
    case 'tool_call': return 'setting-o'
    case 'error': return 'warning-o'
    default: return 'info-o'
  }
}

const initWelcome = () => {
  messages.value = [
    {
      id: nextId(),
      role: 'assistant',
      content: '',
      time: Date.now(),
      isWelcome: true,
    },
  ]
}

const loadStoredChat = () => {
  try {
    const raw = localStorage.getItem(CHAT_STORAGE_KEY)
    if (!raw) return false
    const data = JSON.parse(raw) as {
      messages?: UiMessage[]
      savedAt?: number
    }
    if (!data.messages?.length) return false
    if (data.savedAt && Date.now() - data.savedAt > MAX_STORAGE_AGE_MS) {
      localStorage.removeItem(CHAT_STORAGE_KEY)
      return false
    }
    messages.value = data.messages.map((m) => {
      if (m.confirmCard?.status === 'pending') {
        return {
          ...m,
          confirmCard: {
            ...m.confirmCard,
            status: 'cancelled' as const,
            resultText: '会话恢复后需重新发起确认',
          },
        }
      }
      return m
    })
    return true
  } catch {
    return false
  }
}

const persistChat = () => {
  try {
    const normal = messages.value.filter((m) => !m.isWelcome)
    if (normal.length === 0) {
      localStorage.removeItem(CHAT_STORAGE_KEY)
      return
    }
    localStorage.setItem(
      CHAT_STORAGE_KEY,
      JSON.stringify({
        messages: normal,
        savedAt: Date.now(),
      })
    )
  } catch {
    /* ignore */
  }
}

if (!loadStoredChat()) {
  initWelcome()
}

watch(messages, persistChat, { deep: true })

watch(panelOpen, (open) => {
  if (open) {
    scrollToBottom()
  }
  // 收起面板不中断生成，避免误关丢回复；仅「停止」按钮会 abort
})

const markStreamStopped = (streamMsgId: string) => {
  const idx = messages.value.findIndex((m) => m.id === streamMsgId)
  if (idx >= 0 && messages.value[idx].content.trim()) {
    messages.value[idx].isStopped = true
  }
}

const stopGeneration = () => {
  if (!isGenerating.value) return
  stopByUser = true
  streamAbort?.abort()
}

const scrollToBottom = () => {
  nextTick(() => {
    const el = messageListRef.value
    if (el) el.scrollTop = el.scrollHeight
  })
}

watch(
  () => route.path,
  (path, oldPath) => {
    if (path === oldPath) return
    if (panelOpen.value) {
      pushLocalReply(
        `你已进入${pageNameForRoute(path)}。${greetingForRoute(path)}`,
        true
      )
    } else {
      hasPendingTip.value = true
    }
  }
)

const trimMessages = () => {
  const normal = messages.value.filter((m) => !m.isWelcome)
  if (normal.length <= MAX_MESSAGES) return
  const drop = normal.length - MAX_MESSAGES
  let removed = 0
  messages.value = messages.value.filter((m) => {
    if (m.isWelcome) return true
    if (removed < drop && !m.isRouteTip) {
      removed++
      return false
    }
    return true
  })
}

const openPanel = () => {
  panelOpen.value = true
  if (hasPendingTip.value) {
    hasPendingTip.value = false
    pushLocalReply(
      `你已进入${pageNameForRoute(route.path)}。${greetingForRoute(route.path)}`,
      true
    )
  } else {
    hasPendingTip.value = false
  }
  try {
    localStorage.setItem(ENTRY_COMPACT_KEY, '1')
    entryCompact.value = true
  } catch {
    /* ignore */
  }
  scrollToBottom()
}

const clearChat = () => {
  if (isGenerating.value) {
    stopByUser = true
    streamAbort?.abort()
  }
  initWelcome()
  try {
    localStorage.removeItem(CHAT_STORAGE_KEY)
  } catch {
    /* ignore */
  }
  showToast('已清空对话')
}

const goPage = (path: string) => {
  panelOpen.value = false
  router.push(path)
}

const pushLocalReply = (text: string, isRouteTip = false) => {
  messages.value.push({
    id: nextId(),
    role: 'assistant',
    content: text,
    time: Date.now(),
    isRouteTip,
  })
  trimMessages()
  scrollToBottom()
}

const removeMessageById = (id: string) => {
  messages.value = messages.value.filter((m) => m.id !== id)
}

const isRateLimited = (err: unknown) => {
  const status = (err as { response?: { status?: number } })?.response?.status
  return status === 429
}

/** fetch AbortError 或 axios 取消 */
const isAborted = (err: unknown) => {
  const e = err as Error & { code?: string }
  return (
    e?.name === 'AbortError' ||
    e?.code === 'ERR_CANCELED' ||
    e?.message === 'canceled'
  )
}

const pushRateLimitReply = (hint: string) => {
  messages.value.push({
    id: nextId(),
    role: 'assistant',
    content: hint,
    time: Date.now(),
  })
}

const STREAM_TIMEOUT_MS = 90000
const EMPTY_STREAM_FALLBACK =
  '已完成操作。若页面已跳转，可直接继续使用；需要说明可再问我一句。'

const fetchAiReply = async (_userText: string) => {
  streamAbort?.abort()
  streamAbort = new AbortController()
  stopByUser = false
  streamMsgIdActive.value = null

  typing.value = true
  streaming.value = false
  scrollToBottom()

  const payloadMessages = buildChatPayload(messages.value)
  if (payloadMessages.length === 0) {
    typing.value = false
    showToast('请先输入问题')
    return
  }

  const payload = {
    routePath: route.path,
    messages: payloadMessages,
    // 优先用地图页查询点（与顶栏「当前位置」一致），避免 store 与地图不同步
    currentLocation: resolveAssistantLocation(),
  }

  const streamMsgId = nextId()
  streamMsgIdActive.value = streamMsgId

  const session = createAiStreamSession({
    messages,
    streamMsgId,
    onScroll: scrollToBottom,
    onStarted: () => {
      typing.value = false
      streaming.value = true
    },
  })

  try {
    const streamPromise = chatAiStream(
      payload,
      {
        onReasoning: (chunk) => session.appendReasoning(chunk),
        onAnswer: (chunk) => session.appendAnswer(chunk),
        onAction: (action) => {
          handleAgentAction(action, router, (card) => {
            session.setConfirmCard(card)
            // 写入文本，保证多轮历史里保留「拟办」上下文（payload 不会进 buildChatPayload）
            session.ensureFallbackContent(`已拟好待确认：${card.title}。${card.summary}`)
          })
        },
        onChainStep: (step) => session.upsertChainStep(step),
        onDone: () => session.markDone(),
      },
      streamAbort.signal
    )

    await raceWithTimeout(streamPromise, STREAM_TIMEOUT_MS, () => streamAbort?.abort())

    session.ensureFallbackContent(EMPTY_STREAM_FALLBACK)
    if (!session.started) {
      throw new Error('empty stream')
    }
  } catch (err) {
    if (isAborted(err)) {
      if (stopByUser) {
        if (session.started) markStreamStopped(streamMsgId)
        else removeMessageById(streamMsgId)
        showToast('已停止生成')
      }
      stopByUser = false
      return
    }
    if (!session.started) removeMessageById(streamMsgId)

    if (isRateLimited(err)) {
      const hint = formatAiError(err)
      showToast(hint)
      pushRateLimitReply(hint)
      return
    }

    const hint = formatAiError(err)
    showToast(hint)
    if (!session.started) {
      messages.value.push({
        id: nextId(),
        role: 'assistant',
        content: hint,
        time: Date.now(),
      })
    }
  } finally {
    typing.value = false
    streaming.value = false
    streamMsgIdActive.value = null
    streamAbort = null
    trimMessages()
    scrollToBottom()
  }
}

const confirmPrimaryLabel = (card: AgentConfirmCard) => {
  if (card.confirmType === 'submit_feedback') return '确认提交'
  if (card.confirmType === 'submit_vote') return '确认投票'
  if (card.confirmType === 'open_photo') return '去拍摄'
  return '确认'
}

const cancelConfirm = (msgId: string) => {
  const idx = messages.value.findIndex((m) => m.id === msgId)
  if (idx < 0 || !messages.value[idx].confirmCard) return
  messages.value[idx].confirmCard = {
    ...messages.value[idx].confirmCard!,
    status: 'cancelled',
    resultText: '已取消，未向服务器提交',
  }
  showToast('已取消')
}

const acceptConfirm = async (msgId: string) => {
  const idx = messages.value.findIndex((m) => m.id === msgId)
  if (idx < 0 || !messages.value[idx].confirmCard) return
  const card = messages.value[idx].confirmCard!
  if (card.status !== 'pending' || confirmBusyId.value) return

  confirmBusyId.value = msgId
  try {
    const next = await executeConfirmCard(card, router)
    const i = messages.value.findIndex((m) => m.id === msgId)
    if (i >= 0) messages.value[i].confirmCard = next
  } finally {
    confirmBusyId.value = null
    scrollToBottom()
  }
}

const sendUserMessage = async () => {
  const text = inputText.value.trim()
  if (!text || isGenerating.value) return

  messages.value.push({
    id: nextId(),
    role: 'user',
    content: text,
    time: Date.now(),
  })
  inputText.value = ''
  trimMessages()
  scrollToBottom()

  if (needsMapPoint(text) && !hasUsableLocation()) {
    pushLocalReply(
      '请先到「附近」页在地图上选点（或开启定位），再问活力、设施或反馈相关问题。点下方「附近」即可前往。'
    )
    showToast('请先到附近页选点')
    return
  }

  await fetchAiReply(text)
}

const sendQuick = (q: string) => {
  if (isGenerating.value) return
  inputText.value = q
  sendUserMessage()
}
</script>

<style scoped>
.ai-assistant {
  pointer-events: none;
}

.assistant-entry {
  pointer-events: auto;
  position: fixed;
  right: 14px;
  bottom: calc(var(--app-tabbar-reserve) + 14px);
  z-index: 600;
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 12px 8px 8px;
  border: none;
  border-radius: 22px;
  background: rgba(255, 255, 255, 0.98);
  box-shadow: 0 4px 18px rgba(15, 40, 90, 0.16);
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s, padding 0.25s, width 0.25s, height 0.25s;
}

.assistant-entry.compact {
  padding: 0;
  width: 48px;
  height: 48px;
  border-radius: 50%;
  justify-content: center;
}

.assistant-entry:active {
  transform: scale(0.96);
}

.assistant-entry.generating .entry-icon {
  animation: entry-pulse 1.2s ease-in-out infinite;
}

@keyframes entry-pulse {
  0%,
  100% {
    box-shadow: 0 0 0 0 rgba(10, 95, 212, 0.45);
  }
  50% {
    box-shadow: 0 0 0 8px rgba(10, 95, 212, 0);
  }
}

.entry-icon {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: linear-gradient(155deg, #0a5fd4, #3aa1ff);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 17px;
  flex-shrink: 0;
}

.assistant-entry.compact .entry-icon {
  width: 48px;
  height: 48px;
  font-size: 20px;
}

.entry-label {
  font-size: 13px;
  font-weight: 600;
  color: #323233;
  padding-right: 4px;
}

.entry-dot {
  position: absolute;
  top: 4px;
  right: 4px;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #ee0a24;
  border: 2px solid #fff;
}

.assistant-entry.compact .entry-dot {
  top: 2px;
  right: 2px;
}

.entry-fade-enter-active,
.entry-fade-leave-active {
  transition: opacity 0.22s ease, transform 0.22s ease;
}

.entry-fade-enter-from,
.entry-fade-leave-to {
  opacity: 0;
  transform: translateY(10px) scale(0.92);
}

/* 右下角半屏迷你浮窗，不铺全屏遮罩 */
.float-shell {
  pointer-events: auto;
  position: fixed;
  right: 10px;
  bottom: calc(var(--app-tabbar-reserve) + 14px);
  z-index: 650;
  width: min(380px, calc(100vw - 20px));
  height: min(50vh, 400px);
  max-height: calc(100vh - 120px);
}

.float-rise-enter-active,
.float-rise-leave-active {
  transition: opacity 0.24s ease, transform 0.24s ease;
}

.float-rise-enter-from,
.float-rise-leave-to {
  opacity: 0;
  transform: translateY(16px) scale(0.96);
}

.float-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #eef1f6;
  border-radius: 18px;
  overflow: hidden;
  box-shadow: 0 8px 32px rgba(15, 35, 80, 0.22);
  border: 1px solid rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(12px);
}

.panel-head {
  position: relative;
  flex-shrink: 0;
  overflow: hidden;
  background: #fff;
}

.head-gradient {
  position: absolute;
  inset: 0;
  background: linear-gradient(155deg, #0a5fd4 0%, #1989fa 38%, #6eb6ff 100%);
  opacity: 0.08;
  pointer-events: none;
}

.head-gradient .deco {
  position: absolute;
  border-radius: 50%;
  background: #1989fa;
  opacity: 0.12;
}

.head-gradient .deco.d1 {
  width: 90px;
  height: 90px;
  top: -40px;
  right: -20px;
}

.head-gradient .deco.d2 {
  width: 60px;
  height: 60px;
  bottom: -30px;
  left: -10px;
}

.head-row {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 10px 12px;
}

.head-brand {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.brand-icon {
  width: 36px;
  height: 36px;
  border-radius: 11px;
  background: linear-gradient(155deg, #0a5fd4, #1989fa, #5eb3ff);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  flex-shrink: 0;
  box-shadow: 0 3px 10px rgba(25, 137, 250, 0.3);
}

.brand-title {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  color: #323233;
}

.brand-desc {
  margin: 1px 0 0;
  font-size: 10px;
  color: #969799;
}

.head-actions {
  display: flex;
  gap: 6px;
  flex-shrink: 0;
}

.head-btn {
  width: 32px;
  height: 32px;
  border: none;
  border-radius: 50%;
  background: #f2f3f5;
  color: #646566;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  cursor: pointer;
}

.head-btn:active {
  background: #e8e8e8;
}

.message-scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 10px 10px 4px;
  -webkit-overflow-scrolling: touch;
}

.welcome-card {
  background: #fff;
  border-radius: 12px;
  padding: 12px;
  margin-bottom: 8px;
  box-shadow: 0 2px 10px rgba(15, 40, 90, 0.06);
  border: 1px solid rgba(25, 137, 250, 0.08);
}

.welcome-title {
  margin: 0 0 4px;
  font-size: 14px;
  font-weight: 600;
  color: #323233;
}

.welcome-text {
  margin: 0 0 10px;
  font-size: 12px;
  line-height: 1.5;
  color: #646566;
}

.shortcut-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 6px;
}

.shortcut-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  padding: 8px 2px;
  border: none;
  border-radius: 10px;
  background: #f7f8fa;
  cursor: pointer;
}

.shortcut-item.active {
  background: #ecf5ff;
  box-shadow: inset 0 0 0 1px rgba(25, 137, 250, 0.35);
}

.shortcut-icon {
  width: 30px;
  height: 30px;
  border-radius: 9px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
}

.shortcut-label {
  font-size: 10px;
  font-weight: 500;
  color: #646566;
}

.shortcut-item.active .shortcut-label {
  color: #1989fa;
  font-weight: 600;
}

.msg-block {
  margin-bottom: 8px;
}

.msg-block.user {
  display: flex;
  justify-content: flex-end;
}

.msg-fade-enter-active {
  transition: opacity 0.24s ease, transform 0.24s ease;
}

.msg-fade-enter-from {
  opacity: 0;
  transform: translateY(6px);
}

.user-pill {
  max-width: 88%;
  padding: 8px 12px;
  font-size: 13px;
  line-height: 1.45;
  color: #fff;
  background: linear-gradient(135deg, #1989fa, #3aa1ff);
  border-radius: 12px 12px 4px 12px;
  box-shadow: 0 2px 8px rgba(25, 137, 250, 0.25);
  white-space: pre-wrap;
  word-break: break-word;
}

.reply-card {
  background: #fff;
  border-radius: 12px;
  padding: 10px 12px;
  box-shadow: 0 1px 8px rgba(0, 0, 0, 0.04);
  border-left: 3px solid #1989fa;
}

.msg-block.is-tip .reply-card {
  border-left-color: #69b9ff;
  background: linear-gradient(90deg, #f5faff 0%, #fff 28%);
}

.reply-head {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 6px;
}

.reply-badge {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 10px;
  font-weight: 600;
  color: #1989fa;
  background: #ecf5ff;
  padding: 2px 7px;
  border-radius: 6px;
}

.tip-tag {
  font-size: 10px;
  color: #1989fa;
  background: #ecf5ff;
  padding: 2px 7px;
  border-radius: 6px;
}

.tip-tag.stopped {
  color: #646566;
  background: #f2f3f5;
}

.reply-body {
  font-size: 13px;
  line-height: 1.6;
  color: #1a1a1a;
  font-weight: 400;
}

.confirm-card {
  margin-top: 10px;
  padding: 12px;
  border-radius: 12px;
  background: linear-gradient(180deg, #f0f7ff 0%, #fff 100%);
  border: 1px solid #c8e0ff;
}

.confirm-card.done {
  border-color: #b7eb8f;
  background: #f6ffed;
}

.confirm-card.cancelled,
.confirm-card.failed {
  border-color: #e5e5e5;
  background: #fafafa;
}

.confirm-head {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: 600;
  color: #1989fa;
  margin-bottom: 6px;
}

.confirm-summary {
  margin: 0;
  font-size: 12px;
  line-height: 1.5;
  color: #323233;
}

.confirm-result {
  margin: 8px 0 0;
  font-size: 12px;
  color: #07c160;
}

.confirm-card.failed .confirm-result {
  color: #ee0a24;
}

.confirm-card.cancelled .confirm-result {
  color: #969799;
}

.confirm-actions {
  display: flex;
  gap: 8px;
  margin-top: 12px;
}

.confirm-btn {
  flex: 1;
  height: 34px;
  border-radius: 17px;
  border: none;
  font-size: 13px;
  font-weight: 600;
}

.confirm-btn.ghost {
  background: #fff;
  color: #646566;
  border: 1px solid #dcdee0;
}

.confirm-btn.primary {
  background: linear-gradient(135deg, #4dabf7, #1989fa);
  color: #fff;
}

.confirm-btn:disabled {
  opacity: 0.55;
}

.confirm-status-tag {
  margin-top: 10px;
  font-size: 11px;
  color: #969799;
}

.reply-p {
  margin: 0 0 6px;
}

.reply-p:last-child {
  margin-bottom: 0;
}

.reply-placeholder {
  color: #969799;
  font-size: 12px;
}

.reply-ul {
  margin: 0 0 6px;
  padding-left: 16px;
}

.reply-ul li {
  margin-bottom: 3px;
}

/* 深度思考：DeepSeek 风格可折叠 */
.reasoning-section {
  margin-bottom: 10px;
}

.reasoning-toggle {
  display: flex;
  align-items: center;
  gap: 6px;
  width: 100%;
  padding: 0;
  border: none;
  background: transparent;
  color: #646566;
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  text-align: left;
}

.reasoning-icon {
  color: #7c5cfc;
}

.reasoning-label {
  flex: 1;
  font-weight: 500;
}

.reasoning-chevron {
  color: #c8c9cc;
}

.reasoning-content {
  margin-top: 8px;
  padding: 0 0 2px 10px;
  border-left: 2px solid #e8e8e8;
  font-size: 12px;
  line-height: 1.65;
  color: #8c8c8c;
  max-height: 220px;
  overflow-y: auto;
}

.reasoning-p {
  margin: 0 0 6px;
}

.reasoning-p:last-child {
  margin-bottom: 0;
}

.reasoning-ul {
  margin: 0 0 6px;
  padding-left: 14px;
}

.reasoning-ul li {
  margin-bottom: 2px;
}

/* Agent 思考链区域样式 */
.agent-chain-section {
  margin-bottom: 10px;
  padding: 10px 12px;
  background: linear-gradient(135deg, rgba(25,137,250,0.05) 0%, rgba(110,187,255,0.05) 100%);
  border-radius: 10px;
  border: 1px solid rgba(25,137,250,0.15);
}

.chain-header {
  display: flex;
  align-items: center;
  gap: 5px;
  margin-bottom: 10px;
  color: #1989fa;
  font-size: 12px;
  font-weight: 600;
}

.chain-label {
  font-weight: 600;
}

.chain-steps {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.chain-step {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 8px 10px;
  background: rgba(255,255,255,0.9);
  border-radius: 8px;
  border: 1px solid rgba(220,220,220,0.6);
  transition: all 0.3s ease;
}

.chain-step.step-thinking {
  border-color: rgba(25,137,250,0.4);
  background: linear-gradient(135deg, rgba(25,137,250,0.08) 0%, rgba(110,187,255,0.05) 100%);
  animation: pulse-think 1.5s ease-in-out infinite;
}

.chain-step.step-done {
  border-color: rgba(7,193,96,0.35);
  background: rgba(240,255,248,0.8);
}

.chain-step.step-tool {
  border-color: rgba(237,106,12,0.35);
  background: linear-gradient(135deg, rgba(255,151,107,0.1) 0%, rgba(237,106,12,0.05) 100%);
}

.chain-step.step-error {
  border-color: rgba(238,10,36,0.35);
  background: rgba(255,240,240,0.8);
}

@keyframes pulse-think {
  0%, 100% {
    box-shadow: 0 0 0 0 rgba(25,137,250,0.15);
  }
  50% {
    box-shadow: 0 0 0 4px rgba(25,137,250,0.1);
  }
}

.step-icon {
  flex-shrink: 0;
  width: 26px;
  height: 26px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background: rgba(25,137,250,0.15);
  color: #1989fa;
}

.step-thinking .step-icon {
  background: rgba(25,137,250,0.18);
  color: #1989fa;
}

.step-done .step-icon {
  background: rgba(7,193,96,0.18);
  color: #07c160;
}

.step-tool .step-icon {
  background: rgba(237,106,12,0.18);
  color: #ed6a0c;
}

.step-error .step-icon {
  background: rgba(238,10,36,0.18);
  color: #ee0a24;
}

.step-content {
  flex: 1;
  min-width: 0;
}

.step-title {
  font-size: 12px;
  font-weight: 600;
  color: #323233;
  margin-bottom: 2px;
}

.step-desc {
  font-size: 11px;
  color: #8a8b8d;
  line-height: 1.4;
}

.step-status {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #07c160;
}

.typing-card {
  display: flex;
  align-items: center;
  gap: 8px;
}

.typing-dots {
  display: flex;
  gap: 4px;
}

.typing-dots span {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: #1989fa;
  animation: dot-wave 1s ease-in-out infinite;
}

.typing-dots span:nth-child(2) {
  animation-delay: 0.12s;
}

.typing-dots span:nth-child(3) {
  animation-delay: 0.24s;
}

.typing-label {
  font-size: 11px;
  color: #969799;
}

@keyframes dot-wave {
  0%,
  80%,
  100% {
    transform: translateY(0);
    opacity: 0.35;
  }
  40% {
    transform: translateY(-3px);
    opacity: 1;
  }
}

.quick-section {
  flex-shrink: 0;
  padding: 6px 0 4px;
  background: #eef1f6;
}

.quick-scroll {
  display: flex;
  gap: 6px;
  overflow-x: auto;
  padding: 0 10px;
  scrollbar-width: none;
}

.quick-scroll::-webkit-scrollbar {
  display: none;
}

.quick-chip {
  flex-shrink: 0;
  border: none;
  background: #fff;
  color: #323233;
  font-size: 11px;
  padding: 6px 11px;
  border-radius: 14px;
  box-shadow: 0 1px 6px rgba(0, 0, 0, 0.05);
  cursor: pointer;
}

.quick-chip:disabled {
  opacity: 0.5;
}

.composer {
  flex-shrink: 0;
  padding: 6px 8px 8px;
  background: #fff;
  border-top: 1px solid #ebedf0;
}

.composer-inner {
  display: flex;
  align-items: flex-end;
  gap: 6px;
  padding: 4px 4px 4px 12px;
  background: #f7f8fa;
  border-radius: 20px;
  border: 1px solid #ebedf0;
  transition: border-color 0.2s, box-shadow 0.2s;
}

.composer-inner.focused {
  border-color: rgba(25, 137, 250, 0.45);
  box-shadow: 0 0 0 2px rgba(25, 137, 250, 0.1);
  background: #fff;
}

.composer-field {
  flex: 1;
  padding: 0;
  background: transparent;
}

.composer-inner :deep(.van-field__body) {
  padding: 3px 0;
}

.composer-inner :deep(.van-field__control) {
  font-size: 13px;
  line-height: 1.4;
  max-height: 56px;
}

.send-circle {
  width: 32px;
  height: 32px;
  border: none;
  border-radius: 50%;
  flex-shrink: 0;
  background: #dcdee0;
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  transition: background 0.2s;
}

.send-circle.ready {
  background: linear-gradient(145deg, #1989fa, #3aa1ff);
}

.send-circle.stop-circle {
  background: linear-gradient(145deg, #ee0a24, #ff6b6b);
  box-shadow: 0 2px 8px rgba(238, 10, 36, 0.28);
}

.send-circle:disabled {
  opacity: 0.5;
}

/* 详情页无底部 Tabbar，入口与浮窗贴底 */
.ai-assistant.no-tabbar .assistant-entry {
  bottom: calc(12px + env(safe-area-inset-bottom, 0px));
}

.ai-assistant.no-tabbar .float-shell {
  bottom: calc(12px + env(safe-area-inset-bottom, 0px));
  height: min(56vh, 440px);
}
</style>
