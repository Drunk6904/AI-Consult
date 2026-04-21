<template>
  <div class="customer-service-panel">
    <div class="panel-header">
      <h2>人工客服</h2>
      <div class="panel-header-actions">
        <div class="status-switcher">
          <span class="status-label">当前状态：</span>
          <el-radio-group v-model="currentStatus" @change="handleStatusChange" size="small">
            <el-radio-button value="ONLINE">在线</el-radio-button>
            <el-radio-button value="BUSY">忙碌</el-radio-button>
            <el-radio-button value="OFFLINE">离线</el-radio-button>
          </el-radio-group>
        </div>
        <el-button type="primary" @click="refreshRequests" :loading="loading">
          <el-icon><Refresh /></el-icon>
          刷新
        </el-button>
      </div>
    </div>

    <div class="service-container">
      <!-- 左侧：请求列表 -->
      <div class="sidebar">
        <!-- 在线客服列表 -->
        <div class="section online-agents-section">
          <h3>在线客服</h3>
          <el-empty v-if="onlineAgents.length === 0" description="暂无在线客服" />
          <div v-else class="agent-list">
            <div
              v-for="agent in onlineAgents"
              :key="agent.id"
              class="agent-item"
              :class="{ 'is-current-user': agent.agentId === authStore.user?.id }"
            >
              <div class="agent-info">
                <div class="agent-avatar">
                  <el-avatar :size="32" icon="User" />
                </div>
                <div class="agent-details">
                  <div class="agent-name">客服 {{ agent.agentId }}</div>
                  <div class="agent-workload">
                    <el-progress 
                      :percentage="getAgentLoadPercentage(agent)" 
                      :stroke-width="6"
                      :show-text="false"
                      :color="getAgentLoadColor(agent)"
                    />
                    <span class="workload-text">
                      {{ agent.currentConcurrent }}/{{ agent.maxConcurrent }}
                    </span>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 待处理请求 -->
        <div class="section">
          <h3>待处理请求</h3>
          <el-empty v-if="pendingRequests.length === 0" description="暂无待处理请求" />
          <div v-else class="request-list">
            <div
              v-for="request in pendingRequests"
              :key="request.id"
              class="request-item"
              @click="selectPendingRequest(request)"
            >
              <div class="request-item-header">
                <el-tag type="warning" size="small">待处理</el-tag>
                <span class="request-time">{{ formatTime(request.createdAt) }}</span>
              </div>
              <div class="request-user">用户 ID: {{ request.userId }}</div>
              <div class="request-preview">{{ request.reason || '无问题描述' }}</div>
            </div>
          </div>
        </div>

        <!-- 我的会话 -->
        <div class="section">
          <h3>我的会话</h3>
          <el-empty v-if="myRequests.length === 0" description="暂无进行中的会话" />
          <div v-else class="request-list">
            <div
              v-for="request in myRequests"
              :key="request.id"
              class="request-item"
              :class="{ active: currentRequest?.id === request.id && currentRequest?.status === 1 }"
              @click="selectMyRequest(request)"
            >
              <div class="request-item-header">
                <el-tag type="success" size="small">进行中</el-tag>
                <span class="request-time">{{ formatTime(request.createdAt) }}</span>
              </div>
              <div class="request-user">用户 ID: {{ request.userId }}</div>
              <div class="request-preview">{{ request.reason || '无问题描述' }}</div>
            </div>
          </div>
        </div>
        
        <!-- 历史会话（按用户分组） -->
        <div class="section">
          <h3>历史会话</h3>
          <el-empty v-if="historyRequests.length === 0" description="暂无历史会话" />
          <div v-else class="request-list">
            <div
              v-for="(userGroup, index) in groupedHistoryRequests"
              :key="'user-' + userGroup.userId"
              class="user-group"
            >
              <div 
                class="user-group-header"
                :class="{ active: currentUserId === userGroup.userId }"
                @click="selectUserHistory(userGroup)"
              >
                <div class="request-item-header">
                  <el-tag type="info" size="small">用户 {{ userGroup.userId }}</el-tag>
                  <span class="request-time">{{ userGroup.sessionCount }} 轮会话</span>
                </div>
                <div class="request-preview">最近: {{ formatTime(userGroup.lastTime) }}</div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 右侧：聊天区域 -->
      <div class="chat-area">
        <div v-if="!currentRequest && !currentUserId" class="empty-chat">
          <el-empty description="请选择左侧的请求开始服务" />
        </div>

        <template v-else>
          <!-- 聊天头部 -->
          <div class="chat-header">
            <div class="chat-header-info">
              <h4>
                用户 {{ currentRequest ? currentRequest.userId : currentUserId }}
                <span class="user-status-dot" :class="'status-' + userOnlineStatus"></span>
                <span class="user-status-text">{{ userStatusLabel }}</span>
              </h4>
              <span v-if="currentRequest && currentRequest.status === 1" class="session-status session-status--active">会话中</span>
              <span v-else-if="currentRequest && currentRequest.status === 2" class="session-status session-status--ended">已结束</span>
              <span v-else-if="currentUserId" class="session-status session-status--ended">历史记录</span>
            </div>
            <div v-if="currentRequest && currentRequest.status === 1" class="chat-header-actions">
              <el-button type="warning" size="small" @click="openTransferDialog">
                <el-icon><Switch /></el-icon>
                转接会话
              </el-button>
              <el-button type="danger" size="small" @click="endSession">
                <el-icon><CircleClose /></el-icon>
                结束会话
              </el-button>
            </div>
          </div>

          <!-- 消息区域 -->
          <div class="chat-messages" ref="messagesContainer">
            <!-- AI 历史记录分隔线 -->
            <div v-if="aiHistory.length > 0" class="history-divider">
              <span>以下是用户与 AI 的对话记录</span>
            </div>

            <!-- AI 历史消息 -->
            <div
              v-for="message in aiHistory"
              :key="'ai-' + message.id"
              class="message-item"
              :class="(message.role === 'assistant' || message.role === 'agent') ? 'message-right' : 'message-left'"
            >
              <div class="message-avatar">
                <el-avatar v-if="message.role === 'assistant'" :size="36" class="ai-avatar">
                  AI
                </el-avatar>
                <el-avatar v-else-if="message.role === 'agent'" :size="36" class="agent-avatar">
                  客服
                </el-avatar>
                <el-avatar v-else :size="36" icon="User" />
              </div>
              <div class="message-content">
                <div class="message-sender">
                  <el-tag v-if="message.role === 'assistant'" type="primary" size="small">AI客服</el-tag>
                  <el-tag v-else-if="message.role === 'agent'" type="success" size="small">客服人员</el-tag>
                  <el-tag v-else type="info" size="small">用户</el-tag>
                </div>
                <div class="message-bubble">{{ message.content }}</div>
                <div class="message-time">{{ message.time }}</div>
              </div>
            </div>

            <!-- 转人工分隔线 -->
            <div v-if="aiHistory.length > 0 || chatMessages.length > 0" class="handover-divider">
              <span>用户已转接至人工客服</span>
            </div>

            <!-- 系统消息（去重，只显示最新的一条） -->
            <div
              v-if="uniqueSystemMessage"
              class="system-message"
            >
              <span class="system-bubble">{{ uniqueSystemMessage.content }}</span>
            </div>

            <!-- 人工客服消息（带轮次分隔线） -->
            <template v-for="(item, index) in messagesWithDividers" :key="item.id || 'divider-' + index">
              <!-- 轮次分隔线 -->
              <div v-if="item.isDivider" class="session-round-divider">
                <span>第 {{ item.round }} 轮转人工 - {{ formatTime(item.time) }}</span>
              </div>
              <!-- 消息 -->
              <div
                v-else
                class="message-item"
                :class="item.senderType === 'agent' || item.senderType === 'ai' ? 'message-right' : 'message-left'"
              >
                <div class="message-avatar">
                  <el-avatar
                    v-if="item.senderType === 'agent'"
                    :size="36"
                    class="agent-avatar"
                  >
                    客服
                  </el-avatar>
                  <el-avatar
                    v-else-if="item.senderType === 'ai'"
                    :size="36"
                    class="ai-avatar"
                  >
                    AI
                  </el-avatar>
                  <el-avatar v-else :size="36" icon="User" />
                </div>
                <div class="message-content">
                  <div class="message-sender">
                    <el-tag v-if="item.senderType === 'agent'" type="success" size="small">
                      客服人员{{ item.senderName ? ` - ${item.senderName}` : '' }}
                    </el-tag>
                    <el-tag v-else-if="item.senderType === 'ai'" type="primary" size="small">AI客服</el-tag>
                    <el-tag v-else type="info" size="small">
                      用户{{ item.senderName ? ` - ${item.senderName}` : '' }}
                    </el-tag>
                  </div>
                  <div class="message-bubble">{{ item.content }}</div>
                  <div class="message-time">{{ formatTime(item.createdAt) }}</div>
                </div>
              </div>
            </template>
          </div>

          <!-- 输入区域 -->
          <div v-if="currentRequest && currentRequest.status === 1" class="chat-input-area">
            <div class="input-wrapper">
              <el-alert
                v-if="showInactivityReminder"
                title="用户长时间未响应"
                :description="'用户已 ' + inactivityMinutes + ' 分钟未回复'"
                type="warning"
                :closable="false"
                show-icon
                class="inactivity-alert"
              >
                <template #default>
                  <div class="alert-actions">
                    <el-button size="small" type="primary" @click="sendReminderToUser">
                      发送提醒
                    </el-button>
                    <el-button size="small" type="danger" @click="endSession">
                      结束会话
                    </el-button>
                  </div>
                </template>
              </el-alert>
              <el-input
                v-model="inputMessage"
                type="textarea"
                :rows="showInactivityReminder ? 2 : 3"
                placeholder="请输入回复内容..."
                @keydown.enter.exact.prevent="sendMessage"
                resize="none"
              />
              <el-button
                type="primary"
                @click="sendMessage"
                :loading="sending"
                :disabled="!inputMessage.trim()"
              >
                <el-icon><Promotion /></el-icon>
                发送
              </el-button>
            </div>
          </div>
          <div v-else-if="currentRequest" class="chat-input-area chat-input-area--disabled">
            <el-input
              type="textarea"
              :rows="3"
              placeholder="此会话已结束，无法发送新消息"
              disabled
              resize="none"
            />
          </div>
          <div v-else-if="currentUserId" class="chat-input-area chat-input-area--disabled">
            <el-input
              type="textarea"
              :rows="3"
              placeholder="查看历史记录模式，无法发送新消息"
              disabled
              resize="none"
            />
          </div>
        </template>
      </div>
    </div>

    <!-- 转接对话框 -->
    <el-dialog
      v-model="transferDialogVisible"
      title="转接会话"
      width="500px"
    >
      <div class="transfer-dialog-content">
        <p class="transfer-info">将会话从 <strong>客服 {{ authStore.user?.id }}</strong> 转接给：</p>
        <el-radio-group v-model="selectedTargetAgentId" class="transfer-agent-list">
          <el-radio 
            v-for="agent in availableTransferAgents" 
            :key="agent.id" 
            :value="agent.agentId"
            class="transfer-agent-radio"
          >
            <div class="transfer-agent-item">
              <div class="agent-info">
                <div class="agent-avatar">
                  <el-avatar :size="32" icon="User" />
                </div>
                <div class="agent-details">
                  <div class="agent-name">客服 {{ agent.agentId }}</div>
                  <div class="agent-workload">
                    <el-progress 
                      :percentage="getAgentLoadPercentage(agent)" 
                      :stroke-width="6"
                      :show-text="false"
                      :color="getAgentLoadColor(agent)"
                    />
                    <span class="workload-text">
                      {{ agent.currentConcurrent }}/{{ agent.maxConcurrent }}
                    </span>
                  </div>
                </div>
              </div>
            </div>
          </el-radio>
        </el-radio-group>
        <el-empty v-if="availableTransferAgents.length === 0" description="暂无可转接的在线客服" />
      </div>
      <template #footer>
        <el-button @click="transferDialogVisible = false">取消</el-button>
        <el-button 
          type="primary" 
          @click="confirmTransfer" 
          :disabled="!selectedTargetAgentId"
          :loading="transferring"
        >
          确认转接
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Refresh, CircleClose, Promotion, Switch } from '@element-plus/icons-vue'
import { customerServiceApi } from '@/services/customerService'
import { wsService } from '@/services/websocket'
import { useAuthStore } from '@/stores/auth'

