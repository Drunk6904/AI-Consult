import axios from 'axios'

const API_BASE_URL = '/api/v1/chat'

// 创建axios实例
const apiClient = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json'
  }
})

// 请求拦截器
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

// 响应拦截器
apiClient.interceptors.response.use(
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

/**
 * AI聊天服务
 * 前端通过后端调用Dify对话流
 */
export const aiChatApi = {
  /**
   * 发送聊天消息（阻塞模式）
   * @param {string} query - 用户输入的问题
   * @param {string} userId - 用户ID
   * @param {string} sessionId - 会话ID（前端自定义格式）
   * @param {string} conversationId - Dify的conversation_id（UUID格式）
   * @returns {Promise} - 返回AI回复
   */
  async sendMessage(query, userId, sessionId, conversationId = null) {
    const requestBody = {
      query,
      user: userId?.toString() || 'anonymous',
      session_id: sessionId
    }

    if (conversationId) {
      requestBody.conversation_id = conversationId
    }

    const response = await apiClient.post('/completions', requestBody)
    return response.data
  },

  /**
   * 发送聊天消息（流式模式 - SSE）
   * @param {string} query - 用户输入的问题
   * @param {string} userId - 用户ID
   * @param {string} sessionId - 会话ID（前端自定义格式）
   * @param {string} conversationId - Dify的conversation_id（UUID格式）
   * @param {Function} onMessage - 收到消息时的回调函数
   * @param {Function} onError - 发生错误时的回调函数
   * @param {Function} onComplete - 完成时的回调函数
   * @returns {Function} - 返回取消函数
   */
  async sendMessageStreaming(query, userId, sessionId, conversationId = null, onMessage, onError, onComplete) {
    const requestBody = {
      query,
      user: userId?.toString() || 'anonymous',
      session_id: sessionId
    }

    if (conversationId) {
      requestBody.conversation_id = conversationId
    }

    const token = localStorage.getItem('token')
    const headers = {
      'Content-Type': 'application/json'
    }
    if (token) {
      headers.Authorization = `Bearer ${token}`
    }

    try {
      const response = await fetch(`${API_BASE_URL}/completions/stream`, {
        method: 'POST',
        headers,
        body: JSON.stringify(requestBody)
      })

      if (!response.ok) {
        throw new Error(`HTTP error! status: ${response.status}`)
      }

      const reader = response.body.getReader()
      const decoder = new TextDecoder()
      let buffer = ''

      const processStream = async () => {
        try {
          while (true) {
            const { done, value } = await reader.read()
            
            if (done) {
              if (onComplete) onComplete()
              break
            }

            buffer += decoder.decode(value, { stream: true })
            const lines = buffer.split('\n')
            buffer = lines.pop() || ''

            for (const line of lines) {
              if (line.startsWith('data: ')) {
                try {
                  const eventData = JSON.parse(line.substring(6))
                  if (onMessage) onMessage(eventData)
                } catch (e) {
                  console.warn('Failed to parse SSE data:', line)
                }
              }
            }
          }
        } catch (error) {
          if (onError) onError(error)
        }
      }

      processStream()

      // 返回取消函数
      return () => {
        reader.cancel()
      }
    } catch (error) {
      if (onError) onError(error)
      throw error
    }
  },

  /**
   * 获取聊天配置
   * @returns {Promise} - 返回配置信息
   */
  async getConfig() {
    const response = await apiClient.post('/config')
    return response.data
  }
}
