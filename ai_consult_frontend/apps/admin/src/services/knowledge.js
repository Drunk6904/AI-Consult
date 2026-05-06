import axios from 'axios'

const apiClient = axios.create({
  baseURL: '/api/v1/knowledge',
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

export const knowledgeApi = {
  async getKnowledgeBases() {
    const response = await apiClient.get('/bases')
    return response.data
  },

  async uploadDocument(file, isPublic = true) {
    const formData = new FormData()
    formData.append('file', file)
    formData.append('isPublic', isPublic)
    const response = await apiClient.post('/upload', formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })
    return response.data
  },

  async getDocuments(knowledgeBaseId) {
    const response = await apiClient.get('/documents', {
      params: { knowledgeBaseId }
    })
    return response.data
  },

  async getDocumentDetail(documentId, knowledgeBaseId) {
    const response = await apiClient.get(`/documents/${documentId}`, {
      params: { knowledgeBaseId }
    })
    return response.data
  },

  async deleteDocument(documentId, knowledgeBaseId) {
    const response = await apiClient.delete(`/documents/${documentId}`, {
      params: { knowledgeBaseId }
    })
    return response.data
  },

  async batchDeleteDocuments(documentIds, knowledgeBaseId) {
    const response = await apiClient.delete('/documents/batch', {
      params: {
        documentIds,
        knowledgeBaseId
      }
    })
    return response.data
  },

  async checkFileExists(fileName) {
    const response = await apiClient.get('/files/check', {
      params: { fileName }
    })
    return response.data
  },

  async getFileContent(fileName) {
    const response = await apiClient.get('/files/content', {
      params: { fileName }
    })
    return response.data
  },

  async getSegments(knowledgeBaseId, documentId, page, limit) {
    const params = { knowledgeBaseId, documentId }
    if (page !== undefined && limit !== undefined) {
      params.page = page
      params.limit = limit
    }
    const response = await apiClient.get('/segments', {
      params
    })
    return response.data
  },

  async createSegment(knowledgeBaseId, documentId, content, keywords) {
    const response = await apiClient.post('/segments', {
      knowledgeBaseId,
      documentId,
      content,
      keywords
    })
    return response.data
  },

  async updateSegment(knowledgeBaseId, documentId, segmentId, content, keywords) {
    const response = await apiClient.post(`/segments/${segmentId}`, {
      knowledgeBaseId,
      documentId,
      content,
      keywords
    })
    return response.data
  },

  async deleteSegment(knowledgeBaseId, documentId, segmentId) {
    const response = await apiClient.delete(`/segments/${segmentId}`, {
      params: { knowledgeBaseId, documentId }
    })
    return response.data
  }
}
