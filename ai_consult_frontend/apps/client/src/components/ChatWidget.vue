<template>
  <div class="chat-widget">
    <div class="chat-widget-container" :style="{ height: height + 'px' }">
      <!-- 标题栏 -->
      <div class="chat-header">
        <div class="header-left">
          <el-button link @click="$router.push('/')">
            <el-icon><ArrowLeft /></el-icon>
          </el-button>
          <span class="chat-title">{{ chatTitle }}</span>
          <el-tag v-if="chatStore.sessionMode === 'human'" size="small" type="danger" class="mode-tag">
            人工客服
          </el-tag>
          <el-tag v-else-if="chatStore.isWaiting" size="small" type="warning" class="mode-tag">
            等待接入
          </el-tag>
        </div>
        <div class="header-right">
          <el-button 
            v-if="chatStore.sessionMode === 'human'" 
            link 
            type="danger"
            @click="leaveSession"
            :disabled="chatStore.isWaiting"
            title="离开会话"
          >
            <el-icon><Switch /></el-icon>
            离开
          </el-button>
          <el-button 
            v-else 
            link 
            @click="transferToAgent" 
            title="转人工客服"
          >
            <el-icon><Service /></el-icon>
          </el-button>
          <el-button link @click="showHistory = true">
            <el-icon><Clock /></el-icon>
          </el-button>
          <!-- WebSocket 测试按钮（开发环境） -->
          <el-button 
            link 
            @click="testWebSocket"
            title="测试 WebSocket"
            style="color: #ff9800;"
          >
            <el-icon><Connection /></el-icon>
            测试
          </el-button>
        </div>
      </div>
      
      <!-- 消息列表 -->
      <div class="chat-messages" ref="messagesContainer">
        <div v-if="allMessages.length === 0" class="welcome-message">
          <el-empty :description="chatStore.sessionMode === 'human' ? '正在为您转接人工客服...' : '有什么可以帮您？'" />
        </div>
        
        <!-- 系统提示消息 -->
        <div v-for="msg in allMessages" :key="msg.id" 
             class="message-item"
             :class="{
               'message-ai': msg.role === 'assistant' || msg.role === 'agent',
               'message-user': msg.role === 'user',
               'message-system': msg.role === 'system'
             }">
          
          <!-- 系统消息特殊样式 -->
          <div v-if="msg.role === 'system'" class="system-message">
            <span>{{ msg.content }}</span>
          </div>
          
          <!-- 普通消息 -->
          <template v-else>
            <div class="message-avatar">
              <el-avatar v-if="msg.role === 'assistant'" icon="Service" />
              <el-avatar v-else-if="msg.role === 'agent'" icon="User" class="agent-avatar" />
              <el-avatar v-else icon="User" />
            </div>
            <div class="message-content">
              <div class="message-bubble" :class="{ 'agent-bubble': msg.role === 'agent' }">
                <div v-if="msg.role === 'assistant'" class="markdown-content" v-html="renderMarkdown(msg.content)"></div>
                <span v-else>{{ msg.content }}</span>
              </div>
              <div class="message-time">
                {{ formatTime(msg.timestamp) }}
              </div>
            </div>
          </template>
        </div>
        
        <!-- AI 思考中 -->
        <div v-if="chatStore.loading && chatStore.sessionMode === 'ai'" class="message-item message-ai">
          <div class="message-avatar">
            <el-avatar icon="Service" />
          </div>
          <div class="message-content">
            <div class="message-bubble loading">
              <el-icon class="is-loading"><Loading /></el-icon>
              <span>思考中...</span>
            </div>
          </div>
        </div>
        
        <!-- 等待客服接入提示 -->
        <div v-if="chatStore.isWaiting" class="waiting-notice">
          <el-icon class="is-pulse"><Loading /></el-icon>
          <span>正在为您转接人工客服，请稍候...</span>
        </div>
      </div>
      
      <!-- 输入区域 -->
      <div class="chat-input-area">
        <el-input
          v-model="inputMessage"
          type="textarea"
          :rows="3"
          placeholder="请输入您的问题..."
          @keydown.enter.exact.prevent="sendMessage"
          resize="none"
          :disabled="chatStore.isSessionCompleted"
        />
        <el-button 
          type="primary" 
          @click="sendMessage" 
          :loading="chatStore.loading" 
          :disabled="!inputMessage.trim() || chatStore.isSessionCompleted"
        >
          <el-icon><Promotion /></el-icon>
          发送
        </el-button>
      </div>
    </div>
    
    <!-- 历史对话侧边栏 -->
    <el-drawer v-model="showHistory" title="历史对话" size="300px">
      <el-empty v-if="chatStore.conversations.length === 0" description="暂无历史对话" />
      <el-collapse v-else accordion>
        <el-collapse-item v-for="session in chatStore.conversations" :key="session.sessionKey" :name="session.sessionKey">
          <template #title>
            <div class="session-title">
              <el-icon><Clock /></el-icon>
              <span>{{ session.title || '新对话' }}</span>
            </div>
          </template>
          <div class="session-content" @click="loadSession(session.sessionKey)">
            {{ session.lastMessagePreview || '暂无消息' }}
          </div>
        </el-collapse-item>
      </el-collapse>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft, Service, Promotion, Clock, ChatLineSquare, Loading, Switch } from '@element-plus/icons-vue'
