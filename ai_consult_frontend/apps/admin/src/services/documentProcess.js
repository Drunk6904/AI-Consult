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
    const response = await apiClient.post('/document-process/upload', formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })
    return response.data
  },

  async startProcessing(taskId) {
    const response = await apiClient.post(`/document-process/tasks/${taskId}/process`)
    return response.data
  },

  async uploadToDify(taskId, knowledgeBaseId = null, knowledgeBaseName = null) {
    const params = {}
    if (knowledgeBaseId) params.knowledgeBaseId = knowledgeBaseId
    if (knowledgeBaseName) params.knowledgeBaseName = knowledgeBaseName
    const response = await apiClient.post(`/document-process/tasks/${taskId}/upload-to-dify`, null, { params })
    return response.data
  },

  async getTaskContent(taskId) {
    const response = await apiClient.get(`/document-process/tasks/${taskId}/content`)
    return response.data
  },

  async downloadOriginalFile(taskId) {
    const response = await apiClient.get(`/document-process/tasks/${taskId}/download`, {
      responseType: 'blob'
    })
    return response
  },

  async getTaskStatus(taskId) {
    const response = await apiClient.get(`/document-process/tasks/${taskId}`)
    return response.data
  },

  async getTasks(status) {
    const params = status ? { status } : {}
    const response = await apiClient.get('/document-process/tasks', { params })
    return response.data
  },

  async deleteTask(taskId) {
    const response = await apiClient.delete(`/document-process/tasks/${taskId}`)
    return response.data
  },

  async deleteTasks(taskIds) {
    const response = await apiClient.delete('/document-process/tasks/batch', { data: { taskIds } })
    return response.data
  },

  async startBatchProcessing(taskIds) {
    const response = await apiClient.post('/document-process/tasks/batch-process', { taskIds })
    return response.data
  },

  async getLLMConfig() {
    const response = await apiClient.get('/document-process/llm-config')
    return response.data
  },

  async updateLLMConfig(config) {
    const response = await apiClient.put('/document-process/llm-config', config)
    return response.data
  },

  async getDefaultLLMConfig() {
    const response = await apiClient.get('/document-process/llm-config/defaults')
    return response.data
  },

  async resetLLMConfigToDefaults() {
    const response = await apiClient.post('/document-process/llm-config/reset')
    return response.data
  },

  async getExcelPreview(taskId) {
    const response = await apiClient.get(`/document-process/tasks/${taskId}/excel-preview`)
    return response.data
  },

  async saveTableConfig(taskId, config) {
    const response = await apiClient.post(`/document-process/tasks/${taskId}/table-config`, config)
    return response.data
  },

  async getTableConfig(taskId) {
    const response = await apiClient.get(`/document-process/tasks/${taskId}/table-config`)
    return response.data
  },

  async updateTask(taskId, data) {
    const response = await apiClient.put(`/document-process/tasks/${taskId}`, data)
    return response.data
  },

  async getTaskStats() {
    const response = await apiClient.get('/document-process/tasks/stats')
    return response.data
  },

  async reuploadDocument(taskId, file) {
    const formData = new FormData()
    formData.append('file', file)
    const response = await apiClient.post(`/document-process/tasks/${taskId}/reupload`, formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })
    return response.data
  },

  async checkDifyDocumentStatus(taskId) {
    const response = await apiClient.get(`/document-process/tasks/${taskId}/dify-status`)
    return response.data
  },

  async reprocessDifyDocument(taskId) {
    const response = await apiClient.post(`/document-process/tasks/${taskId}/reprocess-dify`)
    return response.data
  },

  async reprocessJsonToTxt(taskId) {
    const response = await apiClient.post(`/document-process/tasks/${taskId}/reprocess-json-to-txt`)
    return response.data
  }
}
