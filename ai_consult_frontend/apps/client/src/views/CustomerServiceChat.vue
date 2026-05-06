<template>
  <div class="customer-service-chat">
    <!-- 聊天窗口头部 -->
    <div class="chat-header">
      <div class="header-left">
        <el-button link @click="goBack">
          <el-icon><ArrowLeft /></el-icon>
        </el-button>
        <div class="header-info">
          <span class="header-title">人工客服</span>
          <span v-if="currentAgent" class="agent-name">客服 {{ currentAgent.id }}</span>
        </div>
      </div>
      <div class="header-status">
        <el-tag v-if="isConnected && !sessionEnded" type="success" size="small">会话中</el-tag>
        <el-tag v-else-if="sessionEnded" type="info" size="small">已结束</el-tag>
        <el-tag v-else type="warning" size="small">连接中...</el-tag>
      </div>
    </div>

    <!-- 消息展示区域 -->
    <div class="chat-messages" ref="messagesContainer">
      <!-- AI 历史记录分隔线 -->
      <div v-if="aiHistory.length > 0" class="history-divider">
        <span>以下是您与 AI 的对话记录</span>
      </div>

      <!-- AI 历史消息 -->
      <div
        v-for="message in aiHistory"
        :key="'ai-' + message.id"
        class="message-item"
        :class="message.role === 'assistant' ? 'message-ai' : 'message-user'"
      >
        <div class="message-avatar">
          <el-avatar v-if="message.role === 'assistant'" :size="36" icon="Service" />
          <el-avatar v-else :size="36" icon="User" />
        </div>
        <div class="message-content">
          <div class="message-bubble">{{ message.content }}</div>
          <div class="message-time">{{ message.time }}</div>
        </div>
      </div>

      <!-- 转人工分隔线 -->
      <div v-if="aiHistory.length > 0 || chatMessages.length > 0" class="handover-divider">
        <span>已转接至人工客服</span>
      </div>

      <!-- 系统消息 -->
      <div
        v-for="message in chatMessages.filter(m => m.messageType === 'system')"
        :key="'sys-' + message.id"
        class="system-message"
      >
        <span class="system-bubble">{{ message.content }}</span>
      </div>

      <!-- 人工客服消息 -->
      <div
        v-for="message in chatMessages"
        :key="message.id"
        class="message-item"
        :class="message.senderType === 'user' ? 'message-user' : 'message-agent'"
      >
        <div class="message-avatar">
          <el-avatar
            v-if="message.senderType === 'agent'"
            :size="36"
            icon="Service"
            class="agent-avatar"
          />
          <el-avatar v-else :size="36" icon="User" />
        </div>
        <div class="message-content">
          <div class="message-sender">{{ message.senderType === 'agent' ? '人工客服' : '我' }}</div>
          <div class="message-bubble">{{ message.content }}</div>
          <div class="message-time">{{ formatTime(message.createdAt) }}</div>
        </div>
      </div>

      <!-- 会话结束提示 -->
      <div v-if="sessionEnded" class="session-ended-notice">
        <span>会话已结束，如需帮助请重新申请人工客服</span>
      </div>

      <!-- 等待客服接入 -->
      <div v-if="isWaiting" class="waiting-state">
        <div class="waiting-content">
          <el-icon class="waiting-icon"><Loading /></el-icon>
          <p>正在等待客服接入...</p>
          <p class="waiting-tip">请稍候，客服人员将很快为您服务</p>
          <el-button type="primary" @click="checkWaitingStatus" :loading="checkingStatus">
            刷新状态
          </el-button>
        </div>
      </div>
    </div>

    <!-- 输入区域 -->
    <div class="chat-input-area" v-if="!sessionEnded">
      <el-input
        v-model="inputMessage"
        type="textarea"
        :rows="3"
        placeholder="请输入消息..."
        :disabled="!isConnected"
        @keydown.enter.exact.prevent="sendMessage"
        resize="none"
      />
      <el-button
        type="primary"
        @click="sendMessage"
        :loading="sending"
        :disabled="!inputMessage.trim() || !isConnected"
      >
        <el-icon><Promotion /></el-icon>
        发送
      </el-button>
    </div>

    <!-- 会话结束后操作 -->
    <div class="chat-ended-actions" v-else>
      <el-button type="primary" @click="goBack">
        <el-icon><ChatRound /></el-icon>
        返回 AI 客服
      </el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ArrowLeft, Service, Promotion, ChatRound, Loading } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { wsService } from '@/services/websocket'
