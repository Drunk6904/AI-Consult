import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { chatApi } from '@/services/chatApi'
import { customerServiceChatApi } from '@/services/customerServiceChat'
import { useAuthStore } from './auth'

const STORAGE_KEY_PREFIX = 'chat_conversations_'
const CURRENT_SESSION_KEY_PREFIX = 'chat_current_session_id_'
const MAX_LOCAL_CONVERSATIONS = 30

export const useChatStore = defineStore('chat', () => {
  const authStore = useAuthStore()

  const conversations = ref([])
  const currentSessionId = ref(null)
  const currentMessages = ref([])
  const loading = ref(false)
  const error = ref(null)

  const sessionMode = ref('ai')
  const isWaiting = ref(false)
  const isSessionCompleted = ref(false)
  const systemMessages = ref([])

  const currentConversation = computed(() => {
    return conversations.value.find(c => c.id === currentSessionId.value)
  })

  const sortedConversations = computed(() => {
    return [...conversations.value].sort((a, b) => b.updatedAt - a.updatedAt)
  })

  const isLoggedIn = computed(() => authStore.isAuthenticated)
  const currentUserId = computed(() => authStore.user?.id)

  const getStorageKey = () => {
    const userId = currentUserId.value
    return userId ? `${STORAGE_KEY_PREFIX}${userId}` : STORAGE_KEY_PREFIX + 'anonymous'
  }

  const getCurrentSessionKey = () => {
    const userId = currentUserId.value
    return userId ? `${CURRENT_SESSION_KEY_PREFIX}${userId}` : CURRENT_SESSION_KEY_PREFIX + 'anonymous'
  }

  const initializeFromLocalStorage = () => {
    try {
      const storageKey = getStorageKey()
      const currentSessionKey = getCurrentSessionKey()
      const data = localStorage.getItem(storageKey)
      if (data) {
        const parsed = JSON.parse(data)
        conversations.value = parsed.conversations || []
        currentSessionId.value = localStorage.getItem(currentSessionKey)
        console.log('[Chat Store] 从 localStorage 加载:', storageKey, conversations.value.length, '个会话')
      } else {
        console.log('[Chat Store] localStorage 无数据:', storageKey)
        conversations.value = []
        currentSessionId.value = null
      }
    } catch (err) {
      console.error('Failed to load from localStorage:', err)
      conversations.value = []
      currentSessionId.value = null
    }
  }

  const clearLocalStorage = () => {
    try {
      const storageKey = getStorageKey()
      const currentSessionKey = getCurrentSessionKey()
      localStorage.removeItem(storageKey)
      localStorage.removeItem(currentSessionKey)
      console.log('[Chat Store] 已清理 localStorage:', storageKey)
    } catch (err) {
      console.error('Failed to clear localStorage:', err)
    }
  }

  const saveToLocalStorage = () => {
    try {
      const storageKey = getStorageKey()
      const currentSessionKey = getCurrentSessionKey()
      const data = { conversations: conversations.value }
      localStorage.setItem(storageKey, JSON.stringify(data))
      if (currentSessionId.value) {
        localStorage.setItem(currentSessionKey, currentSessionId.value)
      }
    } catch (err) {
      console.error('Failed to save to localStorage:', err)
    }
  }

  const syncFromCloud = async () => {
    if (!isLoggedIn.value) return

    loading.value = true
    error.value = null
    try {
      const response = await chatApi.getSessions()
      if (response && response.success) {
        const cloudSessions = response.data || []
        mergeConversations(cloudSessions)
        saveToLocalStorage()
      }
    } catch (err) {
      console.error('Failed to sync from cloud:', err)
      error.value = err.message
    } finally {
      loading.value = false
    }
  }

  const mergeConversations = (cloudSessions) => {
    const cloudMap = new Map(cloudSessions.map(s => [s.sessionKey || s.id, s]))

    cloudSessions.forEach(cloudSession => {
      const localIndex = conversations.value.findIndex(
        c => c.sessionKey === cloudSession.sessionKey || c.id === cloudSession.id
      )

      if (localIndex >= 0) {
        const local = conversations.value[localIndex]
        if (new Date(cloudSession.updatedAt) > new Date(local.updatedAt)) {
          conversations.value[localIndex] = cloudSession
        }
      } else {
        conversations.value.push(cloudSession)
      }
    })

    cleanupOldConversations()
  }

  const cleanupOldConversations = () => {
    if (conversations.value.length > MAX_LOCAL_CONVERSATIONS) {
      const sorted = [...conversations.value].sort((a, b) => b.updatedAt - a.updatedAt)
      conversations.value = sorted.slice(0, MAX_LOCAL_CONVERSATIONS)
    }
  }

  const createConversation = (title, difyConversationId) => {
    const sessionKey = 'sess_' + Date.now() + '_' + Math.random().toString(36).substr(2, 9)
    const now = Date.now()

    const conversation = {
      id: null,
      sessionKey,
      title: title || '新会话',
      difyConversationId,
      messages: [
        {
          role: 'assistant',
          content: '您好！我是智能客服助手，有什么可以帮助您的吗？',
          sources: [],
          timestamp: now
        }
      ],
      createdAt: now,
      updatedAt: now,
      messageCount: 1,
      lastMessagePreview: '您好！我是智能客服助手...'
    }

    conversations.value.unshift(conversation)
    currentSessionId.value = sessionKey
    currentMessages.value = conversation.messages
    saveToLocalStorage()

    if (isLoggedIn.value) {
      syncCreateToCloud(conversation)
    }

    return conversation
  }

  const syncCreateToCloud = async (conversation) => {
    try {
      const response = await chatApi.createSession(
        conversation.sessionKey,
        conversation.title,
        conversation.difyConversationId
      )
      if (response && response.success) {
        conversation.id = response.data.id
        saveToLocalStorage()
      }
    } catch (err) {
      console.error('Failed to sync create to cloud:', err)
    }
  }

  const selectConversation = (sessionKey) => {
    const conversation = conversations.value.find(c => c.sessionKey === sessionKey)
    if (conversation) {
      currentSessionId.value = sessionKey
      currentMessages.value = conversation.messages || []
      
      // 如果会话没有消息，添加欢迎消息
      if (currentMessages.value.length === 0) {
        const welcomeMessage = {
          role: 'assistant',
          content: '您好！我是智能客服助手，有什么可以帮助您的吗？',
          sources: [],
          timestamp: Date.now()
        }
        currentMessages.value.push(welcomeMessage)
        conversation.messages = currentMessages.value
        conversation.messageCount = 1
        conversation.lastMessagePreview = '您好！我是智能客服助手...'
        saveToLocalStorage()
      }
      
      localStorage.setItem(getCurrentSessionKey(), sessionKey)
    }
  }

  const addMessage = (role, content, sources = [], messageId = null, difyMessageId = null, messageType = null, confidence = null) => {
    const conversation = conversations.value.find(c => c.sessionKey === currentSessionId.value)
    if (!conversation) return

    const message = {
      id: messageId || 'msg_' + Date.now() + '_' + Math.random().toString(36).substr(2, 9),
      role,
      content,
      sources,
      confidence,
      timestamp: Date.now(),
      difyMessageId,
      messageType: messageType || (role === 'system' ? 'system_notice' : 'normal')
    }

    conversation.messages.push(message)
    conversation.updatedAt = Date.now()
    conversation.lastMessagePreview = content.substring(0, 100)
    conversation.messageCount = conversation.messages.length

    if (role === 'user' && conversation.messages.filter(m => m.role === 'user').length === 1) {
      conversation.title = content.substring(0, 20) + (content.length > 20 ? '...' : '')
    }

    currentMessages.value = conversation.messages
    saveToLocalStorage()

    if (isLoggedIn.value && conversation.id) {
      syncMessageToCloud(conversation.id, message)
    }

    return message
  }

  const syncMessageToCloud = async (sessionId, message) => {
    try {
      await chatApi.saveMessage(
        sessionId,
        message.id,
        message.role,
        message.content,
        message.sources ? JSON.stringify(message.sources) : null,
        message.difyMessageId,
        message.messageType
      )
    } catch (err) {
      console.error('Failed to sync message to cloud:', err)
    }
  }

  const syncMessages = async (sessionKey, retryCount = 3) => {
    if (!isLoggedIn.value) return { success: false, error: '未登录' }

    const conversation = conversations.value.find(c => c.sessionKey === sessionKey)
    if (!conversation) return { success: false, error: '会话不存在' }

    if (!conversation.id) {
      await syncCreateToCloud(conversation)
      if (!conversation.id) {
        return { success: false, error: '云端会话创建失败' }
      }
    }

    let attempts = 0
    const failedMessages = []

    for (const message of conversation.messages) {
      try {
        await chatApi.saveMessage(
          conversation.id,
          message.id,
          message.role,
          message.content,
          message.sources ? JSON.stringify(message.sources) : null,
          message.difyMessageId,
          message.messageType
        )
      } catch (err) {
        console.error('Failed to sync message:', message.id, err)
        failedMessages.push(message)
        attempts++
        if (attempts >= retryCount) {
          console.error('Max retry attempts reached')
          break
        }
        await new Promise(resolve => setTimeout(resolve, 1000 * attempts))
      }
    }

    if (failedMessages.length > 0) {
      return {
        success: false,
        error: `部分消息同步失败 (${failedMessages.length}/${conversation.messages.length})`,
        failedMessages
      }
    }

    return { success: true, message: '所有消息已同步' }
  }

  const loadMessagesFromCloud = async (sessionKey) => {
    try {
      const response = await chatApi.getMessagesBySessionKey(sessionKey)
      if (response && response.success) {
        const cloudMessages = response.data || []
        const conversation = conversations.value.find(c => c.sessionKey === sessionKey)
        if (conversation) {
          conversation.messages = cloudMessages.map(m => ({
            id: m.messageId,
            role: m.role,
            content: m.content,
            sources: m.sources ? JSON.parse(m.sources) : [],
            confidence: m.confidence || null,
            timestamp: new Date(m.createdAt).getTime(),
            difyMessageId: m.difyMessageId
          }))
          currentMessages.value = conversation.messages
          saveToLocalStorage()
        }
      }
    } catch (err) {
      console.error('Failed to load messages from cloud:', err)
    }
  }

  const getMessagesForSync = () => {
    const conversation = conversations.value.find(c => c.sessionKey === currentSessionId.value)
    if (!conversation) return []
    
    return conversation.messages.map(m => ({
      role: m.role,
      content: m.content,
      sources: m.sources,
      timestamp: m.timestamp
    }))
  }

  const syncAiMessagesToCustomerService = async (recordId, aiMessages) => {
    try {
      // 使用批量保存 API
      await customerServiceChatApi.saveAiMessages(recordId, aiMessages)
    } catch (err) {
      console.error('Failed to sync AI messages to customer service:', err)
    }
  }

  const deleteConversation = (sessionKey) => {
    const index = conversations.value.findIndex(c => c.sessionKey === sessionKey)
    if (index >= 0) {
      const conversation = conversations.value[index]
      conversations.value.splice(index, 1)

      if (currentSessionId.value === sessionKey) {
        currentSessionId.value = conversations.value.length > 0 ? conversations.value[0].sessionKey : null
        currentMessages.value = currentConversation.value?.messages || []
      }

      saveToLocalStorage()

      if (isLoggedIn.value) {
        if (conversation.id) {
          chatApi.deleteSession(conversation.id)
        } else {
          chatApi.deleteSessionByKey(sessionKey)
        }
      }
    }
  }

  const clearCurrentSession = () => {
    localStorage.removeItem(getCurrentSessionKey())
    currentSessionId.value = null
    currentMessages.value = []
  }

  const updateConversationTitle = (sessionKey, title) => {
    const conversation = conversations.value.find(c => c.sessionKey === sessionKey)
    if (conversation) {
      conversation.title = title
      saveToLocalStorage()

      if (isLoggedIn.value && conversation.id) {
        chatApi.updateSession(conversation.id, { title })
      }
    }
  }

  const switchSessionMode = (mode) => {
    if (!['ai', 'human'].includes(mode)) {
      console.error('Invalid session mode:', mode)
      return
    }
    sessionMode.value = mode
  }

  const startWaitingForAgent = () => {
    isWaiting.value = true
    isSessionCompleted.value = false
    addSystemMessage('正在为您转接人工客服，请稍候...')
  }

  const stopWaitingForAgent = () => {
    isWaiting.value = false
  }

  const completeSession = () => {
    isSessionCompleted.value = true
    isWaiting.value = false
    addSystemMessage('会话已结束，感谢您的咨询！')
  }

  const leaveSession = () => {
    sessionMode.value = 'ai'
    isWaiting.value = false
    isSessionCompleted.value = false
    systemMessages.value = []
  }

  const addSystemMessage = (content) => {
    const message = {
      id: 'sys_' + Date.now() + '_' + Math.random().toString(36).substr(2, 9),
      content,
      timestamp: Date.now(),
      type: 'system'
    }
    systemMessages.value.push(message)
  }

  const removeLastMessage = () => {
    const conversation = conversations.value.find(c => c.sessionKey === currentSessionId.value)
    if (!conversation || conversation.messages.length === 0) return

    conversation.messages.pop()
    conversation.updatedAt = Date.now()
    if (conversation.messages.length > 0) {
      conversation.lastMessagePreview = conversation.messages[conversation.messages.length - 1].content.substring(0, 100)
    } else {
      conversation.lastMessagePreview = ''
    }
    conversation.messageCount = conversation.messages.length
    currentMessages.value = conversation.messages
    saveToLocalStorage()
  }

  const getSystemMessages = () => {
    return systemMessages.value
  }

  const resetStore = () => {
    conversations.value = []
    currentSessionId.value = null
    currentMessages.value = []
    sessionMode.value = 'ai'
    isWaiting.value = false
    isSessionCompleted.value = false
    systemMessages.value = []
    clearLocalStorage()
    console.log('[Chat Store] Store 已重置')
  }

  return {
    conversations,
    currentSessionId,
    currentMessages,
    loading,
    error,
    currentConversation,
    sortedConversations,
    isLoggedIn,
    currentUserId,
    sessionMode,
    isWaiting,
    isSessionCompleted,
    initializeFromLocalStorage,
    syncFromCloud,
    createConversation,
    selectConversation,
    addMessage,
    syncMessages,
    loadMessagesFromCloud,
    deleteConversation,
    clearCurrentSession,
    updateConversationTitle,
    getMessagesForSync,
    syncAiMessagesToCustomerService,
    switchSessionMode,
    startWaitingForAgent,
    stopWaitingForAgent,
    completeSession,
    leaveSession,
    addSystemMessage,
    removeLastMessage,
    getSystemMessages,
    resetStore,
    saveToLocalStorage
  }
})
