import SockJS from 'sockjs-client'
import { Client } from '@stomp/stompjs'

let stompClient = null

export const wsService = {
  /**
   * 连接 WebSocket 服务器
   */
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
  
  /**
   * 订阅公开聊天主题
   */
  subscribeToPublic(callback) {
    if (stompClient && stompClient.connected) {
      stompClient.subscribe('/topic/public', (message) => {
        callback(JSON.parse(message.body))
      })
    }
  },
  
  /**
   * 订阅客服请求主题
   */
  subscribeToAgentRequests(callback) {
    if (stompClient && stompClient.connected) {
      stompClient.subscribe('/topic/agent/requests', (message) => {
        callback(JSON.parse(message.body))
      })
    }
  },
  
  /**
   * 订阅用户专属消息
   */
  subscribeToUserQueue(userId, callback) {
    if (stompClient && stompClient.connected) {
      stompClient.subscribe(`/user/${userId}/queue/service`, (message) => {
        callback(JSON.parse(message.body))
      })
    }
  },
  
  /**
   * 发送消息
   */
  send(destination, message) {
    if (stompClient && stompClient.connected) {
      stompClient.send(destination, {}, JSON.stringify(message))
    }
  },
  
  /**
   * 断开连接
   */
  disconnect() {
    if (stompClient) {
      stompClient.deactivate()
      stompClient = null
    }
  }
}