const authStore = useAuthStore()

const pendingRequests = ref([])
const myRequests = ref([])
const historyRequests = ref([])
const currentRequest = ref(null)
const currentUserId = ref(null)
const transferRecords = ref([])
const chatMessages = ref([])
const aiHistory = ref([])
const inputMessage = ref('')
const loading = ref(false)
const sending = ref(false)
const messagesContainer = ref(null)
const currentSubscribedRecordId = ref(null)

const currentStatus = ref('OFFLINE')
const onlineAgents = ref([])
const transferDialogVisible = ref(false)
const selectedTargetAgentId = ref(null)
const transferring = ref(false)

const userOnlineStatus = ref('offline')
const userInactivityTimer = ref(null)
const inactivityAlert = ref(null)
const showInactivityReminder = ref(false)
const inactivityMinutes = ref(0)

// 计算属性：按用户分组的历史会话
const groupedHistoryRequests = computed(() => {
  const userMap = new Map()
  
  historyRequests.value.forEach(request => {
    const userId = request.userId
    if (!userMap.has(userId)) {
      userMap.set(userId, {
        userId,
        sessions: [],
        sessionCount: 0,
        lastTime: request.updatedAt
      })
    }
    const group = userMap.get(userId)
    group.sessions.push(request)
    group.sessionCount++
    if (new Date(request.updatedAt) > new Date(group.lastTime)) {
      group.lastTime = request.updatedAt
    }
  })
  
  return Array.from(userMap.values()).sort((a, b) => 
    new Date(b.lastTime) - new Date(a.lastTime)
  )
})

