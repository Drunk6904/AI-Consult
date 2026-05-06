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
  async getUsers(params = {}) {
    const response = await apiClient.get('/users', { params })
    return response.data
  },

  async getUserById(id) {
    const response = await apiClient.get(`/users/${id}`)
    return response.data
  },

  async createUser(data) {
    const response = await apiClient.post('/users', data)
    return response.data
  },

  async updateUser(id, data) {
    const response = await apiClient.put(`/users/${id}`, data)
    return response.data
  },

  async deleteUser(id) {
    const response = await apiClient.delete(`/users/${id}`)
    return response.data
  },

  async updateStatus(id, status) {
    const response = await apiClient.put(`/users/${id}/status`, { status })
    return response.data
  },

  async assignRoles(id, roleIds) {
    const response = await apiClient.post(`/users/${id}/roles`, { roleIds })
    return response.data
  },

  async searchUsers(keyword) {
    const params = keyword ? { keyword } : {}
    const response = await apiClient.get('/users/search', { params })
    return response.data
  }
}
