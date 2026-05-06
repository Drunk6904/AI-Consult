import axios from 'axios'

// 创建 axios 实例
const apiClient = axios.create({
  baseURL: '/api/v1/customer-service',
  headers: {
    'Content-Type': 'application/json'
  }
})

// 请求拦截器 - 添加 token
apiClient.interceptors.request.use(
  config => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  error => {
    return Promise.reject(error)
  }
)

export const customerServiceApi = {
  /**
   * 请求人工客服
   */
  async requestAgent(reason) {
    const response = await apiClient.post('/request', { reason })
    return response.data
  },
  
  /**
   * 客服抢单
   */
  async grabRequest(recordId) {
    const response = await apiClient.post(`/grab/${recordId}`)
    return response.data
  },
  
  /**
   * 获取待处理请求列表
   */
  async getPendingRequests() {
    const response = await apiClient.get('/requests/pending')
    return response.data
  },
  
  /**
   * 获取客服的进行中会话列表
   */
  async getMyRequests() {
    const response = await apiClient.get('/requests/my')
    return response.data
  },
  
  /**
   * 获取客服的历史会话列表
   */
  async getHistoryRequests() {
    const response = await apiClient.get('/requests/history')
    return response.data
  },
  
  /**
   * 获取用户的转接记录
   */
  async getUserRecords() {
    const response = await apiClient.get('/records')
    return response.data
  },

  /**
   * 发送消息
   */
  async sendMessage(recordId, content, senderType) {
    const response = await apiClient.post('/message', {
      recordId,
      content,
      senderType
    })
    return response.data
  },

  /**
   * 获取聊天记录
   */
  async getChatHistory(recordId) {
    const response = await apiClient.get(`/history/${recordId}`)
    return response.data
  },

  /**
   * 获取用户的所有历史记录（多轮转人工合并显示）
   */
  async getUserChatHistory(userId) {
    const response = await apiClient.get(`/history/user/${userId}`)
    return response.data
  },

  /**
   * 结束会话
   */
  async completeRequest(recordId) {
    const response = await apiClient.post(`/complete/${recordId}`)
    return response.data
  },

  /**
   * 标记消息为已读
   */
  async markAsRead(messageId) {
    const response = await apiClient.post(`/read/${messageId}`)
    return response.data
  },

  /**
   * 标记所有消息为已读
   */
  async markAllAsRead(recordId) {
    const response = await apiClient.post(`/read-all/${recordId}`)
    return response.data
  },

  /**
   * 更新客服状态
   */
  async updateAgentStatus(status) {
    const response = await apiClient.put('/agents/status', { status })
    return response.data
  },

  /**
   * 获取在线客服列表
   */
  async getOnlineAgents() {
    const response = await apiClient.get('/agents/online')
    return response.data
  },

  /**
   * 获取当前客服负载信息
   */
  async getAgentWorkload() {
    const response = await apiClient.get('/agents/workload')
    return response.data
  },

  /**
   * 转接会话
   */
  async transferSession(recordId, targetAgentId) {
    const response = await apiClient.post(`/transfer/${recordId}`, { targetAgentId })
    return response.data
  }
}
