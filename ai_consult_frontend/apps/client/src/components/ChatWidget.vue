<template>
  <div class="chat-widget" :class="{ 'is-embedded': isEmbedded }">
    <div class="chat-container" :style="containerStyle">
      <div class="chat-header">
        <div class="header-left">
          <button v-if="showBack" class="back-btn" @click="goBack">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M19 12H5M12 19l-7-7 7-7"/>
            </svg>
          </button>
          <div class="header-avatar">
            <span v-if="chatStore.sessionMode === 'human'">客服</span>
            <span v-else>AI</span>
          </div>
          <div class="header-info">
            <h3>{{ chatTitle }}</h3>
            <div class="header-status">
              <span class="status-dot" :class="statusClass"></span>
              <span>{{ statusText }}</span>
            </div>
          </div>
        </div>
        <div class="header-right">
          <button class="header-btn" @click="createNewConversation" title="新建对话">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <line x1="12" y1="5" x2="12" y2="19"/>
              <line x1="5" y1="12" x2="19" y2="12"/>
            </svg>
          </button>
          <button v-if="chatStore.sessionMode === 'human'" class="header-btn danger" @click="leaveSession" :disabled="chatStore.isWaiting" title="离开会话">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/>
              <polyline points="16 17 21 12 16 7"/>
              <line x1="21" y1="12" x2="9" y2="12"/>
            </svg>
          </button>
          <button v-else class="header-btn" @click="transferToAgent" title="转人工客服">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/>
              <circle cx="9" cy="7" r="4"/>
              <path d="M23 21v-2a4 4 0 0 0-3-3.87"/>
              <path d="M16 3.13a4 4 0 0 1 0 7.75"/>
            </svg>
          </button>
          <button class="header-btn" @click="showHistory = true" title="历史记录">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <circle cx="12" cy="12" r="10"/>
              <polyline points="12 6 12 12 16 14"/>
            </svg>
          </button>
        </div>
      </div>

      <div class="chat-messages" ref="messagesContainer">
        <div v-if="allMessages.length === 0" class="welcome-area">
          <div class="welcome-icon">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
              <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/>
            </svg>
          </div>
          <h4>{{ chatStore.sessionMode === 'human' ? '正在转接...' : '您好！' }}</h4>
          <p>{{ chatStore.sessionMode === 'human' ? '正在为您转接人工客服' : welcomeMessage }}</p>
        </div>

        <template v-for="(msg, index) in allMessages" :key="msg.id || index">
          <div v-if="msg.role === 'system'" class="system-message">
            <span>{{ msg.content }}</span>
          </div>
          <div v-else class="message-item" :class="msg.role">
            <div class="message-avatar">
              <span v-if="msg.role === 'assistant'">AI</span>
              <span v-else-if="msg.role === 'agent'">客服</span>
              <span v-else>我</span>
            </div>
            <div class="message-content">
              <div class="message-name">
                {{ msg.role === 'assistant' ? 'AI客服' : msg.role === 'agent' ? '客服人员' : '我' }}
              </div>
              <div class="message-bubble">
                <div v-if="msg.role === 'assistant'" class="markdown-body" v-html="renderMarkdown(msg.content)"></div>
                <span v-else>{{ msg.content }}</span>
              </div>
              
              <!-- 调试信息 -->
              <div v-if="msg.role === 'assistant'" style="font-size: 10px; color: #999; margin-top: 4px;">
                [DEBUG] confidence: {{ msg.confidence }}, sources: {{ msg.sources ? msg.sources.length : 0 }}
              </div>
              
              <!-- AI消息的置信度和引用展示 -->
              <div v-if="msg.role === 'assistant' && (msg.confidence || (msg.sources && msg.sources.length > 0))" class="message-details">
                <button class="details-toggle" @click="toggleDetails(index)">
                  <span v-if="!expandedMessages[index]">▼ 查看详情</span>
                  <span v-else>▲ 收起详情</span>
                </button>
                
                <transition name="expand">
                  <div v-if="expandedMessages[index]" class="details-content">
                    <!-- 置信度显示 -->
                    <div v-if="msg.confidence" class="confidence-info">
                      <span class="confidence-label">置信度：</span>
                      <span class="confidence-value" :class="getConfidenceClass(msg.confidence)">
                        {{ Math.round(msg.confidence * 100) }}%
                        <span class="confidence-tag">{{ getConfidenceTag(msg.confidence) }}</span>
                      </span>
                      <div v-if="msg.confidence < 0.5" class="confidence-tip">
                        ⚠️ 置信度较低，建议转人工客服
                      </div>
                    </div>
                    
                    <!-- 知识库引用显示 -->
                    <div v-if="msg.sources && msg.sources.length > 0" class="sources-info">
                      <div class="sources-title">参考来源：</div>
                      <div v-for="(source, sIndex) in msg.sources" :key="sIndex" class="source-item">
                        <div class="source-header">
                          <span class="source-icon">📄</span>
                          <span class="source-name">{{ source.document_name || '未知文档' }}</span>
                          <span v-if="source.score" class="source-score">
                            相关度: {{ Math.round(source.score * 100) }}%
                          </span>
                        </div>
                        <div class="source-content">{{ truncateContent(source.content, 200) }}</div>
                      </div>
                    </div>
                    <div v-else-if="!msg.confidence" class="no-sources">暂无知识库引用</div>
                  </div>
                </transition>
              </div>
              
              <div class="message-time">{{ formatTime(msg.timestamp) }}</div>
            </div>
          </div>
        </template>

        <div v-if="chatStore.loading && chatStore.sessionMode === 'ai'" class="message-item assistant">
          <div class="message-avatar"><span>AI</span></div>
          <div class="message-content">
            <div class="message-name">AI客服</div>
            <div class="typing-indicator">
              <span></span><span></span><span></span>
            </div>
          </div>
        </div>

        <div v-if="chatStore.isWaiting" class="waiting-banner">
          <div class="waiting-spinner"></div>
          <span>正在为您转接人工客服，请稍候...</span>
        </div>
      </div>

      <div class="chat-input-area">
        <div class="input-wrapper">
          <textarea
            v-model="inputMessage"
            :placeholder="inputPlaceholder"
            :disabled="chatStore.isSessionCompleted"
            @keydown.enter.exact.prevent="sendMessage"
            @input="adjustTextareaHeight"
            ref="textareaRef"
            rows="1"
          ></textarea>
          <button
            class="send-btn"
            @click="sendMessage"
            :disabled="!inputMessage.trim() || chatStore.isSessionCompleted"
          >
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <line x1="22" y1="2" x2="11" y2="13"/>
              <polygon points="22 2 15 22 11 13 2 9 22 2"/>
            </svg>
          </button>
        </div>
      </div>
    </div>

    <Teleport to="body">
      <Transition name="drawer">
        <div v-if="showHistory" class="history-drawer-overlay" @click="showHistory = false">
          <div class="history-drawer" @click.stop>
            <div class="drawer-header">
              <h3>历史对话</h3>
              <button class="close-btn" @click="showHistory = false">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <line x1="18" y1="6" x2="6" y2="18"/>
                  <line x1="6" y1="6" x2="18" y2="18"/>
                </svg>
              </button>
            </div>
            <div class="drawer-body">
              <div v-if="chatStore.conversations.length === 0" class="empty-state">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
                  <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/>
                </svg>
                <p>暂无历史对话</p>
              </div>
              <div v-else class="conversation-list">
                <div
                  v-for="session in chatStore.conversations"
                  :key="session.sessionKey"
                  class="conversation-item"
                  :class="{ active: chatStore.currentSessionId === session.sessionKey }"
                  @click="loadSession(session.sessionKey)"
                >
                  <div class="conversation-icon">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                      <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/>
                    </svg>
                  </div>
                  <div class="conversation-info">
                    <div class="conversation-title">{{ session.title || '新对话' }}</div>
                    <div class="conversation-preview">{{ session.lastMessagePreview || '暂无消息' }}</div>
                  </div>
                </div>
              </div>
            </div>
            <div class="drawer-footer">
              <button class="clear-btn" @click="clearLocalCache" :disabled="chatStore.conversations.length === 0">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <polyline points="3 6 5 6 21 6"/>
                  <path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/>
                </svg>
                清空本地缓存
              </button>
            </div>
          </div>
        </div>
      </Transition>
    </Teleport>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useChatStore } from '@/stores/chat'
