import axios from 'axios'

// 创建 axios 实例
const apiClient = axios.create({
  baseURL: '/api/v1/auth',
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

export const authApi = {
  /**
   * 登录
   */
  async login(credentials) {
    console.log('====== [Auth API] 登录请求 ======')
    console.log('请求参数:', credentials)
    console.log('请求 URL:', '/login')
    console.log('完整 URL:', '/api/v1/auth/login')
    
    try {
      const response = await apiClient.post('/login', credentials)
      console.log('登录响应:', response.data)
      return response.data
    } catch (error) {
      console.error('====== [Auth API] 登录失败 ======')
      console.error('Status:', error.response?.status)
      console.error('StatusText:', error.response?.statusText)
      console.error('响应数据:', error.response?.data)
      console.error('错误消息:', error.message)
      throw error
    }
  },

  /**
   * 注册
   */
  async register(userData) {
    const response = await apiClient.post('/register', userData)
    return response.data
  },

  /**
   * 获取当前用户信息
   */
  async getCurrentUser() {
    const response = await apiClient.get('/me')
    return response.data
  }
}
