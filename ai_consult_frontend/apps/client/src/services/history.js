import axios from 'axios'

const apiClient = axios.create({
  baseURL: '/api/v1/chat',
  headers: {
    'Content-Type': 'application/json'
  }
})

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

export const historyApi = {
  async getSessions(params = {}) {
    console.log('====== [History API] 获取会话列表 ======')
    console.log('请求参数:', params)
    
    try {
      const response = await apiClient.get('/sessions', { params })
      console.log('会话列表响应:', response.data)
      return response.data
    } catch (error) {
      console.error('====== [History API] 获取会话列表失败 ======')
      console.error('Status:', error.response?.status)
      console.error('响应数据:', error.response?.data)
      throw error
    }
  },

  async getSessionMessages(sessionId) {
    console.log('====== [History API] 获取会话详情 ======')
    console.log('会话ID:', sessionId)
    
    try {
      const response = await apiClient.get(`/sessions/${sessionId}/messages`)
      console.log('会话详情响应:', response.data)
      return response.data
    } catch (error) {
      console.error('====== [History API] 获取会话详情失败 ======')
      console.error('Status:', error.response?.status)
      console.error('响应数据:', error.response?.data)
      throw error
    }
  }
}