import { useAuthStore } from '@/stores/auth'
import { customerServiceApi } from '@/services/customerService'
import { wsService } from '@/services/websocket'
import { aiChatApi } from '@/services/aiChat'
import { marked } from 'marked'

marked.setOptions({ breaks: true, gfm: true })

const renderMarkdown = (text) => {
  if (!text) return ''
  return marked.parse(text)
}

const props = defineProps({
  height: { type: Number, default: 600 },
  isEmbedded: { type: Boolean, default: false },
  showBack: { type: Boolean, default: true },
  welcomeMessage: { type: String, default: '我是智能客服助手，有什么可以帮助您的吗？' }
})

const router = useRouter()
const route = useRoute()
const chatStore = useChatStore()
const authStore = useAuthStore()

const inputMessage = ref('')
const showHistory = ref(false)
const messagesContainer = ref(null)
const textareaRef = ref(null)
const currentRecordId = ref(null)
const hasSubscribedUserQueue = ref(false)
const lastMessageTimestamp = ref(0)
const expandedMessages = ref({})

const containerStyle = computed(() => ({
  height: props.isEmbedded ? '100%' : props.height + 'px'
}))

const chatTitle = computed(() => {
  if (chatStore.sessionMode === 'human') return '人工客服'
  if (chatStore.isWaiting) return '等待接入'
  return 'AI 智能客服'
})

