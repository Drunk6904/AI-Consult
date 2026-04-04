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
      const destination = `/user/${userId}/queue/service`
      const subscription = stompClient.subscribe(destination, (message) => {
        callback(JSON.parse(message.body))
      })
      subscriptions.set(destination, subscription)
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
