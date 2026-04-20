import axios from 'axios'

const apiClient = axios.create({
  baseURL: '/api/v1/orders',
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
    const response = await apiClient.get('/', { params })
    return response.data
  },

  async getById(id) {
    const response = await apiClient.get(`/${id}`)
    return response.data
  },

  async create(order) {
    const response = await apiClient.post('/', order)
    return response.data
  },

  async update(id, order) {
    const response = await apiClient.put(`/${id}`, order)
    return response.data
  },

  async delete(id) {
    const response = await apiClient.delete(`/${id}`)
    return response.data
  }
}