import { useChatStore } from '@/stores/chat'
import { useAuthStore } from '@/stores/auth'
import { customerServiceApi } from '@/services/customerService'
import { wsService } from '@/services/websocket'
import { aiChatApi } from '@/services/aiChat'

const renderMarkdown = (text) => {
  if (!text) return ''
  
  let html = text
  
  // 转义HTML特殊字符
  html = html
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
  
  // 代码块 ```
  html = html.replace(/```(\w*)\n([\s\S]*?)```/g, '<pre><code class="language-$1">$2</code></pre>')
  
  // 行内代码 `
  html = html.replace(/`([^`]+)`/g, '<code>$1</code>')
  
  // 标题
  html = html.replace(/^### (.+)$/gm, '<h3>$1</h3>')
  html = html.replace(/^## (.+)$/gm, '<h2>$1</h2>')
  html = html.replace(/^# (.+)$/gm, '<h1>$1</h1>')
  
  // 粗体和斜体
  html = html.replace(/\*\*\*(.+?)\*\*\*/g, '<strong><em>$1</em></strong>')
  html = html.replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
  html = html.replace(/\*(.+?)\*/g, '<em>$1</em>')
  html = html.replace(/___(.+?)___/g, '<strong><em>$1</em></strong>')
  html = html.replace(/__(.+?)__/g, '<strong>$1</strong>')
  html = html.replace(/_(.+?)_/g, '<em>$1</em>')
  
  // 链接
  html = html.replace(/\[([^\]]+)\]\(([^)]+)\)/g, '<a href="$2" target="_blank">$1</a>')
  
  // 无序列表
  html = html.replace(/^\* (.+)$/gm, '<li>$1</li>')
  html = html.replace(/(<li>.*<\/li>\n?)+/g, '<ul>$&</ul>')
  
  // 有序列表
  html = html.replace(/^\d+\. (.+)$/gm, '<li>$1</li>')
  
  // 引用
  html = html.replace(/^&gt; (.+)$/gm, '<blockquote>$1</blockquote>')
  
  // 分割线
  html = html.replace(/^---$/gm, '<hr>')
  html = html.replace(/^\*\*\*$/gm, '<hr>')
  
  // 换行处理
  html = html.replace(/\n\n/g, '</p><p>')
  html = html.replace(/\n/g, '<br>')
  
  // 包装段落
  html = '<p>' + html + '</p>'
  
  // 清理空段落
  html = html.replace(/<p><\/p>/g, '')
  html = html.replace(/<p>(<h[1-6]>)/g, '$1')
  html = html.replace(/(<\/h[1-6]>)<\/p>/g, '$1')
  html = html.replace(/<p>(<ul>)/g, '$1')
  html = html.replace(/(<\/ul>)<\/p>/g, '$1')
  html = html.replace(/<p>(<pre>)/g, '$1')
  html = html.replace(/(<\/pre>)<\/p>/g, '$1')
  html = html.replace(/<p>(<blockquote>)/g, '$1')
  html = html.replace(/(<\/blockquote>)<\/p>/g, '$1')
  html = html.replace(/<p>(<hr>)<\/p>/g, '$1')
  
  return html
}

const props = defineProps({
  height: {
    type: Number,
    default: 800
  }
})

const router = useRouter()
const chatStore = useChatStore()
const authStore = useAuthStore()

const inputMessage = ref('')
const showHistory = ref(false)
const messagesContainer = ref(null)
const currentRecordId = ref(null)
const hasSubscribedUserQueue = ref(false)

// 计算属性
const chatTitle = computed(() => {
  if (chatStore.sessionMode === 'human') {
    return '人工客服'
  } else if (chatStore.isWaiting) {
    return '等待接入'
  }
  return '智能客服'
})

const allMessages = computed(() => {
  // 合并普通消息和系统消息
  const messages = [...chatStore.currentMessages]
  
  // 添加系统消息（如果有）
  const systemMessages = chatStore.getSystemMessages()
  systemMessages.forEach(sysMsg => {
    messages.push({
      ...sysMsg,
      role: 'system'
    })
  })
  
  // 按时间排序
  return messages.sort((a, b) => a.timestamp - b.timestamp)
})

// 格式化时间
const formatTime = (timestamp) => {
  if (!timestamp) return ''
  const date = new Date(timestamp)
  return date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}

// 滚动到底部
const scrollToBottom = () => {
  nextTick(() => {
    if (messagesContainer.value) {
      messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
    }
  })
}

// 转人工客服
const transferToAgent = async () => {
  if (!authStore.isAuthenticated) {
    ElMessage.warning('请先登录')
    router.push('/login')
    return
  }

  try {
    await ElMessageBox.confirm(
      '确定要转接人工客服吗？',
      '转人工客服',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'info'
      }
    )

    // 开始等待
    chatStore.startWaitingForAgent()
    
    // 添加系统消息
    chatStore.addSystemMessage('--- 用户已转接至人工客服 ---')
    
    // 调用 API
    const aiHistory = JSON.stringify(chatStore.currentMessages)
    const result = await customerServiceApi.requestAgent('需要人工客服帮助', aiHistory)
    
    if (result && result.code === 200) {
      if (result.data && result.data.exists) {
        ElMessage.info('您有一个进行中的会话')
        // 加载现有会话
        await loadExistingSession(result.data.recordId)
      } else {
        ElMessage.success('正在为您转接...')
        // 等待客服接入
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

// 加载现有会话
const loadExistingSession = async (recordId) => {
  // TODO: 从后端加载会话消息
  subscribeToAgentMessages()
}

// 订阅客服消息
const subscribeToAgentMessages = () => {
  console.log('[ChatWidget] 开始订阅客服消息，用户 ID:', authStore.user?.id)
  console.log('[ChatWidget] WebSocket 连接状态:', wsService.isConnected())
  console.log('[ChatWidget] 是否已订阅用户队列:', hasSubscribedUserQueue.value)
  
  // 如果已经订阅过，不再重复订阅
  if (hasSubscribedUserQueue.value) {
    console.log('[ChatWidget] 用户队列已订阅，跳过重复订阅')
    return
  }
  
  if (!wsService.isConnected()) {
    console.log('[ChatWidget] WebSocket 未连接，开始连接...')
    wsService.connect(authStore.token)
  }
  
  // 订阅用户服务通知频道
  const destination = `/topic/user/${authStore.user?.id}/service`
  console.log('[ChatWidget] 准备订阅频道：', destination)
  
  wsService.subscribeToUserQueue(authStore.user?.id, (message) => {
    console.log('[ChatWidget] 收到服务通知:', message)
    
    if (message.type === 'agent_assigned') {
      // 客服已接单
      console.log('[ChatWidget] 客服已接单，切换模式')
      chatStore.stopWaitingForAgent()
      chatStore.addSystemMessage('客服已接入，请开始沟通')
      chatStore.switchSessionMode('human')
      ElMessage.success('客服已接入')
      
      // 订阅聊天消息频道
      console.log('[ChatWidget] 准备订阅聊天消息频道，recordId:', message.recordId)
      console.log('[ChatWidget] 当前已订阅的 recordId:', currentRecordId.value)
      
      // 如果已有订阅，先取消旧订阅
      if (currentRecordId.value && currentRecordId.value !== message.recordId) {
        console.log('[ChatWidget] 取消旧订阅，recordId:', currentRecordId.value)
        wsService.unsubscribeChatMessages(currentRecordId.value)
      }
      
      currentRecordId.value = message.recordId
      console.log('[ChatWidget] 订阅聊天消息频道：/topic/chat/' + message.recordId + '/messages')
      wsService.subscribeToChatMessages(message.recordId, (chatMessage) => {
        console.log('[ChatWidget] 收到聊天消息:', chatMessage)
        // 将聊天消息添加到消息列表
        chatStore.addMessage(chatMessage.senderType === 'agent' ? 'agent' : 'user', chatMessage.content)
      })
    } else if (message.type === 'session_completed') {
      // 会话已结束
      chatStore.stopWaitingForAgent()
      chatStore.addSystemMessage('--- 会话已结束 ---')
      
      // 取消聊天消息订阅
      if (currentRecordId.value) {
        wsService.unsubscribeChatMessages(currentRecordId.value)
        currentRecordId.value = null
      }
      
      chatStore.leaveSession()
      ElMessage.info('会话已结束')
    }
  })
  
  hasSubscribedUserQueue.value = true
  console.log('[ChatWidget] 订阅完成，标记为已订阅')
}

// WebSocket 测试函数
const testWebSocket = async () => {
  console.log('========== [WebSocket 测试按钮被点击] ==========')
  
  const userId = authStore.user?.id
  console.log('当前用户 ID:', userId)
  
  // 测试订阅状态
  const status = wsService.testReceive(userId)
  console.log('WebSocket 状态:', status)
  
  if (!status.hasUserQueueSubscription) {
    ElMessage.warning('未找到用户队列订阅，请刷新页面后重试')
    return
  }
  
  // 调用后端测试接口发送测试消息
  try {
    const response = await fetch('/api/v1/test/websocket/send-to-user/' + userId, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': 'Bearer ' + authStore.token
      },
      body: JSON.stringify({
        type: 'test_message',
        content: '这是一条测试消息 - ' + new Date().toLocaleTimeString(),
        timestamp: Date.now()
      })
    })
    
    const result = await response.json()
    console.log('后端测试接口响应:', result)
    
    if (result.success) {
      ElMessage.success('测试消息已发送，请检查控制台日志')
      console.log('✓ 测试消息发送成功')
    } else {
      ElMessage.error('发送失败：' + (result.error || '未知错误'))
      console.error('✗ 测试消息发送失败:', result.error)
    }
  } catch (error) {
    ElMessage.error('调用失败：' + error.message)
    console.error('✗ 调用后端测试接口失败:', error)
  }
  
  console.log('===========================================')
}

// 离开会话
const leaveSession = async () => {
  if (!currentRecordId.value) {
    ElMessage.error('没有可用的会话')
    return
  }
  
  try {
    await ElMessageBox.confirm(
      '确定要离开当前会话吗？',
      '离开会话',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    // 先保存 recordId
    const recordId = currentRecordId.value
    console.log('[ChatWidget] 用户主动离开会话，取消订阅，recordId:', recordId)
    
    // 取消聊天消息订阅，防止重复订阅
    if (recordId) {
      wsService.unsubscribeChatMessages(recordId)
      currentRecordId.value = null
    }
    
    // 调用 API 离开会话
    await customerServiceApi.leaveSession(recordId)
    
    // 添加系统消息
    chatStore.addSystemMessage('--- 用户已离开人工客服，转回 AI 客服 ---')
    
    // 切换回 AI 模式
    chatStore.leaveSession()
    
    ElMessage.success('已离开会话')
  } catch (err) {
    if (err !== 'cancel') {
      ElMessage.error('离开失败')
      console.error(err)
    }
  }
}

// 发送消息
const sendMessage = async () => {
  if (!inputMessage.value.trim() || chatStore.loading) return
  
  const content = inputMessage.value
  inputMessage.value = ''
  
  // 如果没有当前会话，创建一个新会话
  if (!chatStore.currentSessionId) {
    const newSession = chatStore.createConversation('新对话', null)
    console.log('[ChatWidget] 创建新会话:', newSession)
  }
  
  // 如果在等待人工客服期间
  if (chatStore.isWaiting) {
    // 添加用户消息
    chatStore.addMessage('user', content)
    scrollToBottom()
    // 消息已保存，但不调用 AI
    return
  }
  
  // 如果在人工客服模式
  if (chatStore.sessionMode === 'human') {
    // 发送消息给客服 - 等收到 WebSocket 消息后再显示
    if (!currentRecordId.value) {
      ElMessage.error('没有可用的会话')
      inputMessage.value = content
      return
    }
    
    try {
      console.log('[ChatWidget] 发送消息给客服，recordId:', currentRecordId.value)
      const result = await customerServiceApi.sendMessage(currentRecordId.value, content, 'user')
      
      if (result && result.code === 200) {
        console.log('[ChatWidget] 消息发送成功')
      } else {
        ElMessage.error(result?.message || '发送失败')
        // 发送失败，重新显示消息
        inputMessage.value = content
      }
    } catch (err) {
      console.error('[ChatWidget] 发送消息失败:', err)
      ElMessage.error('发送失败')
      // 发送失败，重新显示消息
      inputMessage.value = content
    }
    return
  }
  
  // AI 模式：添加用户消息并调用 AI 接口
  chatStore.addMessage('user', content)
  scrollToBottom()
  
  try {
    chatStore.loading = true
    
    // 调用 Dify API
    const response = await callDifyAPI(content)
    
    if (response) {
      // 添加 AI 回复
      chatStore.addMessage('assistant', response)
      scrollToBottom()
    }
  } catch (error) {
    console.error('[ChatWidget] AI 调用失败:', error)
    chatStore.addMessage('assistant', '抱歉，我暂时无法回答您的问题，请稍后再试。')
  } finally {
    chatStore.loading = false
  }
}

// 调用 AI 聊天 API（通过后端转发到 Dify）
const callDifyAPI = async (query) => {
  try {
    const currentConversation = chatStore.currentConversation
    const sessionId = chatStore.currentSessionId
    const conversationId = currentConversation?.difyConversationId || null
    const userId = authStore.user?.id?.toString() || 'anonymous'

    console.log('[ChatWidget] 调用 AI 聊天 API:', {
      query: query.substring(0, 50) + '...',
      userId,
      sessionId,
      conversationId
    })

    // 调用后端 API
    const response = await aiChatApi.sendMessage(query, userId, sessionId, conversationId)

    console.log('[ChatWidget] AI 聊天 API 响应:', response)

    if (response && response.success) {
      const data = response.data

      // 更新会话的 Dify conversation_id
      if (data.conversationId && currentConversation) {
        currentConversation.difyConversationId = data.conversationId
        chatStore.saveToLocalStorage()
        console.log('[ChatWidget] 更新 Dify conversation_id:', data.conversationId)
      }

      return data.answer
    } else {
      throw new Error(response?.message || 'AI 调用失败')
    }
  } catch (error) {
    console.error('[ChatWidget] AI 调用失败:', error)
    throw error
  }
}

// 加载会话
const loadSession = async (sessionKey) => {
  chatStore.selectConversation(sessionKey)
  showHistory.value = false
  
  // 从后端加载最新消息
  if (authStore.isAuthenticated) {
    await chatStore.loadMessagesFromCloud(sessionKey)
  }
  
  scrollToBottom()
}

// 生命周期
onMounted(async () => {
  // 初始化 WebSocket
  if (!wsService.isConnected()) {
    wsService.connect()
  }
  
  // 加载历史会话 (按当前用户 ID 隔离)
  chatStore.initializeFromLocalStorage()
  
  // 从后端同步会话
  if (authStore.isAuthenticated) {
    await chatStore.syncFromCloud()
  }
  
  // 如果有历史会话，加载最后一个会话
  if (chatStore.conversations.length > 0) {
    const lastSession = chatStore.conversations[0]
    console.log('[ChatWidget] 加载最后一次会话:', lastSession)
    chatStore.selectConversation(lastSession.sessionKey)
    
    // 从后端加载消息
    await chatStore.loadMessagesFromCloud(lastSession.sessionKey)
  } else {
    // 如果没有会话，创建初始欢迎消息
    const newSession = chatStore.createConversation('新对话', null)
    // 添加欢迎消息
    chatStore.addMessage('assistant', '您好！我是智能客服助手，有什么可以帮助您的吗？')
    console.log('[ChatWidget] 初始化欢迎消息')
  }
})

onUnmounted(() => {
  // 清理 WebSocket 订阅
  // wsService.unsubscribeAll()
})
</script>

<style scoped>
.chat-widget {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.chat-widget-container {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: #f5f5f5;
}

.chat-header {
  max-height: 7%;
  min-height: 7%;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 15px 20px;
  background: white;
  border-bottom: 1px solid #e6e6e6;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.chat-title {
  font-size: 18px;
  font-weight: bold;
}

.mode-tag {
  margin-left: 8px;
}

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  max-height: 80%;
}

.welcome-message {
  display: flex;
  justify-content: center;
  padding-top: 100px;
}

.message-item {
  display: flex;
  gap: 10px;
  margin-bottom: 20px;
}

.message-ai {
  flex-direction: row;
}

.message-user {
  flex-direction: row-reverse;
}

.message-system {
  justify-content: center;
  width: 100%;
  margin: 15px 0;
}

.system-message {
  background: #f0f0f0;
  color: #666;
  padding: 8px 16px;
  border-radius: 20px;
  font-size: 13px;
  text-align: center;
}

.message-avatar {
  flex-shrink: 0;
}

.agent-avatar {
  background: #67c23a;
}

.message-content {
  max-width: 70%;
}

.message-bubble {
  padding: 12px 16px;
  border-radius: 8px;
  background: white;
  line-height: 1.5;
}

.agent-bubble {
  background: #f0f9ff;
  border: 1px solid #bae7ff;
}

.message-ai .message-bubble {
  border-bottom-left-radius: 0;
}

.message-user .message-bubble {
  background: #1890ff;
  color: white;
  border-bottom-right-radius: 0;
}

.message-bubble.loading {
  display: flex;
  align-items: center;
  gap: 8px;
}

.message-time {
  font-size: 12px;
  color: #999;
  margin-top: 5px;
}

.waiting-notice {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 15px;
  background: #fff7e6;
  border-radius: 8px;
  margin: 10px 0;
  color: #fa8c16;
}

.chat-input-area {
  min-height: 13%;
  max-height: 13%;
  padding: 20px;
  background: white;
  border-top: 1px solid #e6e6e6;
  display: flex;
  gap: 10px;
  align-items: flex-end;
}

.chat-input-area :deep(.el-textarea__inner) {
  flex: 1;
}

.session-title {
  display: flex;
  align-items: center;
  gap: 8px;
}

.session-content {
  font-size: 14px;
  color: #666;
  padding: 10px;
  cursor: pointer;
}

.session-content:hover {
  background: #f5f5f5;
}

.markdown-content {
  line-height: 1.6;
}

.markdown-content :deep(p) {
  margin: 0 0 10px 0;
}

.markdown-content :deep(p:last-child) {
  margin-bottom: 0;
}

.markdown-content :deep(code) {
  background: #f5f5f5;
  padding: 2px 6px;
  border-radius: 4px;
  font-family: 'Consolas', 'Monaco', monospace;
  font-size: 13px;
}

.markdown-content :deep(pre) {
  background: #282c34;
  color: #abb2bf;
  padding: 12px 16px;
  border-radius: 8px;
  overflow-x: auto;
  margin: 10px 0;
}

.markdown-content :deep(pre code) {
  background: transparent;
  padding: 0;
  color: inherit;
}

.markdown-content :deep(ul),
.markdown-content :deep(ol) {
  margin: 10px 0;
  padding-left: 20px;
}

.markdown-content :deep(li) {
  margin: 4px 0;
}

.markdown-content :deep(h1),
.markdown-content :deep(h2),
.markdown-content :deep(h3),
.markdown-content :deep(h4),
.markdown-content :deep(h5),
.markdown-content :deep(h6) {
  margin: 15px 0 10px 0;
  font-weight: bold;
}

.markdown-content :deep(h1) { font-size: 1.4em; }
.markdown-content :deep(h2) { font-size: 1.3em; }
.markdown-content :deep(h3) { font-size: 1.2em; }

.markdown-content :deep(blockquote) {
  border-left: 4px solid #1890ff;
  padding-left: 12px;
  margin: 10px 0;
  color: #666;
}

.markdown-content :deep(a) {
  color: #1890ff;
  text-decoration: none;
}

.markdown-content :deep(a:hover) {
  text-decoration: underline;
}

.markdown-content :deep(table) {
  border-collapse: collapse;
  width: 100%;
  margin: 10px 0;
}

.markdown-content :deep(th),
.markdown-content :deep(td) {
  border: 1px solid #e6e6e6;
  padding: 8px 12px;
  text-align: left;
}

.markdown-content :deep(th) {
  background: #f5f5f5;
  font-weight: bold;
}

.markdown-content :deep(hr) {
  border: none;
  border-top: 1px solid #e6e6e6;
  margin: 15px 0;
}
</style>
