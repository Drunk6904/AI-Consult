import SockJS from 'sockjs-client'
import { Client } from '@stomp/stompjs'

let stompClient = null
const subscriptions = new Map()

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

  subscribeToPublic(callback) {
    if (stompClient && stompClient.connected) {
      const subscription = stompClient.subscribe('/topic/public', (message) => {
        callback(JSON.parse(message.body))
      })
      subscriptions.set('/topic/public', subscription)
    }
  },

  subscribeToAgentRequests(callback) {
    if (stompClient && stompClient.connected) {
      const subscription = stompClient.subscribe('/topic/agent/requests', (message) => {
        callback(JSON.parse(message.body))
      })
      subscriptions.set('/topic/agent/requests', subscription)
    }
  },

  subscribeToUserQueue(userId, callback) {
    if (stompClient && stompClient.connected) {
      const destination = `/topic/user/${userId}/service`
      console.log('[WebSocket] 开始订阅用户队列:', destination)
      
      const subscription = stompClient.subscribe(destination, (message) => {
        console.log('✅ [WebSocket] 收到用户队列消息！')
        console.log('消息内容:', message)
        console.log('消息体:', message.body)
        try {
          const parsed = JSON.parse(message.body)
          console.log('解析后的数据:', parsed)
          callback(parsed)
        } catch (e) {
          console.error('解析消息失败:', e)
        }
      })
      
      subscriptions.set(destination, subscription)
      console.log('[WebSocket] 订阅成功:', destination)
      console.log('[WebSocket] 订阅对象:', subscription)
      
      // 添加订阅确认：5 秒后检查是否收到消息
      setTimeout(() => {
        const sub = subscriptions.get(destination)
        if (sub) {
          console.log('[WebSocket] ✓ 订阅确认：', destination, '仍然活跃')
        } else {
          console.warn('[WebSocket] ✗ 订阅确认：', destination, '订阅已消失')
        }
      }, 5000)
      
      // 返回订阅信息用于测试
      return {
        destination,
        subscription,
        timestamp: Date.now()
      }
    } else {
      console.warn('[WebSocket] 无法订阅，连接未建立:', destination)
      return null
    }
  },
  
  /**
   * 测试接收：手动触发消息接收测试
   */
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
      console.log('提示：请确保已经调用了 subscribeToUserQueue()')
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
      console.log('订阅用户消息队列:', destination)
    }
  },

  subscribeToChatMessages(recordId, callback) {
    if (stompClient && stompClient.connected) {
      const destination = `/topic/chat/${recordId}/messages`
      const subscription = stompClient.subscribe(destination, (message) => {
        callback(JSON.parse(message.body))
      })
      subscriptions.set(destination, subscription)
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
    }
  },

  unsubscribe(destination) {
    if (subscriptions.has(destination)) {
      const subscription = subscriptions.get(destination)
      if (subscription) {
        subscription.unsubscribe()
        subscriptions.delete(destination)
        console.log('取消订阅:', destination)
      }
    }
  },

  unsubscribeChatMessages(recordId) {
    const destination = `/topic/chat/${recordId}/messages`
    this.unsubscribe(destination)
  },

  unsubscribeAll() {
    console.log('取消所有订阅')
    subscriptions.forEach((subscription, destination) => {
      if (subscription) {
        subscription.unsubscribe()
      }
    })
    subscriptions.clear()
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
    }
  }
}