const statusClass = computed(() => {
  if (chatStore.isWaiting) return 'waiting'
  if (chatStore.sessionMode === 'human') return 'human'
  return 'online'
})

const statusText = computed(() => {
  if (chatStore.isWaiting) return '等待接入中'
  if (chatStore.sessionMode === 'human') return '客服在线'
  return '在线'
})

const inputPlaceholder = computed(() => {
  if (chatStore.isSessionCompleted) return '会话已结束'
  if (chatStore.isWaiting) return '等待客服接入中...'
  return '输入消息，按 Enter 发送...'
})

const allMessages = computed(() => {
  const messages = [...chatStore.currentMessages]
  const systemMessages = chatStore.getSystemMessages()
  systemMessages.forEach(sysMsg => {
    messages.push({ ...sysMsg, role: 'system' })
  })
  return messages.sort((a, b) => a.timestamp - b.timestamp)
})

const formatTime = (timestamp) => {
  if (!timestamp) return ''
  const date = new Date(timestamp)
  return date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}

const toggleDetails = (index) => {
  expandedMessages.value[index] = !expandedMessages.value[index]
}

const getConfidenceClass = (confidence) => {
  if (confidence >= 0.8) return 'confidence-high'
  if (confidence >= 0.5) return 'confidence-medium'
  return 'confidence-low'
}

const getConfidenceTag = (confidence) => {
  if (confidence >= 0.8) return '高置信度'
  if (confidence >= 0.5) return '中等置信度'
  return '低置信度'
}

const truncateContent = (content, maxLength) => {
  if (!content) return ''
  if (content.length <= maxLength) return content
  return content.substring(0, maxLength) + '...'
}

const scrollToBottom = () => {
  nextTick(() => {
    if (messagesContainer.value) {
      messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
    }
  })
}

const adjustTextareaHeight = () => {
  if (textareaRef.value) {
    textareaRef.value.style.height = 'auto'
    textareaRef.value.style.height = Math.min(textareaRef.value.scrollHeight, 120) + 'px'
  }
}

const goBack = () => {
  router.push('/')
}

const createNewConversation = () => {
  if (chatStore.sessionMode === 'human') {
    ElMessage.warning('请先结束当前人工客服会话')
    return
  }
  
  chatStore.createConversation('新对话', null)
  scrollToBottom()
  ElMessage.success('已创建新对话')
}

const sendMessage = async () => {
  if (!inputMessage.value.trim() || chatStore.loading) return

  const content = inputMessage.value
  inputMessage.value = ''
  adjustTextareaHeight()

  if (!chatStore.currentSessionId) {
    chatStore.createConversation('新对话', null)
  }

  if (chatStore.isWaiting) {
    chatStore.addMessage('user', content)
    scrollToBottom()
    return
  }

  if (chatStore.sessionMode === 'human') {
    if (!currentRecordId.value) {
      ElMessage.error('没有可用的会话')
      inputMessage.value = content
      return
    }
    try {
      chatStore.addMessage('user', content)
      scrollToBottom()
      const result = await customerServiceApi.sendMessage(currentRecordId.value, content, 'user')
      if (!result || result.code !== 200) {
        ElMessage.error(result?.message || '发送失败')
        chatStore.removeLastMessage()
        inputMessage.value = content
      }
    } catch (err) {
      ElMessage.error('发送失败')
      chatStore.removeLastMessage()
      inputMessage.value = content
    }
    return
  }

  chatStore.addMessage('user', content)
  scrollToBottom()

  try {
    chatStore.loading = true
    const response = await callDifyAPI(content)
    if (response) {
      console.log('[DEBUG] sendMessage - response:', response)
      console.log('[DEBUG] sendMessage - adding message with sources:', response.sources, 'confidence:', response.confidence)
      chatStore.addMessage('assistant', response.answer, response.sources || [], null, null, null, response.confidence)
      scrollToBottom()
    }
  } catch (error) {
    chatStore.addMessage('assistant', '抱歉，我暂时无法回答您的问题，请稍后再试。')
  } finally {
    chatStore.loading = false
  }
}

