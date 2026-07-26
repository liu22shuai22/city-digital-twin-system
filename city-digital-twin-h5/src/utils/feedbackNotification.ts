import { Client } from '@stomp/stompjs'
import { showNotify } from 'vant'
import { getUserInfo } from './token'
import router from '@/router'

let stompClient: Client | null = null
let currentSubscription: { unsubscribe: () => void } | null = null

function getWsUrl(): string {
  const protocol = location.protocol === 'https:' ? 'wss:' : 'ws:'
  return `${protocol}//${location.host}/ws`
}

export interface FeedbackNotification {
  feedbackId: number
  content: string
  status: string
  statusText: string
  message: string
  updatedAt: string
}

export function connectFeedbackNotification(): void {
  const userInfo = getUserInfo()
  if (!userInfo) {
    console.log('[FeedbackNotification] Not logged in, skip connecting')
    return
  }

  if (stompClient && stompClient.connected) {
    console.log('[FeedbackNotification] Already connected')
    return
  }

  stompClient = new Client({
    brokerURL: getWsUrl(),
    reconnectDelay: 5000,
    heartbeatIncoming: 4000,
    heartbeatOutgoing: 4000,
    onConnect: () => {
      console.log('[FeedbackNotification] STOMP connected')
      subscribeToUserFeedback(userInfo.userId)
    },
    onDisconnect: () => {
      console.log('[FeedbackNotification] STOMP disconnected')
    },
    onStompError: (frame) => {
      console.error('[FeedbackNotification] STOMP error:', frame)
    },
    onWebSocketError: (event) => {
      console.error('[FeedbackNotification] WebSocket error:', event)
    },
  })

  stompClient.activate()
}

function subscribeToUserFeedback(userId: number): void {
  if (!stompClient || !stompClient.connected) {
    console.warn('[FeedbackNotification] STOMP not connected, cannot subscribe')
    return
  }

  if (currentSubscription) {
    currentSubscription.unsubscribe()
    currentSubscription = null
  }

  const destination = `/topic/feedback/user/${userId}`
  console.log('[FeedbackNotification] Subscribing to:', destination)

  currentSubscription = stompClient.subscribe(destination, (message) => {
    try {
      const notification: FeedbackNotification = JSON.parse(message.body)
      console.log('[FeedbackNotification] Received:', notification)
      showFeedbackNotification(notification)
    } catch (e) {
      console.error('[FeedbackNotification] Failed to parse message:', e)
    }
  })
}

function showFeedbackNotification(notification: FeedbackNotification): void {
  showNotify({
    type: 'primary',
    message: notification.message,
    duration: 5000,
    onClick: () => {
      console.log('[FeedbackNotification] Notification clicked, feedbackId:', notification.feedbackId)
      if (notification.feedbackId) {
        router.push(`/feedback/${notification.feedbackId}`)
      }
    },
  })
}

export function disconnectFeedbackNotification(): void {
  if (currentSubscription) {
    currentSubscription.unsubscribe()
    currentSubscription = null
  }

  if (stompClient) {
    stompClient.deactivate()
    stompClient = null
  }

  console.log('[FeedbackNotification] Disconnected')
}