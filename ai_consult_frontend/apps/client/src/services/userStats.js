import axios from 'axios'

const apiClient = axios.create({
  baseURL: '/api/v1/users',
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

const getStats = async () => {
  const response = await apiClient.get('/stats')
  return response.data
}

export const userStatsApi = {
  getStats
}