const callDifyAPI = async (query) => {
  try {
    const currentConversation = chatStore.currentConversation
    const sessionId = chatStore.currentSessionId
    const conversationId = currentConversation?.difyConversationId || null
    const userId = authStore.user?.id?.toString() || 'anonymous'

    const response = await aiChatApi.sendMessage(query, userId, sessionId, conversationId)
    
    console.log('[DEBUG] API Response:', response)
    console.log('[DEBUG] Response data:', response?.data)

    if (response && response.success) {
      const data = response.data
      if (data.conversationId && currentConversation) {
        currentConversation.difyConversationId = data.conversationId
        chatStore.saveToLocalStorage()
      }
      
      // 解析sources字段
      let sources = []
      if (data.sources) {
        try {
          sources = typeof data.sources === 'string' ? JSON.parse(data.sources) : data.sources
          console.log('[DEBUG] Parsed sources:', sources)
        } catch (e) {
          console.warn('Failed to parse sources:', e)
        }
      }
      
      console.log('[DEBUG] Returning - answer length:', data.answer?.length, 'sources:', sources.length, 'confidence:', data.confidence)
      
      return {
        answer: data.answer,
        sources: sources,
        confidence: data.confidence || null
      }
    }
    throw new Error(response?.message || 'AI调用失败')
  } catch (error) {
    throw error
  }
}

const transferToAgent = async () => {
  if (!authStore.isAuthenticated) {
    ElMessage.warning('请先登录')
    router.push('/login')
    return
  }

  try {
    await ElMessageBox.confirm('确定要转接人工客服吗？', '转人工客服', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'info'
    })

    const sessionResult = await customerServiceApi.getCurrentSession()
    if (sessionResult && sessionResult.code === 200 && sessionResult.data) {
      await restoreSession(sessionResult.data)
      return
    }

    chatStore.startWaitingForAgent()
    chatStore.addSystemMessage('--- 用户已转接至人工客服 ---')

    const aiHistory = JSON.stringify(chatStore.currentMessages)
    const result = await customerServiceApi.requestAgent('需要人工客服帮助', aiHistory)

    if (result && result.code === 200) {
      if (result.data && result.data.exists) {
        ElMessage.info('您有一个进行中的会话')
        await restoreSession(result.data)
      } else {
        ElMessage.success('正在为您转接...')
        subscribeToAgentMessages()
      }
    }
  } catch (err) {
    if (err !== 'cancel') {
      ElMessage.error('转接失败')
      chatStore.stopWaitingForAgent()
    }
  }
}

const restoreSession = async (sessionData) => {
  if (!sessionData || !sessionData.recordId) return

  const recordId = sessionData.recordId
  currentRecordId.value = recordId
  lastMessageTimestamp.value = Date.now()

  chatStore.switchSessionMode('human')
  chatStore.stopWaitingForAgent()

  if (!wsService.isConnected()) {
    wsService.connect(authStore.token)
  }

  subscribeToAgentMessages()

  wsService.subscribeToChatMessages(recordId, (chatMessage) => {
    if (chatMessage.senderType === 'user') return
    chatStore.addMessage(chatMessage.senderType === 'agent' ? 'agent' : 'user', chatMessage.content)
    scrollToBottom()
  })

  try {
    const historyResult = await customerServiceApi.getChatHistory(recordId)
    if (historyResult && historyResult.code === 200 && historyResult.data) {
      const messages = historyResult.data.messages || []
      chatStore.currentMessages = []
      messages.forEach(m => {
        const role = m.senderType === 'agent' ? 'agent' : m.senderType === 'system' ? 'system' : 'user'
        chatStore.addMessage(role, m.content)
      })
      lastMessageTimestamp.value = messages.length > 0
        ? new Date(messages[messages.length - 1].createdAt).getTime()
        : Date.now()
    }
  } catch (err) {
    console.error('[ChatWidget] 加载历史消息失败:', err)
  }

  chatStore.addSystemMessage('已恢复进行中的会话')
  ElMessage.success('已恢复之前的会话')

  try {
    await customerServiceApi.rejoinSession(recordId)
  } catch (err) {
    console.error('[ChatWidget] 发送重入通知失败:', err)
  }

  scrollToBottom()
}

