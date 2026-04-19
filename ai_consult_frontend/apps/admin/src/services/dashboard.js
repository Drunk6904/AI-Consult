import axios from 'axios'

const apiClient = axios.create({
  baseURL: '/api/v1/dashboard',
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
  response => {
    return response
  },
  error => {
    if (error.response && error.response.data) {
      error.message = error.response.data.message || error.message
    }
    return Promise.reject(error)
  }
)

export const dashboardApi = {
  async getStats() {
    const response = await apiClient.get('/stats')
    return response.data
  },

  async getRecentActivities(limit = 10) {
    const response = await apiClient.get('/recent-activities', {
      params: { limit }
    })
    return response.data
  }
}
