import { Client } from '@stomp/stompjs'

export class StompWebSocketService {
  private client: Client
  private onMessageCallback: ((data: any) => void) | null = null

  constructor(brokerURL: string) {
    this.client = new Client({
      brokerURL: brokerURL,
      reconnectDelay: 5000,
      heartbeatIncoming: 4000,
      heartbeatOutgoing: 4000,
      onConnect: () => {
        console.log('STOMP connected')
        // We will subscribe to a specific scenario when entering simulation mode
      },
      onStompError: (frame) => {
        console.error('Broker reported error: ' + frame.headers['message'])
        console.error('Additional details: ' + frame.body)
      },
    })
  }

  connect() {
    this.client.activate()
  }

  subscribeScenario(scenarioId: string) {
    if (this.client.connected) {
      this.client.subscribe(`/topic/simulation/${scenarioId}`, (message) => {
        if (this.onMessageCallback) {
          try {
            const data = JSON.parse(message.body)
            this.onMessageCallback(data)
          } catch (e) {
            console.error('Failed to parse STOMP message', e)
          }
        }
      })
    } else {
      console.warn('STOMP not connected yet. Wait for onConnect.')
    }
  }

  onMessage(callback: (data: any) => void) {
    this.onMessageCallback = callback
  }

  send(destination: string, data: any) {
    if (this.client.connected) {
      this.client.publish({ destination, body: JSON.stringify(data) })
    }
  }

  close() {
    this.client.deactivate()
  }
}

function resolveWsUrl(): string {
  const vEnv = import.meta.env as any
  if (vEnv && vEnv.VITE_WS_URL) {
    return vEnv.VITE_WS_URL
  }
  const proto = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
  return `${proto}//${window.location.host}/ws`
}

export const stompClient = new StompWebSocketService(resolveWsUrl())
