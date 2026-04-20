import axios from 'axios'

const apiClient = axios.create({
  baseURL: '/api/v1/service-records',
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
    const userId = localStorage.getItem('userId')
    const response = await apiClient.get(`/user/${userId}`)
    return response.data
  }
}
