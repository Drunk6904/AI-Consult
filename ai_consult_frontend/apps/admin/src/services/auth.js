import axios from 'axios'

const API_BASE_URL = '/api'

export const authApi = {
  /**
   * 用户登录
   */
  async login(credentials) {
    const response = await axios.post(`${API_BASE_URL}/auth/login`, credentials)
    return response.data
  },

  /**
   * 获取当前用户信息
   */
  async getCurrentUser() {
    const response = await axios.get(`${API_BASE_URL}/auth/me`)
    return response.data
  },

  /**
   * 退出登录
   */
  logout() {
    return axios.post(`${API_BASE_URL}/auth/logout`)
  },

  /**
   * 刷新 Token
   */
  async refreshToken() {
    const response = await axios.post(`${API_BASE_URL}/auth/refresh`)
    return response.data
  }
}