// 计算属性：带轮次分隔线的消息列表
const messagesWithDividers = computed(() => {
  const result = []
  const filteredMessages = chatMessages.value.filter(m => m.messageType !== 'system')
  
  if (filteredMessages.length === 0) return result
  
  let currentRecordId = null
  let round = 0
  const recordTimeMap = new Map()
  
  transferRecords.value.forEach(record => {
    recordTimeMap.set(record.id, record.createdAt)
  })
  
  filteredMessages.forEach((message, index) => {
    if (message.recordId !== currentRecordId) {
      currentRecordId = message.recordId
      round++
      result.push({
        isDivider: true,
        round,
        time: recordTimeMap.get(message.recordId) || message.createdAt,
        recordId: message.recordId
      })
    }
    result.push({
      ...message,
      isDivider: false
    })
  })
  
  return result
})

// 计算属性：获取唯一的系统消息（去重，只显示最新的一条）
const uniqueSystemMessage = computed(() => {
  const systemMessages = chatMessages.value.filter(m => m.messageType === 'system')
  if (systemMessages.length === 0) return null
  
  // 去重：按内容去重，保留最新的一条
  const uniqueMessages = []
  const seen = new Set()
  for (let i = systemMessages.length - 1; i >= 0; i--) {
    const msg = systemMessages[i]
    if (!seen.has(msg.content)) {
      seen.add(msg.content)
      uniqueMessages.unshift(msg)
    }
  }
  return uniqueMessages.length > 0 ? uniqueMessages[uniqueMessages.length - 1] : null
})

