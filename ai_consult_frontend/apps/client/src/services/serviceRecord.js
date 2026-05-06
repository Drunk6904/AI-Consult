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
  error => Promise.reject(error)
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
  async getMyRecords() {
    const userStr = localStorage.getItem('user')
    if (!userStr) {
      throw new Error('用户未登录')
    }
    const user = JSON.parse(userStr)
    const response = await apiClient.get(`/service-records/user/${user.id}`)
    return response.data
  }
}