const subscribeToAgentMessages = () => {
  if (hasSubscribedUserQueue.value) return

  if (!wsService.isConnected()) {
    wsService.connect(authStore.token)
  }

  wsService.subscribeToUserQueue(authStore.user?.id, (message) => {
    if (message.type === 'agent_assigned') {
      chatStore.stopWaitingForAgent()
      chatStore.addSystemMessage('客服已接入，请开始沟通')
      chatStore.switchSessionMode('human')
      ElMessage.success('客服已接入')

      if (currentRecordId.value && currentRecordId.value !== message.recordId) {
        wsService.unsubscribeChatMessages(currentRecordId.value)
      }

      currentRecordId.value = message.recordId
      lastMessageTimestamp.value = Date.now()
      wsService.subscribeToChatMessages(message.recordId, (chatMessage) => {
        if (chatMessage.senderType === 'user') return
        chatStore.addMessage(chatMessage.senderType === 'agent' ? 'agent' : 'user', chatMessage.content)
        scrollToBottom()
      })
    } else if (message.type === 'session_completed') {
      chatStore.stopWaitingForAgent()
      chatStore.addSystemMessage('--- 会话已结束 ---')

      if (currentRecordId.value) {
        wsService.unsubscribeChatMessages(currentRecordId.value)
        currentRecordId.value = null
      }

      if (authStore.user?.id) {
        wsService.unsubscribeUserQueue(authStore.user.id)
        hasSubscribedUserQueue.value = false
      }

      chatStore.leaveSession()
      ElMessage.info('会话已结束')
    }
  })

  hasSubscribedUserQueue.value = true
}

const leaveSession = async () => {
  if (!currentRecordId.value) {
    ElMessage.error('没有可用的会话')
    return
  }

  try {
    await ElMessageBox.confirm('确定要离开当前会话吗？', '离开会话', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    const recordId = currentRecordId.value

    if (recordId) {
      wsService.unsubscribeChatMessages(recordId)
      currentRecordId.value = null
    }

    if (authStore.user?.id) {
      wsService.unsubscribeUserQueue(authStore.user.id)
      hasSubscribedUserQueue.value = false
    }

    await customerServiceApi.leaveSession(recordId)
    chatStore.addSystemMessage('--- 用户已离开人工客服，转回 AI 客服 ---')
    chatStore.leaveSession()
    ElMessage.success('已离开会话')
  } catch (err) {
    if (err !== 'cancel') {
      ElMessage.error('离开失败')
    }
  }
}

const loadSession = async (sessionKey) => {
  chatStore.selectConversation(sessionKey)
  showHistory.value = false
  if (authStore.isAuthenticated) {
    await chatStore.loadMessagesFromCloud(sessionKey)
  }
  scrollToBottom()
}

const clearLocalCache = async () => {
  try {
    await ElMessageBox.confirm(
      '确定要清空本地缓存吗？这将清除本设备上的所有历史对话记录（不会影响云端数据）。',
      '清空本地缓存',
      { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
    )
    chatStore.resetStore()
    showHistory.value = false
    ElMessage.success('本地缓存已清空')
    chatStore.createConversation('新对话', null)
  } catch (err) {}
}

const loadOfflineMessages = async () => {
  if (!currentRecordId.value || !authStore.isAuthenticated) return

  try {
    const result = await customerServiceApi.getChatHistory(currentRecordId.value)
    if (result && result.code === 200 && result.data && result.data.messages) {
      const messages = result.data.messages
      const newMessages = messages.filter(m => {
        const msgTime = new Date(m.createdAt).getTime()
        return msgTime > lastMessageTimestamp.value
      })

      if (newMessages.length > 0) {
        newMessages.forEach(m => {
          if (m.senderType === 'user') return
          chatStore.addMessage(m.senderType === 'agent' ? 'agent' : 'user', m.content)
        })
        lastMessageTimestamp.value = Date.now()
        scrollToBottom()
      }
    }
  } catch (err) {
    console.error('[ChatWidget] 加载离线消息失败:', err)
  }
}

onMounted(async () => {
  if (!wsService.isConnected()) {
    wsService.connect(authStore.token)
  }

  wsService.onReconnect(() => {
    loadOfflineMessages()
  })

  chatStore.initializeFromLocalStorage()

  if (authStore.isAuthenticated) {
    await chatStore.syncFromCloud()

    try {
      const sessionResult = await customerServiceApi.getCurrentSession()
      if (sessionResult && sessionResult.code === 200 && sessionResult.data) {
        await restoreSession(sessionResult.data)
        return
      }
    } catch (err) {
      console.error('[ChatWidget] 检查进行中会话失败:', err)
    }
  }

  const querySessionKey = route.query.sessionKey
  if (querySessionKey) {
    const conversation = chatStore.conversations.find(c => c.sessionKey === querySessionKey)
    if (conversation) {
      chatStore.selectConversation(querySessionKey)
      if (authStore.isAuthenticated) {
        await chatStore.loadMessagesFromCloud(querySessionKey)
      }
      scrollToBottom()
      return
    }
  }

  if (chatStore.conversations.length > 0) {
    const lastSession = chatStore.conversations[0]
    chatStore.selectConversation(lastSession.sessionKey)
    await chatStore.loadMessagesFromCloud(lastSession.sessionKey)
  } else {
    chatStore.createConversation('新对话', null)
  }
})
</script>

<style scoped>
@import url('https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&display=swap');

.chat-widget {
  font-family: 'Inter', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
  height: 100%;
  display: flex;
  flex-direction: column;
}

.chat-container {
  display: flex;
  flex-direction: column;
  background: #fff;
  border-radius: 20px;
  overflow: hidden;
  box-shadow: 0 20px 60px -10px rgba(0, 0, 0, 0.15);
}

.chat-widget.is-embedded .chat-container {
  border-radius: 0;
  box-shadow: none;
  height: 100%;
}

.chat-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%);
  color: white;
  flex-shrink: 0;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.back-btn {
  width: 36px;
  height: 36px;
  background: rgba(255, 255, 255, 0.15);
  border: none;
  border-radius: 10px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s;
}

.back-btn:hover {
  background: rgba(255, 255, 255, 0.25);
}

.back-btn svg {
  width: 18px;
  height: 18px;
}

.header-avatar {
  width: 44px;
  height: 44px;
  background: rgba(255, 255, 255, 0.2);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  font-size: 14px;
}

.header-info h3 {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 2px;
}

.header-status {
  font-size: 12px;
  opacity: 0.9;
  display: flex;
  align-items: center;
  gap: 6px;
}

.status-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #10b981;
  animation: pulse 2s infinite;
}

