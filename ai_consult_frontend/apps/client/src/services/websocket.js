import SockJS from 'sockjs-client'
import { Client } from '@stomp/stompjs'

let stompClient = null
const subscriptions = new Map()
const subscriptionMeta = new Map()
let onReconnectCallback = null

function resubscribeAll() {
  if (!stompClient || !stompClient.connected) return

  subscriptionMeta.forEach((meta, destination) => {
    if (subscriptions.has(destination)) return

    const subscription = stompClient.subscribe(destination, (message) => {
      try {
        const parsed = JSON.parse(message.body)
        meta.callback(parsed)
      } catch (e) {
        console.error('解析消息失败:', e)
      }
    })
    subscriptions.set(destination, subscription)
    console.log('[WebSocket] 重连后重新订阅:', destination)
  })
}

export const wsService = {
  connect(token) {
    return new Promise((resolve, reject) => {
      const socket = new SockJS('http://localhost:8080/ws')

      stompClient = new Client({
        webSocketFactory: () => socket,
        reconnectDelay: 5000,
        connectHeaders: {
          Authorization: `Bearer ${token}`
        }
      })

      stompClient.onConnect = (frame) => {
        console.log('WebSocket 连接成功:', frame)
        resubscribeAll()
        if (onReconnectCallback) {
          onReconnectCallback()
        }
        resolve(stompClient)
      }

      stompClient.onDisconnect = (frame) => {
        console.log('WebSocket 断开连接:', frame)
        subscriptions.clear()
      }

      stompClient.onStompError = (frame) => {
        console.error('WebSocket 错误:', frame)
        reject(new Error(frame.headers['message']))
      }

      stompClient.activate()
    })
  },

  onReconnect(callback) {
    onReconnectCallback = callback
  },

  subscribeToPublic(callback) {
    if (stompClient && stompClient.connected) {
      const destination = '/topic/public'
      const subscription = stompClient.subscribe(destination, (message) => {
        callback(JSON.parse(message.body))
      })
      subscriptions.set(destination, subscription)
      subscriptionMeta.set(destination, { callback })
    }
  },

  subscribeToAgentRequests(callback) {
    if (stompClient && stompClient.connected) {
      const destination = '/topic/agent/requests'
      const subscription = stompClient.subscribe(destination, (message) => {
        callback(JSON.parse(message.body))
      })
      subscriptions.set(destination, subscription)
      subscriptionMeta.set(destination, { callback })
    }
  },

  subscribeToUserQueue(userId, callback) {
    if (stompClient && stompClient.connected) {
      const destination = `/topic/user/${userId}/service`
      console.log('[WebSocket] 开始订阅用户队列:', destination)

      const subscription = stompClient.subscribe(destination, (message) => {
        console.log('[WebSocket] 收到用户队列消息:', message.body)
        try {
          const parsed = JSON.parse(message.body)
          callback(parsed)
        } catch (e) {
          console.error('解析消息失败:', e)
        }
      })

      subscriptions.set(destination, subscription)
      subscriptionMeta.set(destination, { callback, userId })
      console.log('[WebSocket] 订阅成功:', destination)

      return {
        destination,
        subscription,
        timestamp: Date.now()
      }
    } else {
      console.warn('[WebSocket] 无法订阅，连接未建立')
      return null
    }
  },

  testReceive(userId) {
    console.log('========== [WebSocket 测试] ==========')
    console.log('测试用户 ID:', userId)
    console.log('STOMP 连接状态:', stompClient?.connected)
    console.log('当前订阅数量:', subscriptions.size)
    console.log('订阅列表:', Array.from(subscriptions.keys()))

    const destination = `/topic/user/${userId}/service`
    const subscription = subscriptions.get(destination)

    if (subscription) {
      console.log('✓ 找到订阅:', destination)
      console.log('订阅 ID:', subscription.id)
    } else {
      console.warn('✗ 未找到订阅:', destination)
    }

    console.log('=====================================')

    return {
      connected: stompClient?.connected || false,
      subscriptionCount: subscriptions.size,
      subscriptions: Array.from(subscriptions.keys()),
      hasUserQueueSubscription: !!subscription
    }
  },

  subscribeToUserMessages(userId, callback) {
    if (stompClient && stompClient.connected) {
      const destination = `/user/${userId}/queue/messages`
      const subscription = stompClient.subscribe(destination, (message) => {
        callback(JSON.parse(message.body))
      })
      subscriptions.set(destination, subscription)
      subscriptionMeta.set(destination, { callback, userId })
      console.log('订阅用户消息队列:', destination)
    }
  },

  subscribeToChatMessages(recordId, callback) {
    if (stompClient && stompClient.connected) {
      const destination = `/topic/chat/${recordId}/messages`
      const subscription = stompClient.subscribe(destination, (message) => {
        try {
          const parsed = JSON.parse(message.body)
          callback(parsed)
        } catch (e) {
          console.error('解析聊天消息失败:', e)
        }
      })
      subscriptions.set(destination, subscription)
      subscriptionMeta.set(destination, { callback, recordId })
      console.log('订阅聊天消息:', destination)
    }
  },

  subscribeToAgentMessages(agentId, callback) {
    if (stompClient && stompClient.connected) {
      const destination = `/topic/agent/${agentId}/messages`
      const subscription = stompClient.subscribe(destination, (message) => {
        callback(JSON.parse(message.body))
      })
      subscriptions.set(destination, subscription)
      subscriptionMeta.set(destination, { callback, agentId })
    }
  },

  unsubscribe(destination) {
    if (subscriptions.has(destination)) {
      const subscription = subscriptions.get(destination)
      if (subscription) {
        subscription.unsubscribe()
      }
      subscriptions.delete(destination)
      subscriptionMeta.delete(destination)
      console.log('取消订阅:', destination)
    }
  },

  unsubscribeChatMessages(recordId) {
    const destination = `/topic/chat/${recordId}/messages`
    this.unsubscribe(destination)
  },

  unsubscribeUserQueue(userId) {
    const destination = `/topic/user/${userId}/service`
    this.unsubscribe(destination)
  },

  unsubscribeAll() {
    console.log('取消所有订阅')
    subscriptions.forEach((subscription) => {
      if (subscription) {
        subscription.unsubscribe()
      }
    })
    subscriptions.clear()
    subscriptionMeta.clear()
  },

  send(destination, message) {
    if (stompClient && stompClient.connected) {
      stompClient.publish({
        destination,
        body: JSON.stringify(message)
      })
    }
  },

  sendChatMessage(recordId, content, senderType, senderId) {
    if (stompClient && stompClient.connected) {
      stompClient.publish({
        destination: `/app/chat/send/${recordId}`,
        body: JSON.stringify({
          content,
          senderType,
          senderId
        })
      })
    }
  },

  isConnected() {
    return stompClient !== null && stompClient.connected
  },

  disconnect() {
    if (stompClient) {
      this.unsubscribeAll()
      stompClient.deactivate()
      stompClient = null
      onReconnectCallback = null
    }
  }
}