import { customerServiceChatApi } from '@/services/customerServiceChat'
import { useAuthStore } from '@/stores/auth'
import { useChatStore } from '@/stores/chat'

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()
const chatStore = useChatStore()

const recordId = ref(null)
const currentAgent = ref(null)
const chatMessages = ref([])
const aiHistory = ref([])
const inputMessage = ref('')
const isConnected = ref(false)
const sending = ref(false)
const sessionEnded = ref(false)
const messagesContainer = ref(null)
const isWaiting = ref(false)
const waitingRecordId = ref(null)
const checkingStatus = ref(false)
const currentSubscribedRecordId = ref(null)
const hasSyncedAiMessages = ref(false)

// 从路由参数获取 recordId
const initFromRoute = () => {
  const { recordId: id } = route.query
  if (id) {
    recordId.value = parseInt(id)
    console.log('[CustomerServiceChat] 从路由参数获取到 recordId:', recordId.value)
    loadChatHistory()
  } else {
    // 如果没有 recordId，尝试获取用户最新的转接记录
    loadLatestRecord()
  }
}

// 加载最新的转接记录
const loadLatestRecord = async () => {
  try {
    const response = await customerServiceChatApi.getUserRecords()
    console.log('[CustomerServiceChat] getUserRecords 返回:', response)

    if (response && response.code === 200 && response.data && response.data.length > 0) {
      // 找到最新的已接单记录
      const latestRecord = response.data.find(r => r.status === 1 && r.toAgentId)
      if (latestRecord) {
        recordId.value = latestRecord.id
        currentAgent.value = { id: latestRecord.toAgentId }
        loadChatHistory()
      } else {
        // 检查是否有待处理的请求（状态为0）
        const pendingRecord = response.data.find(r => r.status === 0)
        if (pendingRecord) {
          // 进入等待状态
          waitingRecordId.value = pendingRecord.id
          isWaiting.value = true
          return
        }
        ElMessage.warning('暂无进行中的客服会话')
        goBack()
      }
    } else {
      console.log('[CustomerServiceChat] 没有记录或响应格式不对')
      ElMessage.warning('暂无客服记录')
      goBack()
    }
  } catch (err) {
    console.error('[CustomerServiceChat] 加载记录失败:', err)
    ElMessage.error('加载会话失败')
  }
}

// 加载聊天记录
const loadChatHistory = async () => {
  if (!recordId.value) return

  try {
    const response = await customerServiceChatApi.getChatHistory(recordId.value)
    if (response && response.code === 200) {
      chatMessages.value = response.data.messages || []
      // 解析并加载 AI 历史记录
      if (response.data.aiHistory) {
        try {
          aiHistory.value = JSON.parse(response.data.aiHistory)
        } catch (e) {
          console.error('解析 AI 历史记录失败:', e)
          aiHistory.value = []
        }
      }
      nextTick(() => {
        scrollToBottom()
      })

      // 订阅聊天消息频道
      subscribeToChatMessages(recordId.value)

      // 同步 AI 聊天记录到客服会话（只在第一次加载时同步）
      if (!hasSyncedAiMessages.value) {
        await syncAiMessagesToService()
        hasSyncedAiMessages.value = true
      }
    }
  } catch (err) {
    console.error('加载聊天记录失败:', err)
  }
}

