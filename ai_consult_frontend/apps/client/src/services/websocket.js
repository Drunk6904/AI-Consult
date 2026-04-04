import SockJS from 'sockjs-client'
import { Client } from '@stomp/stompjs'

let stompClient = null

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
      stompClient.subscribe('/topic/public', (message) => {
        callback(JSON.parse(message.body))
      })
    }
  },

  subscribeToAgentRequests(callback) {
    if (stompClient && stompClient.connected) {
      stompClient.subscribe('/topic/agent/requests', (message) => {
        callback(JSON.parse(message.body))
      })
    }
  },

  subscribeToUserQueue(userId, callback) {
    if (stompClient && stompClient.connected) {
      stompClient.subscribe(`/user/${userId}/queue/service`, (message) => {
        callback(JSON.parse(message.body))
      })
    }
  },

  subscribeToUserMessages(userId, callback) {
    if (stompClient && stompClient.connected) {
      stompClient.subscribe(`/user/${userId}/queue/messages`, (message) => {
        callback(JSON.parse(message.body))
      })
    }
  },

  subscribeToChatMessages(recordId, callback) {
    if (stompClient && stompClient.connected) {
      stompClient.subscribe(`/topic/chat/${recordId}/messages`, (message) => {
        callback(JSON.parse(message.body))
      })
    }
  },

  subscribeToAgentMessages(agentId, callback) {
    if (stompClient && stompClient.connected) {
      stompClient.subscribe(`/topic/agent/${agentId}/messages`, (message) => {
        callback(JSON.parse(message.body))
      })
    }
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

  disconnect() {
    if (stompClient) {
      stompClient.deactivate()
      stompClient = null
    }
  }
}
