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
   * 获取用户的转接记录
   */
  async getUserRecords() {
    const response = await apiClient.get('/records')
    return response.data
  }
}