// 获取待处理请求
const fetchPendingRequests = async () => {
  loading.value = true
  try {
    const response = await customerServiceApi.getPendingRequests()
    pendingRequests.value = response.data || []
  } catch (err) {
    ElMessage.error('获取请求列表失败')
    console.error(err)
  } finally {
    loading.value = false
  }
}

// 获取进行中会话
const fetchMyRequests = async () => {
  try {
    const response = await customerServiceApi.getMyRequests()
    myRequests.value = response.data || []
  } catch (err) {
    console.error('获取我的会话失败', err)
  }
}

// 获取历史会话
const fetchHistoryRequests = async () => {
  try {
    const response = await customerServiceApi.getHistoryRequests()
    historyRequests.value = response.data || []
  } catch (err) {
    console.error('获取历史会话失败', err)
  }
}

// 刷新请求列表
const refreshRequests = () => {
  fetchPendingRequests()
  fetchMyRequests()
  fetchHistoryRequests()
  ElMessage.success('刷新成功')
}

// 选择待处理请求（抢单）
const selectPendingRequest = async (request) => {
  console.log('[CustomerService] 点击抢单，request:', request)
  try {
    await ElMessageBox.confirm(
      `确定要接用户 ${request.userId} 的客服请求吗？`,
      '确认接单',
      {
        confirmButtonText: '接单',
        cancelButtonText: '取消',
        type: 'info'
      }
    )

    console.log('[CustomerService] 确认接单，调用 grabRequest API, recordId:', request.id)
    const response = await customerServiceApi.grabRequest(request.id)
    console.log('[CustomerService] grabRequest 响应:', response)
    
    if (response && response.code === 200) {
      ElMessage.success('接单成功')
      pendingRequests.value = pendingRequests.value.filter(r => r.id !== request.id)
      myRequests.value.push(response.data)
      selectMyRequest(response.data)
    } else {
      ElMessage.error(response?.message || response?.error || '接单失败')
    }
  } catch (err) {
    if (err !== 'cancel') {
      ElMessage.error('接单失败')
      console.error('[CustomerService] 抢单异常:', err)
    }
  }
}

// 选择我的会话
const selectMyRequest = async (request) => {
  currentRequest.value = request
  chatMessages.value = []
  aiHistory.value = []
  showInactivityReminder.value = false
  inactivityMinutes.value = 0

  await loadChatHistory(request.id)

  subscribeToChatMessages(request.id)
}

