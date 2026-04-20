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

export const serviceRecordApi = {
  async getAll(userId = null) {
    const params = userId ? { userId } : {}
    const response = await apiClient.get('/service-records', { params })
    return response.data
  },

  async getById(id) {
    const response = await apiClient.get(`/service-records/${id}`)
    return response.data
  },

  async create(record) {
    const response = await apiClient.post('/service-records', record)
    return response.data
  },

  async update(id, record) {
    const response = await apiClient.put(`/service-records/${id}`, record)
    return response.data
  },

  async delete(id) {
    const response = await apiClient.delete(`/service-records/${id}`)
    return response.data
  }
}