.status-dot.waiting {
  background: #f59e0b;
}

.status-dot.human {
  background: #10b981;
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.5; }
}

.header-right {
  display: flex;
  gap: 8px;
}

.header-btn {
  width: 36px;
  height: 36px;
  background: rgba(255, 255, 255, 0.15);
  border: none;
  border-radius: 10px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s;
  color: white;
}

.header-btn:hover {
  background: rgba(255, 255, 255, 0.25);
}

.header-btn.danger:hover {
  background: #ef4444;
}

.header-btn svg {
  width: 18px;
  height: 18px;
}

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  background: #f8fafc;
  scroll-behavior: smooth;
}

.chat-messages::-webkit-scrollbar {
  width: 6px;
}

.chat-messages::-webkit-scrollbar-track {
  background: transparent;
}

.chat-messages::-webkit-scrollbar-thumb {
  background: #e2e8f0;
  border-radius: 3px;
}

.welcome-area {
  text-align: center;
  padding: 60px 20px;
}

.welcome-icon {
  width: 80px;
  height: 80px;
  margin: 0 auto 20px;
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.welcome-icon svg {
  width: 40px;
  height: 40px;
  color: white;
}

.welcome-area h4 {
  font-size: 18px;
  color: #1e293b;
  margin-bottom: 8px;
}

.welcome-area p {
  font-size: 14px;
  color: #64748b;
}

.message-item {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
  animation: messageIn 0.3s ease;
}

@keyframes messageIn {
  from { opacity: 0; transform: translateY(10px); }
  to { opacity: 1; transform: translateY(0); }
}

.message-item.user {
  flex-direction: row-reverse;
}

.message-avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 600;
  flex-shrink: 0;
}

.message-item.assistant .message-avatar {
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%);
  color: white;
}

.message-item.user .message-avatar {
  background: #64748b;
  color: white;
}

.message-item.agent .message-avatar {
  background: linear-gradient(135deg, #10b981 0%, #34d399 100%);
  color: white;
}

.message-content {
  max-width: 75%;
}

.message-name {
  font-size: 11px;
  color: #64748b;
  margin-bottom: 4px;
}

.message-item.user .message-name {
  text-align: right;
}

.message-bubble {
  padding: 14px 18px;
  border-radius: 18px;
  font-size: 14px;
  line-height: 1.6;
  word-break: break-word;
}

.message-item.assistant .message-bubble {
  background: white;
  color: #1e293b;
  border-bottom-left-radius: 4px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
}

.message-item.user .message-bubble {
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%);
  color: white;
  border-bottom-right-radius: 4px;
}