// 同步 AI 聊天记录到客服会话
const syncAiMessagesToService = async () => {
  try {
    console.log('[CustomerServiceChat] 开始同步 AI 聊天记录到客服会话')
    
    // 从 chatStore 获取当前会话的 AI 消息
    const aiMessages = chatStore.getMessagesForSync().filter(m => 
      m.role === 'user' || m.role === 'assistant'
    )
    
    if (aiMessages.length === 0) {
      console.log('[CustomerServiceChat] 没有需要同步的 AI 消息')
      return
    }

    console.log('[CustomerServiceChat] 有', aiMessages.length, '条 AI 消息需要同步')
    
    // 将这些消息保存到客服会话
    await chatStore.syncAiMessagesToCustomerService(recordId.value, aiMessages)
    
    ElMessage.success('已同步 AI 聊天记录给客服')
    console.log('[CustomerServiceChat] AI 消息同步完成')
  } catch (err) {
    console.error('[CustomerServiceChat] 同步 AI 消息失败:', err)
  }
}

// 订阅聊天消息
const subscribeToChatMessages = (newRecordId) => {
  console.log('订阅聊天消息频道:', newRecordId)
  
  // 如果已有订阅，先取消旧订阅
  if (currentSubscribedRecordId.value && currentSubscribedRecordId.value !== newRecordId) {
    wsService.unsubscribeChatMessages(currentSubscribedRecordId.value)
  }
  
  wsService.subscribeToChatMessages(newRecordId, (msg) => {
    handleIncomingMessage(msg)
  })
  
  currentSubscribedRecordId.value = newRecordId
}

// 连接 WebSocket
const connectWebSocket = async () => {
  try {
    const token = authStore.token
    if (!token) {
      ElMessage.error('请先登录')
      return
    }

    await wsService.connect(token)
    isConnected.value = true

    // 订阅用户消息队列
    wsService.subscribeToUserMessages(authStore.user?.id, (message) => {
      handleIncomingMessage(message)
    })

    // 订阅用户专属服务通知（用于接收客服接单通知）
    wsService.subscribeToUserQueue(authStore.user?.id, (message) => {
      console.log('收到服务通知:', message)
      if (message.type === 'agent_assigned') {
        // 客服已接单，更新状态并加载聊天
        recordId.value = waitingRecordId.value || message.recordId
        currentAgent.value = { id: message.agentId }
        isWaiting.value = false
        waitingRecordId.value = null
        ElMessage.success('客服已接入')
        loadChatHistory()
      } else if (message.type === 'session_completed') {
        sessionEnded.value = true
        ElMessage.info('会话已结束')
      }
    })

    console.log('WebSocket 连接成功')

    // 如果已经有recordId，直接订阅聊天消息
    if (recordId.value && !isWaiting.value) {
      console.log('WebSocket连接后直接订阅聊天消息:', recordId.value)
      subscribeToChatMessages(recordId.value)
    }
  } catch (err) {
    console.error('WebSocket 连接失败:', err)
    isConnected.value = false
  }
}

// 处理接收到的消息
const handleIncomingMessage = (message) => {
  // 避免重复添加自己发送的消息
  const exists = chatMessages.value.some(m => m.id === message.id)
  if (!exists) {
    chatMessages.value.push(message)
    nextTick(() => {
      scrollToBottom()
    })

    // 标记消息为已读
    if (message.receiverId === authStore.user?.id) {
      customerServiceChatApi.markAsRead(message.id)
    }
  }
}

// 发送消息
const sendMessage = async () => {
  if (!inputMessage.value.trim() || !isConnected.value || !recordId.value) return

  sending.value = true
  const content = inputMessage.value.trim()

  try {
    // 通过 WebSocket 发送消息
    wsService.sendChatMessage(recordId.value, content, 'user', authStore.user?.id)

    // 同时通过 HTTP 发送确保消息保存
    await customerServiceChatApi.sendMessage(recordId.value, content, 'user')

    inputMessage.value = ''
    scrollToBottom()
  } catch (err) {
    ElMessage.error('发送失败')
    console.error(err)
  } finally {
    sending.value = false
  }
}

// 返回上一页
const goBack = () => {
  router.push('/chat')
}

// 滚动到底部
const scrollToBottom = () => {
  if (messagesContainer.value) {
    messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
  }
}

