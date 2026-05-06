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
    console.log('====== [CustomerService 请求拦截器] ======')
    console.log('请求 URL:', config.url)
    console.log('请求方法:', config.method)
    console.log('BaseURL:', config.baseURL)
    console.log('完整 URL:', `${config.baseURL || ''}${config.url}`)
    console.log('Token 存在:', !!token)
    console.log('Token 值:', token ? token.substring(0, 20) + '...' : 'null')
    
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
      console.log('✓ Authorization header 已设置:', `Bearer ${token.substring(0, 20)}...`)
    } else {
      console.error('✗ 警告：Token 不存在，请求将失败')
    }
    console.log('==========================================')
    
    return config
  },
  error => {
    console.error('[CustomerService 拦截器错误]:', error)
    return Promise.reject(error)
  }
)

export const customerServiceApi = {
  /**
   * 请求人工客服
   */
  async requestAgent(reason, aiHistory = null) {
    const token = localStorage.getItem('token')
    console.log('====== [CustomerService.requestAgent] ======')
    console.log('调用时间:', new Date().toLocaleTimeString())
    console.log('当前页面路径:', window.location.pathname)
    console.log('Token 存在:', !!token)
    console.log('Token 值:', token ? token.substring(0, 20) + '...' : 'null')
    console.log('请求参数 reason:', reason)
    console.log('AI历史记录:', aiHistory ? '有' : '无')
    console.log('===========================================')

    try {
      console.log('开始发送 POST 请求...')
      const response = await apiClient.post('/request', { reason, aiHistory })
      console.log('✓ 请求成功:', response.data)
      return response.data
    } catch (error) {
      console.error('====== [CustomerService 请求失败] ======')
      console.error('✗ Status:', error.response?.status)
      console.error('✗ StatusText:', error.response?.statusText)
      console.error('请求 URL:', error.config?.url)
      console.error('完整请求 URL:', `${error.config?.baseURL || ''}${error.config?.url}`)
      console.error('请求头:', error.config?.headers)
      console.error('响应头:', error.response?.headers)
      console.error('响应数据:', error.response?.data)
      console.error('错误消息:', error.message)
      console.error('===========================================')
      throw error
    }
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
    const response = await apiClient.post('/message', { recordId, content, senderType })
    return response.data
  },
  
  /**
   * 用户主动离开人工客服会话
   */
  async leaveSession(recordId) {
    const response = await apiClient.post(`/leave/${recordId}`)
    return response.data
  },
  
  /**
   * 获取聊天记录
   */
  async getChatHistory(recordId) {
    const response = await apiClient.get(`/history/${recordId}`)
    return response.data
  },

  async getCurrentSession() {
    const response = await apiClient.get('/session/current')
    return response.data
  },

  async rejoinSession(recordId) {
    const response = await apiClient.post(`/rejoin/${recordId}`)
    return response.data
  },

  async getMyServiceRecords() {
    const response = await apiClient.get('/records')
    return response.data
  }
}
