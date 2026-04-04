import axios from 'axios'

const API_BASE_URL = '/api/v1/chat'

// 请求拦截器
axios.interceptors.request.use(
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

// 响应拦截器
axios.interceptors.response.use(
  response => response,
  error => {
    if (error.response && error.response.status === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      localStorage.removeItem('user_roles')
      localStorage.removeItem('user_permissions')
      window.location.reload()
    }
    return Promise.reject(error)
  }
)

export const chatApi = {
  createSession(sessionKey, title, difyConversationId) {
    return axios.post(`${API_BASE_URL}/sessions`, {
      sessionKey,
      title,
      difyConversationId
    })
  },

  getSession(id) {
    return axios.get(`${API_BASE_URL}/sessions/${id}`)
  },

  getSessionByKey(sessionKey) {
    return axios.get(`${API_BASE_URL}/sessions/key/${sessionKey}`)
  },

  getSessions(userId, page, size) {
    const params = {}
    if (userId) params.userId = userId
    if (page !== undefined) params.page = page
    if (size !== undefined) params.size = size
    return axios.get(`${API_BASE_URL}/sessions`, { params })
  },

  getActiveSessions(userId) {
    const params = {}
    if (userId) params.userId = userId
    return axios.get(`${API_BASE_URL}/sessions/active`, { params })
  },

  updateSession(id, data) {
    return axios.put(`${API_BASE_URL}/sessions/${id}`, data)
  },

  deleteSession(id) {
    return axios.delete(`${API_BASE_URL}/sessions/${id}`)
  },

  deleteSessionByKey(sessionKey) {
    return axios.delete(`${API_BASE_URL}/sessions/key/${sessionKey}`)
  },

  getMessages(sessionId) {
    return axios.get(`${API_BASE_URL}/messages/session/${sessionId}`)
  },

  getMessagesBySessionKey(sessionKey) {
    return axios.get(`${API_BASE_URL}/messages/session/key/${sessionKey}`)
  },

  saveMessage(sessionId, messageId, role, content, sources, difyMessageId, messageType = null) {
    return axios.post(`${API_BASE_URL}/messages`, {
      sessionId,
      messageId,
      role,
      content,
      sources,
      difyMessageId,
      messageType
    })
  },

  markAsRead(messageIdId) {
    return axios.put(`${API_BASE_URL}/messages/${messageIdId}/read`)
  },

  markAllAsRead(sessionId) {
    return axios.put(`${API_BASE_URL}/messages/session/${sessionId}/read-all`)
  },

  deleteMessage(id) {
    return axios.delete(`${API_BASE_URL}/messages/${id}`)
  },

  deleteMessagesBySession(sessionId) {
    return axios.delete(`${API_BASE_URL}/messages/session/${sessionId}`)
  }
}
