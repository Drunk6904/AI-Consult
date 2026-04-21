import axios from 'axios'

const API_BASE_URL = '/api/v1'

const apiClient = axios.create({
  baseURL: API_BASE_URL,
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

apiClient.interceptors.response.use(
  response => response,
  error => {
    if (error.response?.status === 401) {
      localStorage.removeItem('token')
      window.location.href = '/login'
    }
    return Promise.reject(error)
  }
)

export const userApi = {
  async searchUsers(keyword) {
    const params = keyword ? { keyword } : {}
    const response = await apiClient.get('/users/search', { params })
    return response.data
  },

  async getAllUsers() {
    const response = await apiClient.get('/users')
    return response.data
  },

  async getUserById(id) {
    const response = await apiClient.get(`/users/${id}`)
    return response.data
  }
}
