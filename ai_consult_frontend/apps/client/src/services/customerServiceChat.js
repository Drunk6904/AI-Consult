import axios from 'axios'

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080'

const apiClient = axios.create({
  baseURL: `${API_BASE_URL}/api/v1/customer-service`,
  headers: {
    'Content-Type': 'application/json'
  }
})

apiClient.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => {
    return Promise.reject(error)
  }
)

export const customerServiceChatApi = {
  /**
   * 发送消息
   */
  sendMessage(recordId, content, senderType) {
    return apiClient.post('/message', {
      recordId,
      content,
      senderType
    }).then(res => res.data)
  },

  /**
   * 获取聊天记录
   */
  getChatHistory(recordId) {
    return apiClient.get(`/history/${recordId}`).then(res => res.data)
  },

  /**
   * 结束会话
   */
  completeRequest(recordId) {
    return apiClient.post(`/complete/${recordId}`).then(res => res.data)
  },

  /**
   * 标记消息为已读
   */
  markAsRead(messageId) {
    return apiClient.post(`/read/${messageId}`).then(res => res.data)
  },

  /**
   * 标记所有消息为已读
   */
  markAllAsRead(recordId) {
    return apiClient.post(`/read-all/${recordId}`).then(res => res.data)
  },

  /**
   * 获取用户的转接记录
   */
  getUserRecords() {
    return apiClient.get('/records').then(res => res.data)
  },

  /**
   * 批量保存 AI 历史消息
   */
  saveAiMessages(recordId, messages) {
    return apiClient.post('/ai-messages/batch', {
      recordId,
      messages
    }).then(res => res.data)
  }
}

export default customerServiceChatApi
