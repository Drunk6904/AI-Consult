import axios from 'axios'

const apiClient = axios.create({
  baseURL: '/api/v1/document-process',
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

export const documentProcessApi = {
  async uploadDocument(file, autoProcess = false, knowledgeBaseId = null, knowledgeBaseName = null) {
    const formData = new FormData()
    formData.append('file', file)
    formData.append('autoProcess', autoProcess)
    if (knowledgeBaseId) {
      formData.append('knowledgeBaseId', knowledgeBaseId)
    }
    if (knowledgeBaseName) {
      formData.append('knowledgeBaseName', knowledgeBaseName)
    }
    const response = await apiClient.post('/upload', formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })
    return response.data
  },

  async startProcessing(taskId) {
    const response = await apiClient.post(`/tasks/${taskId}/process`)
    return response.data
  },

  async uploadToDify(taskId, knowledgeBaseId = null, knowledgeBaseName = null) {
    const params = {}
    if (knowledgeBaseId) params.knowledgeBaseId = knowledgeBaseId
    if (knowledgeBaseName) params.knowledgeBaseName = knowledgeBaseName
    const response = await apiClient.post(`/tasks/${taskId}/upload-to-dify`, null, { params })
    return response.data
  },

  async getTaskContent(taskId) {
    const response = await apiClient.get(`/tasks/${taskId}/content`)
    return response.data
  },

  async downloadOriginalFile(taskId) {
    const response = await apiClient.get(`/tasks/${taskId}/download`, {
      responseType: 'blob'
    })
    return response
  },

  async getTaskStatus(taskId) {
    const response = await apiClient.get(`/tasks/${taskId}`)
    return response.data
  },

  async getTasks(status) {
    const params = status ? { status } : {}
    const response = await apiClient.get('/tasks', { params })
    return response.data
  },

  async deleteTask(taskId) {
    const response = await apiClient.delete(`/tasks/${taskId}`)
    return response.data
  },

  async deleteTasks(taskIds) {
    const response = await apiClient.delete('/tasks/batch', { data: { taskIds } })
    return response.data
  },

  async startBatchProcessing(taskIds) {
    const response = await apiClient.post('/tasks/batch-process', { taskIds })
    return response.data
  },

  async getLLMConfig() {
    const response = await apiClient.get('/llm-config')
    return response.data
  },

  async updateLLMConfig(config) {
    const response = await apiClient.put('/llm-config', config)
    return response.data
  },

  async getDefaultLLMConfig() {
    const response = await apiClient.get('/llm-config/defaults')
    return response.data
  },

  async resetLLMConfigToDefaults() {
    const response = await apiClient.post('/llm-config/reset')
    return response.data
  },

  async getExcelPreview(taskId) {
    const response = await apiClient.get(`/tasks/${taskId}/excel-preview`)
    return response.data
  },

  async saveTableConfig(taskId, config) {
    const response = await apiClient.post(`/tasks/${taskId}/table-config`, config)
    return response.data
  },

  async getTableConfig(taskId) {
    const response = await apiClient.get(`/tasks/${taskId}/table-config`)
    return response.data
  }
}
