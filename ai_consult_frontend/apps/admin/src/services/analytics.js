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

  async getCategorizedQuestions(limit = 10) {
    const response = await apiClient.get('/categorized-questions', {
      params: { limit }
    })
    return response.data
  },

  async getGroupedQuestions(limit = 10) {
    const response = await apiClient.get('/grouped-questions', {
      params: { limit }
    })
    return response.data
  },

  async getResponseTimeStats() {
    const response = await apiClient.get('/response-time')
    return response.data
  },

  async getSessionLengthStats() {
    const response = await apiClient.get('/session-length')
    return response.data
  },

  async getLowConfidenceQuestions(threshold = 0.7) {
    const response = await apiClient.get('/low-confidence', {
      params: { threshold }
    })
    return response.data
  },

  async getHourlyDistribution() {
    const response = await apiClient.get('/hourly-distribution')
    return response.data
  },

  async startClassification(limit = 100) {
    const response = await apiClient.post('/classification/start', null, {
      params: { limit }
    })
    return response.data
  },

  async getClassificationStatus(taskId) {
    const response = await apiClient.get(`/classification/status/${taskId}`)
    return response.data
  },

  async cancelClassification(taskId) {
    const response = await apiClient.post(`/classification/cancel/${taskId}`)
    return response.data
  },

  async getWordCloud(limit = 50) {
    const response = await apiClient.get('/wordcloud', {
      params: { limit }
    })
    return response.data
  }
}