// 检查等待状态
const checkWaitingStatus = async () => {
  if (!waitingRecordId.value) return

  checkingStatus.value = true
  try {
    const response = await customerServiceChatApi.getUserRecords()
    if (response.success && response.data && response.data.length > 0) {
      const record = response.data.find(r => r.id === waitingRecordId.value)
      if (record && record.status === 1 && record.toAgentId) {
        recordId.value = record.id
        currentAgent.value = { id: record.toAgentId }
        isWaiting.value = false
        waitingRecordId.value = null
        ElMessage.success('客服已接入')
        loadChatHistory()
      } else if (!record) {
        ElMessage.warning('会话已取消')
        goBack()
      }
    }
  } catch (err) {
    console.error('检查状态失败:', err)
  } finally {
    checkingStatus.value = false
  }
}

// 格式化时间
const formatTime = (timeString) => {
  if (!timeString) return ''
  const date = new Date(timeString)
  return date.toLocaleString('zh-CN')
}

// 生命周期
onMounted(() => {
  initFromRoute()
  connectWebSocket()
})

onUnmounted(() => {
  if (currentSubscribedRecordId.value) {
    wsService.unsubscribeChatMessages(currentSubscribedRecordId.value)
  }
  wsService.disconnect()
})
</script>

<style scoped>
.customer-service-chat {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background-color: #f5f5f5;
}

.chat-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  background-color: #fff;
  border-bottom: 1px solid #e0e0e0;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.header-info {
  display: flex;
  flex-direction: column;
}

.header-title {
  font-size: 16px;
  font-weight: 600;
}

.agent-name {
  font-size: 12px;
  color: #909399;
}

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
}

.history-divider,
.handover-divider {
  text-align: center;
  margin: 16px 0;
  position: relative;
}

.history-divider::before,
.handover-divider::before {
  content: '';
  position: absolute;
  top: 50%;
  left: 0;
  right: 0;
  height: 1px;
  background-color: #dcdfe6;
}

.history-divider span,
.handover-divider span {
  position: relative;
  background-color: #f5f5f5;
  padding: 0 12px;
  font-size: 12px;
  color: #909399;
}

.message-item {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
}

.message-ai,
.message-agent {
  flex-direction: row;
}

.message-user {
  flex-direction: row-reverse;
}

.message-avatar {
  flex-shrink: 0;
}

.agent-avatar {
  background-color: #1890ff;
}

.message-content {
  max-width: 70%;
}

.message-sender {
  font-size: 12px;
  color: #909399;
  margin-bottom: 4px;
}

.message-bubble {
  padding: 10px 14px;
  border-radius: 8px;
  background: white;
  line-height: 1.5;
  word-break: break-word;
}

.message-ai .message-bubble,
.message-agent .message-bubble {
  background: white;
  border-bottom-left-radius: 0;
}

.message-user .message-bubble {
  background: #1890ff;
  color: white;
  border-bottom-right-radius: 0;
}

.message-time {
  font-size: 12px;
  color: #999;
  margin-top: 4px;
}

.session-ended-notice {
  text-align: center;
  margin: 20px 0;
  padding: 12px;
  background-color: #f4f4f5;
  border-radius: 4px;
}

.session-ended-notice span {
  font-size: 12px;
  color: #909399;
}

.chat-input-area {
  padding: 12px 16px;
  background-color: #fff;
  border-top: 1px solid #e0e0e0;
  display: flex;
  gap: 10px;
  align-items: flex-end;
}

.chat-input-area :deep(.el-textarea__inner) {
  flex: 1;
}

.chat-ended-actions {
  padding: 16px;
  background-color: #fff;
  border-top: 1px solid #e0e0e0;
  display: flex;
  justify-content: center;
}

.system-message {
  display: flex;
  justify-content: center;
  margin: 12px 0;
}

.system-bubble {
  background-color: #e8e8e8;
  color: #909399;
  padding: 6px 16px;
  border-radius: 12px;
  font-size: 12px;
  text-align: center;
}

.waiting-state {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100%;
  padding: 40px 20px;
}

.waiting-content {
  text-align: center;
}

.waiting-icon {
  font-size: 48px;
  color: #409eff;
  margin-bottom: 16px;
  animation: rotate 2s linear infinite;
}

@keyframes rotate {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

.waiting-content p {
  margin: 8px 0;
  color: #606266;
}

.waiting-tip {
  font-size: 12px;
  color: #909399;
  margin-bottom: 20px;
}
</style>
