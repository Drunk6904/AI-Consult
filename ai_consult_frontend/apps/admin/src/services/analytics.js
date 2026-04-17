import axios from 'axios'

const apiClient = axios.create({
  baseURL: '/api/v1/analytics',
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

export const analyticsApi = {
  async getOverview() {
    const response = await apiClient.get('/overview')
    return response.data
  },

  async getTopQuestions(limit = 10) {
    const response = await apiClient.get('/top-questions', {
      params: { limit }
    })
    return response.data
  },

  async getLowConfidenceQuestions(limit = 20) {
    const response = await apiClient.get('/low-confidence-questions', {
      params: { limit }
    })
    return response.data
  },

  async getHourlyDistribution() {
    const response = await apiClient.get('/hourly-distribution')
    return response.data
  }
}