// 选择历史会话
const selectHistoryRequest = async (request) => {
  currentRequest.value = request
  currentUserId.value = null
  chatMessages.value = []
  aiHistory.value = []
  transferRecords.value = []

  // 加载聊天记录
  await loadChatHistory(request.id)
  
  // 取消任何订阅（历史会话不需要订阅）
  if (currentSubscribedRecordId.value) {
    wsService.unsubscribeChatMessages(currentSubscribedRecordId.value)
    currentSubscribedRecordId.value = null
  }
}

// 选择用户历史记录（多轮合并显示）
const selectUserHistory = async (userGroup) => {
  currentUserId.value = userGroup.userId
  currentRequest.value = null
  chatMessages.value = []
  aiHistory.value = []
  transferRecords.value = []

  try {
    const response = await customerServiceApi.getUserChatHistory(userGroup.userId)
    if (response && response.code === 200) {
      chatMessages.value = response.data.messages || []
      transferRecords.value = response.data.transferRecords || []
    }
  } catch (err) {
    console.error('加载用户历史记录失败:', err)
    ElMessage.error('加载历史记录失败')
  }
  
  // 取消任何订阅（历史会话不需要订阅）
  if (currentSubscribedRecordId.value) {
    wsService.unsubscribeChatMessages(currentSubscribedRecordId.value)
    currentSubscribedRecordId.value = null
  }
}

// 加载聊天记录
const loadChatHistory = async (recordId) => {
  try {
    const response = await customerServiceApi.getChatHistory(recordId)
    if (response && response.code === 200) {
      chatMessages.value = response.data.messages || []
      // 解析并加载AI历史记录
      if (response.data.aiHistory) {
        try {
          aiHistory.value = JSON.parse(response.data.aiHistory)
        } catch (e) {
          console.error('解析AI历史记录失败:', e)
          aiHistory.value = []
        }
      }
    }
  } catch (err) {
    console.error('加载聊天记录失败:', err)
  }
}

// 发送消息
const sendMessage = async () => {
  if (!inputMessage.value.trim() || !currentRequest.value) return

  sending.value = true
  try {
    // 只通过 HTTP 发送，后端会通过 WebSocket 推送给双方
    await customerServiceApi.sendMessage(
      currentRequest.value.id,
      inputMessage.value,
      'agent'
    )

    inputMessage.value = ''
    scrollToBottom()
  } catch (err) {
    ElMessage.error('发送失败')
    console.error(err)
  } finally {
    sending.value = false
  }
}