.message-item.agent .message-bubble {
  background: linear-gradient(135deg, #ecfdf5 0%, #d1fae5 100%);
  color: #065f46;
  border-bottom-left-radius: 4px;
  border: 1px solid #a7f3d0;
}

.message-time {
  font-size: 11px;
  color: #94a3b8;
  margin-top: 4px;
}

.message-item.user .message-time {
  text-align: right;
}

/* 置信度和引用展示样式 */
.message-details {
  margin-top: 8px;
  border-top: 1px solid rgba(0, 0, 0, 0.05);
  padding-top: 8px;
}

.details-toggle {
  background: none;
  border: none;
  color: #6366f1;
  font-size: 12px;
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 4px;
  transition: background-color 0.2s;
}

.details-toggle:hover {
  background: rgba(99, 102, 241, 0.1);
}

.details-content {
  margin-top: 8px;
  padding: 10px;
  background: #f8fafc;
  border-radius: 8px;
}

.confidence-info {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
  font-size: 13px;
}

.confidence-label {
  color: #64748b;
  font-weight: 500;
}

.confidence-value {
  font-weight: 600;
  padding: 2px 8px;
  border-radius: 4px;
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.confidence-value.confidence-high {
  background: #dcfce7;
  color: #166534;
}

.confidence-value.confidence-medium {
  background: #fed7aa;
  color: #c2410c;
}

.confidence-value.confidence-low {
  background: #fee2e2;
  color: #b91c1c;
}

.confidence-tag {
  font-size: 11px;
  opacity: 0.8;
}

.confidence-tip {
  margin-top: 4px;
  font-size: 12px;
  color: #b91c1c;
  background: #fee2e2;
  padding: 4px 8px;
  border-radius: 4px;
}

.sources-info {
  margin-top: 8px;
}

.sources-title {
  font-size: 12px;
  font-weight: 600;
  color: #334155;
  margin-bottom: 8px;
}

.source-item {
  background: white;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 8px;
  margin-bottom: 6px;
  transition: box-shadow 0.2s;
}

.source-item:hover {
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

.source-header {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 6px;
}

.source-icon {
  font-size: 14px;
}

.source-name {
  font-size: 13px;
  font-weight: 600;
  color: #334155;
  flex: 1;
}

.source-score {
  font-size: 11px;
  color: #64748b;
  background: #f1f5f9;
  padding: 2px 6px;
  border-radius: 3px;
}

.source-content {
  font-size: 12px;
  color: #64748b;
  line-height: 1.5;
  padding-left: 20px;
}

.no-sources {
  font-size: 12px;
  color: #94a3b8;
  font-style: italic;
}

/* 展开动画 */
.expand-enter-active, .expand-leave-active {
  transition: all 0.3s ease;
  max-height: 500px;
  overflow: hidden;
}

.expand-enter, .expand-leave-to {
  opacity: 0;
  max-height: 0;
}

.typing-indicator {
  display: flex;
  gap: 4px;
  padding: 14px 18px;
  background: white;
  border-radius: 18px;
  border-bottom-left-radius: 4px;
  width: fit-content;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
}

.typing-indicator span {
  width: 8px;
  height: 8px;
  background: #6366f1;
  border-radius: 50%;
  animation: typing 1.4s infinite ease-in-out;
}

.typing-indicator span:nth-child(2) { animation-delay: 0.2s; }
.typing-indicator span:nth-child(3) { animation-delay: 0.4s; }

@keyframes typing {
  0%, 60%, 100% { transform: translateY(0); }
  30% { transform: translateY(-8px); }
}

.system-message {
  text-align: center;
  margin: 16px 0;
}

.system-message span {
  background: #e2e8f0;
  color: #64748b;
  padding: 6px 16px;
  border-radius: 20px;
  font-size: 12px;
}

.waiting-banner {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  padding: 16px;
  background: linear-gradient(135deg, #fef3c7 0%, #fde68a 100%);
  border-radius: 12px;
  margin: 10px 0;
  color: #92400e;
  font-size: 14px;
}

.waiting-spinner {
  width: 18px;
  height: 18px;
  border: 2px solid #f59e0b;
  border-top-color: transparent;
  border-radius: 50%;
  animation: spin 1s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.chat-input-area {
  padding: 16px 20px;
  background: white;
  border-top: 1px solid #e2e8f0;
  flex-shrink: 0;
}

.input-wrapper {
  display: flex;
  gap: 12px;
  align-items: flex-end;
}

.input-wrapper textarea {
  flex: 1;
  border: 2px solid #e2e8f0;
  border-radius: 16px;
  padding: 12px 16px;
  font-size: 14px;
  font-family: inherit;
  resize: none;
  outline: none;
  transition: all 0.2s;
  max-height: 120px;
  line-height: 1.5;
}

.input-wrapper textarea:focus {
  border-color: #6366f1;
  box-shadow: 0 0 0 4px rgba(99, 102, 241, 0.1);
}

.input-wrapper textarea::placeholder {
  color: #94a3b8;
}

.send-btn {
  width: 48px;
  height: 48px;
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%);
  border: none;
  border-radius: 14px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s;
  flex-shrink: 0;
}

.send-btn:hover:not(:disabled) {
  transform: scale(1.05);
  box-shadow: 0 4px 16px rgba(99, 102, 241, 0.4);
}

.send-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.send-btn svg {
  width: 20px;
  height: 20px;
  color: white;
}

.history-drawer-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.5);
  z-index: 1000;
  display: flex;
  justify-content: flex-end;
}

.history-drawer {
  width: 320px;
  height: 100%;
  background: white;
  display: flex;
  flex-direction: column;
  box-shadow: -10px 0 40px rgba(0, 0, 0, 0.1);
}

.drawer-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20px;
  border-bottom: 1px solid #e2e8f0;
}

.drawer-header h3 {
  font-size: 18px;
  font-weight: 600;
  color: #1e293b;
}

.close-btn {
  width: 36px;
  height: 36px;
  background: #f1f5f9;
  border: none;
  border-radius: 10px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s;
}

.close-btn:hover {
  background: #e2e8f0;
}

.close-btn svg {
  width: 18px;
  height: 18px;
  color: #64748b;
}

.drawer-body {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
}

.empty-state {
  text-align: center;
  padding: 60px 20px;
  color: #94a3b8;
}

.empty-state svg {
  width: 48px;
  height: 48px;
  margin-bottom: 16px;
}

.empty-state p {
  font-size: 14px;
}

.conversation-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.conversation-item {
  display: flex;
  gap: 12px;
  padding: 14px;
  background: #f8fafc;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.2s;
  border: 2px solid transparent;
}

.conversation-item:hover {
  background: #f1f5f9;
}

.conversation-item.active {
  background: linear-gradient(135deg, #eef2ff 0%, #e0e7ff 100%);
  border-color: #6366f1;
}

.conversation-icon {
  width: 40px;
  height: 40px;
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%);
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.conversation-icon svg {
  width: 20px;
  height: 20px;
  color: white;
}

.conversation-info {
  flex: 1;
  min-width: 0;
}

.conversation-title {
  font-size: 14px;
  font-weight: 500;
  color: #1e293b;
  margin-bottom: 4px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.conversation-preview {
  font-size: 12px;
  color: #64748b;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.drawer-footer {
  padding: 16px 20px;
  border-top: 1px solid #e2e8f0;
}

.clear-btn {
  width: 100%;
  padding: 12px;
  background: #fef2f2;
  border: 1px solid #fecaca;
  border-radius: 10px;
  color: #dc2626;
  font-size: 14px;
  font-family: inherit;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  transition: all 0.2s;
}

.clear-btn:hover:not(:disabled) {
  background: #fee2e2;
}

.clear-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.clear-btn svg {
  width: 16px;
  height: 16px;
}

.drawer-enter-active,
.drawer-leave-active {
  transition: all 0.3s ease;
}

.drawer-enter-active .history-drawer,
.drawer-leave-active .history-drawer {
  transition: transform 0.3s ease;
}

.drawer-enter-from,
.drawer-leave-to {
  opacity: 0;
}

.drawer-enter-from .history-drawer,
.drawer-leave-to .history-drawer {
  transform: translateX(100%);
}

.markdown-body {
  line-height: 1.6;
}

.markdown-body :deep(p) {
  margin: 0 0 10px 0;
}

.markdown-body :deep(p:last-child) {
  margin-bottom: 0;
}

.markdown-body :deep(code) {
  background: #f1f5f9;
  padding: 2px 6px;
  border-radius: 4px;
  font-family: 'Monaco', 'Consolas', monospace;
  font-size: 13px;
}

.markdown-body :deep(pre) {
  background: #1e293b;
  color: #e2e8f0;
  padding: 12px 16px;
  border-radius: 8px;
  overflow-x: auto;
  margin: 10px 0;
}

.markdown-body :deep(pre code) {
  background: transparent;
  padding: 0;
  color: inherit;
}

.markdown-body :deep(ul),
.markdown-body :deep(ol) {
  margin: 10px 0;
  padding-left: 20px;
}

.markdown-body :deep(li) {
  margin: 4px 0;
}

.markdown-body :deep(a) {
  color: #6366f1;
  text-decoration: none;
}

.markdown-body :deep(a:hover) {
  text-decoration: underline;
}

@media (max-width: 480px) {
  .chat-container {
    border-radius: 0;
  }

  .history-drawer {
    width: 100%;
  }
}
</style>
