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
    if (error.response && error.response.data) {
      error.message = error.response.data.message || error.message
    }
    return Promise.reject(error)
  }
)

export const orderApi = {
  async getAll(userId = null) {
    const params = userId ? { userId } : {}
    const response = await apiClient.get('/orders', { params })
    return response.data
  },

  async getById(id) {
    const response = await apiClient.get(`/orders/${id}`)
    return response.data
  },

  async create(order) {
    const response = await apiClient.post('/orders', order)
    return response.data
  },

  async update(id, order) {
    const response = await apiClient.put(`/orders/${id}`, order)
    return response.data
  },

  async delete(id) {
    const response = await apiClient.delete(`/orders/${id}`)
    return response.data
  }
}
