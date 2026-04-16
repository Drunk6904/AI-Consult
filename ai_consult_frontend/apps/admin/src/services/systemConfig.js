import axios from 'axios'

const apiClient = axios.create({
  baseURL: '/api/v1/admin/system',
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

export const systemConfigApi = {
  async getSystemConfig() {
    const response = await apiClient.get('/config')
    return response.data
  },
  
  async updateSystemConfig(configs) {
    const response = await apiClient.put('/config', configs)
    return response.data
  },
  
  async testDifyConnection(apiUrl, apiKey) {
    const response = await apiClient.post('/config/test-dify', {
      apiUrl,
      apiKey
    })
    return response.data
  },

  async getDefaultConfig() {
    const response = await apiClient.get('/config/defaults')
    return response.data
  },

  async resetToDefaults() {
    const response = await apiClient.post('/config/reset')
    return response.data
  },

  async resetClientConfigToDefaults() {
    const response = await apiClient.post('/config/reset')
    return response.data
  },
  
  /**
   * 获取数据库状态
   */
  async getDatabaseStatus() {
    const response = await apiClient.get('/status')
    return response.data
  },
  
  /**
   * 重置数据库（危险操作）
   */
  async resetDatabase(data) {
    const response = await apiClient.post('/reset-database', data)
    return response.data
  }
}
