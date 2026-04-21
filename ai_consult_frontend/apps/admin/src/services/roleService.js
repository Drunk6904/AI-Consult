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

export const roleApi = {
  async getRoles() {
    const response = await apiClient.get('/roles')
    return response.data
  },

  async createRole(data) {
    const response = await apiClient.post('/roles', data)
    return response.data
  },

  async updateRole(id, data) {
    const response = await apiClient.put(`/roles/${id}`, data)
    return response.data
  },

  async deleteRole(id) {
    const response = await apiClient.delete(`/roles/${id}`)
    return response.data
  },

  async updateRolePermissions(id, permissionIds) {
    const response = await apiClient.put(`/roles/${id}/permissions`, { permissionIds })
    return response.data
  }
}

export const permissionApi = {
  async getPermissions() {
    const response = await apiClient.get('/permissions')
    return response.data
  }
}