// 结束会话
const endSession = async () => {
  if (!currentRequest.value) return

  try {
    await ElMessageBox.confirm(
      '确定要结束当前会话吗？结束后用户将无法再发送消息。',
      '结束会话',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    const response = await customerServiceApi.completeRequest(currentRequest.value.id)
    if (response && response.code === 200) {
      ElMessage.success('会话已结束')
      // 刷新会话列表
      fetchMyRequests()
      fetchHistoryRequests()
      currentRequest.value = null
      chatMessages.value = []
    } else {
      ElMessage.error(response?.message || response?.error || '操作失败')
    }
  } catch (err) {
    if (err !== 'cancel') {
      ElMessage.error('操作失败')
      console.error(err)
    }
  }
}

// 订阅会话消息
const subscribeToChatMessages = (newRecordId) => {
  console.log('管理端订阅聊天消息频道:', newRecordId)
  
  // 如果已有订阅，先取消旧订阅
  if (currentSubscribedRecordId.value && currentSubscribedRecordId.value !== newRecordId) {
    wsService.unsubscribeChatMessages(currentSubscribedRecordId.value)
  }
  
  wsService.subscribeToChatMessages(newRecordId, (message) => {
    console.log('========== [管理端收到WebSocket消息] ==========')
    console.log('message:', message)
    console.log('message.senderType:', message.senderType)
    console.log('==============================================')
    
    if (message.type === 'system' && message.eventType === 'user_status_change') {
      updateUserStatus(message.status)
      return
    }
    
    if (message.senderType === 'user') {
      resetUserActivity()
      showInactivityReminder.value = false
    }
    
    const exists = chatMessages.value.some(m => m.id === message.id)
    if (!exists) {
      chatMessages.value.push(message)
      nextTick(() => {
        scrollToBottom()
      })
    }
  })
  
  currentSubscribedRecordId.value = newRecordId
}

// 滚动到底部
const scrollToBottom = () => {
  if (messagesContainer.value) {
    messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
  }
}

// 格式化时间
const formatTime = (timeString) => {
  if (!timeString) return ''
  const date = new Date(timeString)
  return date.toLocaleString('zh-CN')
}

const availableTransferAgents = computed(() => {
  return onlineAgents.value.filter(agent => agent.agentId !== authStore.user?.id)
})

const getAgentLoadPercentage = (agent) => {
  if (!agent.maxConcurrent || agent.maxConcurrent === 0) return 0
  return Math.round((agent.currentConcurrent / agent.maxConcurrent) * 100)
}

const getAgentLoadColor = (agent) => {
  const percentage = getAgentLoadPercentage(agent)
  if (percentage >= 80) return '#f56c6c'
  if (percentage >= 50) return '#e6a23c'
  return '#67c23a'
}

const fetchOnlineAgents = async () => {
  try {
    const response = await customerServiceApi.getOnlineAgents()
    onlineAgents.value = response.data || []
  } catch (err) {
    console.error('获取在线客服列表失败', err)
  }
}

const fetchCurrentWorkload = async () => {
  try {
    const response = await customerServiceApi.getAgentWorkload()
    if (response && response.data) {
      currentStatus.value = response.data.status || 'OFFLINE'
    }
  } catch (err) {
    console.error('获取负载信息失败', err)
  }
}

const handleStatusChange = async (newStatus) => {
  try {
    await customerServiceApi.updateAgentStatus(newStatus)
    ElMessage.success('状态已更新为：' + (newStatus === 'ONLINE' ? '在线' : newStatus === 'BUSY' ? '忙碌' : '离线'))
    fetchOnlineAgents()
  } catch (err) {
    ElMessage.error('状态更新失败')
    console.error(err)
  }
}

const openTransferDialog = () => {
  if (!currentRequest.value) return
  selectedTargetAgentId.value = null
  transferDialogVisible.value = true
  fetchOnlineAgents()
}

const confirmTransfer = async () => {
  if (!currentRequest.value || !selectedTargetAgentId.value) return
  transferring.value = true
  try {
    const response = await customerServiceApi.transferSession(
      currentRequest.value.id,
      selectedTargetAgentId.value
    )
    if (response && response.code === 200) {
      ElMessage.success('转接成功')
      transferDialogVisible.value = false
      currentRequest.value = null
      chatMessages.value = []
      fetchMyRequests()
      fetchOnlineAgents()
    } else {
      ElMessage.error(response?.message || response?.error || '转接失败')
    }
  } catch (err) {
    ElMessage.error('转接失败')
    console.error(err)
  } finally {
    transferring.value = false
  }
}

// WebSocket 连接和订阅
const connectWebSocket = async () => {
  try {
    const token = authStore.token
    if (!token) return

    await wsService.connect(token)

    // 订阅客服请求通知
    wsService.subscribeToAgentRequests((message) => {
      if (message.type === 'new_request') {
        ElMessage.info('有新的客服请求')
        fetchPendingRequests()
      }
    })

    // 订阅当前客服的消息频道
    if (authStore.user?.id) {
      wsService.subscribeToAgentMessages(authStore.user.id, (message) => {
        console.log('收到客服频道消息:', message)
        
        if (message.type === 'session_completed') {
          ElMessage.info('会话已结束')
          fetchMyRequests()
          fetchHistoryRequests()
          fetchOnlineAgents()
          if (currentRequest.value?.id === message.recordId) {
            currentRequest.value = null
            chatMessages.value = []
          }
        } else if (message.type === 'user_left') {
          ElMessage.info(`用户 ${message.userId} 已离开会话`)
          fetchMyRequests()
          fetchHistoryRequests()
          fetchOnlineAgents()
          if (currentRequest.value?.id === message.recordId) {
            currentRequest.value = null
            chatMessages.value = []
          }
        } else if (message.type === 'session_transferred_out') {
          ElMessage.info(`会话已转接给客服 ${message.toAgentId}`)
          fetchMyRequests()
          fetchHistoryRequests()
          fetchOnlineAgents()
          if (currentRequest.value?.id === message.recordId) {
            currentRequest.value = null
            chatMessages.value = []
          }
        } else if (message.type === 'session_transferred_in') {
          ElMessage.info(`收到转接会话，来自客服 ${message.fromAgentId}`)
          fetchMyRequests()
          fetchOnlineAgents()
        } else if (message.type === 'new_transfer_assigned') {
          ElMessage.info('有新的客服请求已分配')
          fetchMyRequests()
          fetchOnlineAgents()
        }
      })
    }
  } catch (err) {
    console.error('WebSocket 连接失败:', err)
  }
}

const userStatusLabel = computed(() => {
  const map = { online: '在线', away: '离开', offline: '离线' }
  return map[userOnlineStatus.value] || '离线'
})

const clearInactivityTimer = () => {
  if (userInactivityTimer.value) {
    clearTimeout(userInactivityTimer.value)
    userInactivityTimer.value = null
  }
  if (inactivityAlert.value) {
    clearTimeout(inactivityAlert.value)
    inactivityAlert.value = null
  }
}

const startInactivityTimers = () => {
  clearInactivityTimer()
  
  inactivityAlert.value = setTimeout(() => {
    showInactivityReminder.value = true
    inactivityMinutes.value = 5
    
    const updateMinutes = () => {
      inactivityMinutes.value++
      if (showInactivityReminder.value) {
        inactivityAlert.value = setTimeout(updateMinutes, 60000)
      }
    }
  }, 5 * 60 * 1000)
}

const sendReminderToUser = async () => {
  if (!currentRequest.value) return
  try {
    await customerServiceApi.sendMessage(
      currentRequest.value.id,
      '温馨提示：您已超过' + inactivityMinutes.value + '分钟未回复，请问还有什么需要帮助的吗？',
      'agent'
    )
    showInactivityReminder.value = false
    clearInactivityTimer()
    ElMessage.success('提醒已发送')
  } catch (err) {
    ElMessage.error('发送提醒失败')
    console.error(err)
  }
}

const updateUserStatus = (status) => {
  userOnlineStatus.value = status
  if (status === 'online') {
    startInactivityTimers()
  } else {
    clearInactivityTimer()
  }
}

const resetUserActivity = () => {
  if (userOnlineStatus.value === 'online') {
    startInactivityTimers()
  }
}

// 生命周期
onMounted(() => {
  fetchPendingRequests()
  fetchMyRequests()
  fetchHistoryRequests()
  fetchOnlineAgents()
  fetchCurrentWorkload()
  connectWebSocket()
})

onUnmounted(() => {
  if (currentSubscribedRecordId.value) {
    wsService.unsubscribeChatMessages(currentSubscribedRecordId.value)
  }
  clearInactivityTimer()
  wsService.disconnect()
})
</script>

<style scoped>
.customer-service-panel {
  padding: 20px;
  background-color: #f5f7fa;
  min-height: 100vh;
}

.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  background-color: #fff;
  padding: 20px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.panel-header h2 {
  margin: 0;
  font-size: 20px;
  color: #303133;
}

.service-container {
  display: flex;
  gap: 20px;
  height: calc(100vh - 140px);
}

.sidebar {
  width: 320px;
  background-color: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  overflow-y: auto;
}

.section {
  padding: 16px;
  border-bottom: 1px solid #ebeef5;
}

.section:last-child {
  border-bottom: none;
}

.section h3 {
  margin: 0 0 12px 0;
  font-size: 14px;
  color: #606266;
  font-weight: 600;
}

.request-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.request-item {
  padding: 12px;
  border-radius: 6px;
  background-color: #f5f7fa;
  cursor: pointer;
  transition: all 0.3s;
}

.request-item:hover {
  background-color: #e6f7ff;
}

.request-item.active {
  background-color: #1890ff;
  color: #fff;
}

.request-item.active .request-time,
.request-item.active .request-user,
.request-item.active .request-preview {
  color: #fff;
}

.request-item-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.request-time {
  font-size: 12px;
  color: #909399;
}

.request-user {
  font-size: 14px;
  font-weight: 500;
  margin-bottom: 4px;
}

.request-preview {
  font-size: 12px;
  color: #909399;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.chat-area {
  flex: 1;
  background-color: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.empty-chat {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
}

.chat-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  border-bottom: 1px solid #ebeef5;
  background-color: #fafafa;
}

.chat-header-info h4 {
  margin: 0 0 4px 0;
  font-size: 16px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.user-status-dot {
  display: inline-block;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
}

.user-status-dot.status-online {
  background-color: #67c23a;
  box-shadow: 0 0 6px rgba(103, 194, 58, 0.6);
}

.user-status-dot.status-away {
  background-color: #e6a23c;
  box-shadow: 0 0 6px rgba(230, 162, 60, 0.6);
}

.user-status-dot.status-offline {
  background-color: #f56c6c;
  box-shadow: 0 0 6px rgba(245, 108, 108, 0.6);
}

.user-status-text {
  font-size: 12px;
  font-weight: normal;
  color: #909399;
}

.session-status {
  font-size: 12px;
}

.session-status--active {
  color: #67c23a;
}

.session-status--ended {
  color: #909399;
}

.chat-header-actions {
  display: flex;
  gap: 8px;
}

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  background-color: #f5f5f5;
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

.message-right {
  flex-direction: row-reverse;
}

.message-left {
  flex-direction: row;
}

.message-avatar {
  flex-shrink: 0;
}

.ai-avatar {
  background-color: #9b59b6;
  color: white;
  font-size: 14px;
  font-weight: bold;
}

.agent-avatar {
  background-color: #67c23a;
  color: white;
  font-size: 12px;
  font-weight: bold;
}

.message-content {
  max-width: 60%;
}

.message-sender {
  font-size: 12px;
  margin-bottom: 4px;
}

.message-bubble {
  padding: 12px 16px;
  border-radius: 8px;
  line-height: 1.5;
  word-break: break-word;
}

.message-right .message-bubble {
  background: #409eff;
  color: white;
  border-bottom-right-radius: 0;
}

.message-left .message-bubble {
  background: white;
  color: #303133;
  border-bottom-left-radius: 0;
  border: 1px solid #e4e7ed;
}

.message-time {
  font-size: 12px;
  color: #999;
  margin-top: 4px;
}

.chat-input-area {
  padding: 16px 20px;
  border-top: 1px solid #ebeef5;
  background-color: #fff;
}

.chat-input-area .input-wrapper {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.chat-input-area .input-wrapper {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 8px;
}

.inactivity-alert {
  width: 100%;
}

.inactivity-alert :deep(.el-alert__content) {
  width: 100%;
}

.alert-actions {
  margin-top: 10px;
  display: flex;
  gap: 8px;
  justify-content: flex-end;
}

.chat-input-area :deep(.el-textarea__inner) {
  width: 100%;
}

.chat-input-area--disabled {
  background-color: #f5f7fa;
}

.chat-input-area :deep(.el-textarea__inner) {
  flex: 1;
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

.user-group {
  margin-bottom: 8px;
}

.user-group-header {
  padding: 12px;
  border-radius: 6px;
  background-color: #f5f7fa;
  cursor: pointer;
  transition: all 0.3s;
}

.user-group-header:hover {
  background-color: #e6f7ff;
}

.user-group-header.active {
  background-color: #1890ff;
  color: #fff;
}

.user-group-header.active .request-time,
.user-group-header.active .request-preview {
  color: #fff;
}

.session-round-divider {
  text-align: center;
  margin: 16px 0;
  position: relative;
}

.session-round-divider::before {
  content: '';
  position: absolute;
  top: 50%;
  left: 0;
  right: 0;
  height: 1px;
  background-color: #dcdfe6;
}

.session-round-divider span {
  position: relative;
  background-color: #f5f5f5;
  padding: 0 12px;
  font-size: 12px;
  color: #409eff;
  font-weight: 500;
}

.panel-header-actions {
  display: flex;
  align-items: center;
  gap: 16px;
}

.status-switcher {
  display: flex;
  align-items: center;
  gap: 8px;
}

.status-label {
  font-size: 14px;
  color: #606266;
  font-weight: 500;
}

.online-agents-section {
  background-color: #f0f9ff;
}

.agent-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.agent-item {
  padding: 10px 12px;
  border-radius: 6px;
  background-color: #fff;
  border: 1px solid #e4e7ed;
  transition: all 0.3s;
}

.agent-item.is-current-user {
  border-color: #409eff;
  background-color: #ecf5ff;
}

.agent-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

.agent-avatar {
  flex-shrink: 0;
}

.agent-details {
  flex: 1;
  min-width: 0;
}

.agent-name {
  font-size: 14px;
  font-weight: 500;
  color: #303133;
  margin-bottom: 6px;
}

.agent-workload {
  display: flex;
  align-items: center;
  gap: 8px;
}

.agent-workload .workload-text {
  font-size: 12px;
  color: #909399;
  white-space: nowrap;
}

.transfer-dialog-content {
  padding: 0 10px;
}

.transfer-info {
  margin-bottom: 16px;
  font-size: 14px;
  color: #606266;
}

.transfer-agent-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  width: 100%;
}

.transfer-agent-radio {
  width: 100%;
  margin-right: 0;
  padding: 8px 12px;
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  transition: all 0.3s;
}

.transfer-agent-radio:hover {
  border-color: #409eff;
  background-color: #f5f7fa;
}

.transfer-agent-radio.is-checked {
  border-color: #409eff;
  background-color: #ecf5ff;
}

.transfer-agent-item {
  width: 100%;
}
</style>
