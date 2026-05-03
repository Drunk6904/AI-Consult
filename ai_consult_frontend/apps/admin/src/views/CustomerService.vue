<template>
  <div class="customer-service-panel">
    <!-- 顶部状态栏 -->
    <div class="top-bar">
      <div class="top-bar-left">
        <div class="status-switcher">
          <span class="status-label">当前状态</span>
          <el-radio-group v-model="currentStatus" @change="handleStatusChange" size="small">
            <el-radio-button value="ONLINE">
              <span class="status-dot online"></span>在线
            </el-radio-button>
            <el-radio-button value="BUSY">
              <span class="status-dot busy"></span>忙碌
            </el-radio-button>
            <el-radio-button value="OFFLINE">
              <span class="status-dot offline"></span>离线
            </el-radio-button>
          </el-radio-group>
        </div>
      </div>
      
      <div class="top-bar-center">
        <div class="stats-group">
          <div class="stat-item">
            <span class="stat-value">{{ pendingRequests.length }}</span>
            <span class="stat-label">待处理</span>
          </div>
          <div class="stat-item">
            <span class="stat-value">{{ myRequests.length }}</span>
            <span class="stat-label">进行中</span>
          </div>
          <div class="stat-item">
            <span class="stat-value">{{ historyRequests.length }}</span>
            <span class="stat-label">已完成</span>
          </div>
          <div class="stat-item">
            <span class="stat-value">{{ onlineAgents.length }}</span>
            <span class="stat-label">在线客服</span>
          </div>
        </div>
      </div>
      
      <div class="top-bar-right">
        <el-tooltip :content="notificationEnabled ? '关闭通知' : '开启通知'" placement="bottom">
          <el-button 
            :type="notificationEnabled ? 'primary' : 'default'" 
            @click="toggleNotification"
            class="notification-btn"
          >
            <el-icon><Bell /></el-icon>
          </el-button>
        </el-tooltip>
        <el-button @click="refreshRequests" :loading="loading" class="refresh-btn">
          <el-icon><Refresh /></el-icon>
          刷新
        </el-button>
      </div>
    </div>
    
    <!-- 主体三栏布局 -->
    <div class="main-content">
      <!-- 左侧栏：会话列表 -->
      <div class="left-sidebar">
        <el-tabs v-model="activeTab" class="session-tabs">
          <el-tab-pane name="pending">
            <template #label>
              <span class="tab-label">
                <el-badge :value="pendingRequests.length" :hidden="pendingRequests.length === 0" :max="99">
                  待处理
                </el-badge>
              </span>
            </template>
            <div class="session-list">
              <el-empty v-if="pendingRequests.length === 0" description="暂无待处理请求" :image-size="80" />
              <div 
                v-for="request in pendingRequests" 
                :key="request.id" 
                class="session-card pending"
                @click="selectPendingRequest(request)"
              >
                <div class="session-card-header">
                  <el-avatar :size="32" class="user-avatar">{{ request.userId }}</el-avatar>
                  <div class="session-meta">
                    <span class="user-id">用户 {{ request.userId }}</span>
                    <span class="session-time">{{ formatTime(request.createdAt) }}</span>
                  </div>
                  <el-tag type="warning" size="small" effect="dark">待处理</el-tag>
                </div>
                <div class="session-card-body">
                  <p class="session-reason">{{ request.reason || '无问题描述' }}</p>
                </div>
              </div>
            </div>
          </el-tab-pane>
          
          <el-tab-pane name="active">
            <template #label>
              <span class="tab-label">
                <el-badge :value="myRequests.length" :hidden="myRequests.length === 0" :max="99" type="success">
                  进行中
                </el-badge>
              </span>
            </template>
            <div class="session-list">
              <el-empty v-if="myRequests.length === 0" description="暂无进行中会话" :image-size="80" />
              <div 
                v-for="request in myRequests" 
                :key="request.id" 
                class="session-card active"
                :class="{ selected: currentRequest?.id === request.id }"
                @click="selectMyRequest(request)"
              >
                <div class="session-card-header">
                  <el-avatar :size="32" class="user-avatar">{{ request.userId }}</el-avatar>
                  <div class="session-meta">
                    <span class="user-id">用户 {{ request.userId }}</span>
                    <span class="session-time">{{ formatTime(request.createdAt) }}</span>
                  </div>
                  <el-tag type="success" size="small" effect="dark">进行中</el-tag>
                </div>
                <div class="session-card-body">
                  <p class="session-reason">{{ request.reason || '无问题描述' }}</p>
                </div>
              </div>
            </div>
          </el-tab-pane>
          
          <el-tab-pane name="history">
            <template #label>
              <span class="tab-label">历史</span>
            </template>
            <div class="session-list">
              <el-empty v-if="groupedHistoryRequests.length === 0" description="暂无历史会话" :image-size="80" />
              <div 
                v-for="group in groupedHistoryRequests" 
                :key="group.userId" 
                class="session-card history"
                :class="{ selected: currentUserId === group.userId }"
                @click="selectUserHistory(group)"
              >
                <div class="session-card-header">
                  <el-avatar :size="32" class="user-avatar">{{ group.userId }}</el-avatar>
                  <div class="session-meta">
                    <span class="user-id">用户 {{ group.userId }}</span>
                    <span class="session-time">{{ group.sessionCount }} 轮会话</span>
                  </div>
                  <el-tag type="info" size="small">历史</el-tag>
                </div>
                <div class="session-card-body">
                  <p class="session-reason">最近: {{ formatTime(group.lastTime) }}</p>
                </div>
              </div>
            </div>
          </el-tab-pane>
        </el-tabs>
        
        <!-- 在线客服（紧凑显示） -->
        <div class="online-agents-bar">
          <div class="agents-header">
            <span class="agents-title">在线客服</span>
            <span class="agents-count">{{ onlineAgents.length }}人</span>
          </div>
          <div class="agents-avatars">
            <el-tooltip 
              v-for="agent in onlineAgents" 
              :key="agent.id" 
              :content="`客服${agent.agentId} (${agent.currentConcurrent}/${agent.maxConcurrent})`"
              placement="top"
            >
              <el-avatar 
                :size="28" 
                :class="['agent-avatar', { 'is-me': agent.agentId === authStore.user?.id }]"
              >
                {{ agent.agentId }}
              </el-avatar>
            </el-tooltip>
          </div>
        </div>
      </div>
      
      <!-- 中间：聊天区域 -->
      <div class="chat-area">
        <div v-if="!currentRequest && !currentUserId" class="empty-chat">
          <div class="empty-content">
            <el-icon :size="64" class="empty-icon"><ChatDotRound /></el-icon>
            <h3>选择会话开始服务</h3>
            <p>从左侧列表选择待处理请求或进行中的会话</p>
          </div>
        </div>
        
        <template v-else>
          <!-- 聊天头部 -->
          <div class="chat-header">
            <div class="chat-header-left">
              <el-avatar :size="40" class="chat-user-avatar">
                {{ currentRequest ? currentRequest.userId : currentUserId }}
              </el-avatar>
              <div class="chat-user-info">
                <div class="chat-user-name">
                  用户 {{ currentRequest ? currentRequest.userId : currentUserId }}
                  <span class="user-status-dot" :class="'status-' + userOnlineStatus"></span>
                  <span class="user-status-text">{{ userStatusLabel }}</span>
                </div>
                <div class="chat-user-meta">
                  <span v-if="currentRequest && currentRequest.status === 1" class="session-status active">
                    <el-icon><Connection /></el-icon> 会话中
                  </span>
                  <span v-else-if="currentRequest && currentRequest.status === 2" class="session-status ended">
                    <el-icon><CircleClose /></el-icon> 已结束
                  </span>
                  <span v-else-if="currentUserId" class="session-status history">
                    <el-icon><Clock /></el-icon> 历史记录
                  </span>
                </div>
              </div>
            </div>
            <div v-if="currentRequest && currentRequest.status === 1" class="chat-header-actions">
              <el-button type="warning" size="small" @click="openTransferDialog" plain>
                <el-icon><Switch /></el-icon>
                转接
              </el-button>
              <el-button type="danger" size="small" @click="endSession" plain>
                <el-icon><CircleClose /></el-icon>
                结束
              </el-button>
            </div>
          </div>
          
          <!-- 消息区域 -->
          <div class="chat-messages" ref="messagesContainer">
            <!-- AI 历史记录分隔线 -->
            <div v-if="aiHistory.length > 0" class="history-divider">
              <span>AI 对话记录</span>
            </div>
            
            <!-- AI 历史消息 -->
            <div
              v-for="message in aiHistory"
              :key="'ai-' + message.id"
              class="message-item"
              :class="(message.role === 'assistant' || message.role === 'agent') ? 'message-right' : 'message-left'"
            >
              <div class="message-avatar">
                <el-avatar v-if="message.role === 'assistant'" :size="36" class="ai-avatar">AI</el-avatar>
                <el-avatar v-else-if="message.role === 'agent'" :size="36" class="agent-avatar">客服</el-avatar>
                <el-avatar v-else :size="36" class="user-msg-avatar">{{ message.role === 'user' ? 'U' : '?' }}</el-avatar>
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
              <span>转接人工客服</span>
            </div>
            
            <!-- 系统消息 -->
            <div v-if="uniqueSystemMessage" class="system-message">
              <span class="system-bubble">{{ uniqueSystemMessage.content }}</span>
            </div>
            
            <!-- 人工客服消息 -->
            <template v-for="(item, index) in messagesWithDividers" :key="item.id || 'divider-' + index">
              <div v-if="item.isDivider" class="session-round-divider">
                <span>第 {{ item.round }} 轮 · {{ formatTime(item.time) }}</span>
              </div>
              <div
                v-else
                class="message-item"
                :class="item.senderType === 'agent' || item.senderType === 'ai' ? 'message-right' : 'message-left'"
              >
                <div class="message-avatar">
                  <el-avatar v-if="item.senderType === 'agent'" :size="36" class="agent-avatar">客服</el-avatar>
                  <el-avatar v-else-if="item.senderType === 'ai'" :size="36" class="ai-avatar">AI</el-avatar>
                  <el-avatar v-else :size="36" class="user-msg-avatar">U</el-avatar>
                </div>
                <div class="message-content">
                  <div class="message-sender">
                    <el-tag v-if="item.senderType === 'agent'" type="success" size="small">
                      客服{{ item.senderName ? ` - ${item.senderName}` : '' }}
                    </el-tag>
                    <el-tag v-else-if="item.senderType === 'ai'" type="primary" size="small">AI客服</el-tag>
                    <el-tag v-else type="info" size="small">用户{{ item.senderName ? ` - ${item.senderName}` : '' }}</el-tag>
                  </div>
                  <div class="message-bubble">{{ item.content }}</div>
                  <div class="message-time">{{ formatTime(item.createdAt) }}</div>
                </div>
              </div>
            </template>
          </div>
          
          <!-- 输入区域 -->
          <div v-if="currentRequest && currentRequest.status === 1" class="chat-input-area">
            <el-alert
              v-if="showInactivityReminder"
              :title="'用户已 ' + inactivityMinutes + ' 分钟未回复'"
              type="warning"
              :closable="false"
              show-icon
              class="inactivity-alert"
            >
              <template #default>
                <div class="alert-actions">
                  <el-button size="small" type="primary" @click="sendReminderToUser">发送提醒</el-button>
                  <el-button size="small" type="danger" @click="endSession">结束会话</el-button>
                </div>
              </template>
            </el-alert>
            <div class="input-wrapper">
              <el-input
                v-model="inputMessage"
                type="textarea"
                :rows="showInactivityReminder ? 2 : 3"
                placeholder="输入消息，按 Enter 发送..."
                @keydown.enter.exact.prevent="sendMessage"
                resize="none"
              />
              <el-button
                type="primary"
                @click="sendMessage"
                :loading="sending"
                :disabled="!inputMessage.trim()"
                class="send-btn"
              >
                <el-icon><Promotion /></el-icon>
                发送
              </el-button>
            </div>
          </div>
          <div v-else-if="currentRequest" class="chat-input-area disabled">
            <el-input type="textarea" :rows="2" placeholder="会话已结束" disabled resize="none" />
          </div>
          <div v-else-if="currentUserId" class="chat-input-area disabled">
            <el-input type="textarea" :rows="2" placeholder="历史记录查看模式" disabled resize="none" />
          </div>
        </template>
      </div>
      
      <!-- 右侧：信息面板 -->
      <div class="right-panel" v-if="currentRequest || currentUserId">
        <div class="panel-section">
          <div class="panel-section-header">
            <el-icon><User /></el-icon>
            <span>用户信息</span>
          </div>
          <div class="panel-section-body">
            <div class="info-item">
              <span class="info-label">用户ID</span>
              <span class="info-value">{{ currentRequest ? currentRequest.userId : currentUserId }}</span>
            </div>
            <div class="info-item" v-if="currentRequest">
              <span class="info-label">会话状态</span>
              <el-tag :type="currentRequest.status === 1 ? 'success' : 'info'" size="small">
                {{ currentRequest.status === 1 ? '进行中' : '已结束' }}
              </el-tag>
            </div>
            <div class="info-item" v-if="currentRequest">
              <span class="info-label">创建时间</span>
              <span class="info-value">{{ formatTime(currentRequest.createdAt) }}</span>
            </div>
          </div>
        </div>
        
        <div class="panel-section" v-if="aiHistory.length > 0">
          <div class="panel-section-header collapsible" @click="toggleAiSummary">
            <el-icon><ChatDotRound /></el-icon>
            <span>AI对话摘要</span>
            <el-icon class="collapse-icon" :class="{ collapsed: !showAiSummary }">
              <ArrowDown />
            </el-icon>
          </div>
          <div class="panel-section-body" v-show="showAiSummary">
            <div class="ai-summary">
              <div v-for="(msg, idx) in aiHistory.slice(-6)" :key="idx" class="ai-summary-item">
                <el-tag :type="msg.role === 'user' ? 'info' : 'primary'" size="small">
                  {{ msg.role === 'user' ? '用户' : 'AI' }}
                </el-tag>
                <span class="summary-text">{{ msg.content?.substring(0, 50) }}{{ msg.content?.length > 50 ? '...' : '' }}</span>
              </div>
            </div>
          </div>
        </div>
        
        <div class="panel-section" v-if="transferRecords.length > 0">
          <div class="panel-section-header">
            <el-icon><Switch /></el-icon>
            <span>转接记录</span>
          </div>
          <div class="panel-section-body">
            <div class="transfer-list">
              <div v-for="record in transferRecords" :key="record.id" class="transfer-item">
                <div class="transfer-info">
                  <span class="transfer-from">客服 {{ record.agentId }}</span>
                  <el-icon><Right /></el-icon>
                  <span class="transfer-to">客服 {{ record.toAgentId || '待分配' }}</span>
                </div>
                <span class="transfer-time">{{ formatTime(record.createdAt) }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
    
    <!-- 转接对话框 -->
    <el-dialog v-model="transferDialogVisible" title="转接会话" width="400px" class="transfer-dialog">
      <div class="transfer-dialog-content">
        <p class="transfer-info">选择要转接的客服：</p>
        <div class="transfer-agent-list">
          <div 
            v-for="agent in availableTransferAgents" 
            :key="agent.id"
            class="transfer-agent-item"
            :class="{ selected: selectedTargetAgentId === agent.agentId }"
            @click="selectedTargetAgentId = agent.agentId"
          >
            <el-avatar :size="36" class="agent-avatar">{{ agent.agentId }}</el-avatar>
            <div class="agent-info">
              <span class="agent-name">客服 {{ agent.agentId }}</span>
              <div class="agent-load">
                <el-progress 
                  :percentage="getAgentLoadPercentage(agent)" 
                  :stroke-width="4"
                  :show-text="false"
                  :color="getAgentLoadColor(agent)"
                />
                <span class="load-text">{{ agent.currentConcurrent }}/{{ agent.maxConcurrent }}</span>
              </div>
            </div>
            <el-icon v-if="selectedTargetAgentId === agent.agentId" class="check-icon"><Check /></el-icon>
          </div>
        </div>
        <el-empty v-if="availableTransferAgents.length === 0" description="暂无可转接的客服" />
      </div>
      <template #footer>
        <el-button @click="transferDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmTransfer" :disabled="!selectedTargetAgentId" :loading="transferring">
          确认转接
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { 
  Refresh, CircleClose, Promotion, Switch, User, ChatDotRound, 
  Connection, Clock, ArrowDown, Right, Check, Bell
} from '@element-plus/icons-vue'
import { customerServiceApi } from '@/services/customerService'
import { wsService } from '@/services/websocket'
import { useAuthStore } from '@/stores/auth'
import { notificationService } from '@/services/notification'

const authStore = useAuthStore()

const activeTab = ref('pending')
const showAiSummary = ref(true)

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
const notificationEnabled = ref(notificationService.isEnabled())

const toggleAiSummary = () => {
  showAiSummary.value = !showAiSummary.value
}

const toggleNotification = async () => {
  if (!notificationEnabled.value) {
    const granted = await notificationService.requestPermission()
    if (granted) {
      notificationEnabled.value = true
      notificationService.setEnabled(true)
      ElMessage.success('通知已开启')
    } else {
      ElMessage.warning('请允许浏览器通知权限')
    }
  } else {
    notificationEnabled.value = false
    notificationService.setEnabled(false)
    ElMessage.info('通知已关闭')
  }
}

const groupedHistoryRequests = computed(() => {
  const userMap = new Map()
  historyRequests.value.forEach(request => {
    const userId = request.userId
    if (!userMap.has(userId)) {
      userMap.set(userId, { userId, sessions: [], sessionCount: 0, lastTime: request.updatedAt })
    }
    const group = userMap.get(userId)
    group.sessions.push(request)
    group.sessionCount++
    if (new Date(request.updatedAt) > new Date(group.lastTime)) {
      group.lastTime = request.updatedAt
    }
  })
  return Array.from(userMap.values()).sort((a, b) => new Date(b.lastTime) - new Date(a.lastTime))
})

const messagesWithDividers = computed(() => {
  const result = []
  const filteredMessages = chatMessages.value.filter(m => m.messageType !== 'system')
  if (filteredMessages.length === 0) return result
  let currentRecordId = null
  let round = 0
  const recordTimeMap = new Map()
  transferRecords.value.forEach(record => { recordTimeMap.set(record.id, record.createdAt) })
  filteredMessages.forEach((message) => {
    if (message.recordId !== currentRecordId) {
      currentRecordId = message.recordId
      round++
      result.push({ isDivider: true, round, time: recordTimeMap.get(message.recordId) || message.createdAt, recordId: message.recordId })
    }
    result.push({ ...message, isDivider: false })
  })
  return result
})

const uniqueSystemMessage = computed(() => {
  const systemMessages = chatMessages.value.filter(m => m.messageType === 'system')
  if (systemMessages.length === 0) return null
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

const fetchPendingRequests = async () => {
  loading.value = true
  try {
    const response = await customerServiceApi.getPendingRequests()
    pendingRequests.value = response.data || []
  } catch (err) {
    ElMessage.error('获取请求列表失败')
  } finally {
    loading.value = false
  }
}

const fetchMyRequests = async () => {
  try {
    const response = await customerServiceApi.getMyRequests()
    myRequests.value = response.data || []
  } catch (err) {
    console.error('获取我的会话失败', err)
  }
}

const fetchHistoryRequests = async () => {
  try {
    const response = await customerServiceApi.getHistoryRequests()
    historyRequests.value = response.data || []
  } catch (err) {
    console.error('获取历史会话失败', err)
  }
}

const refreshRequests = () => {
  fetchPendingRequests()
  fetchMyRequests()
  fetchHistoryRequests()
  ElMessage.success('刷新成功')
}

const selectPendingRequest = async (request) => {
  try {
    await ElMessageBox.confirm(`确定要接用户 ${request.userId} 的客服请求吗？`, '确认接单', {
      confirmButtonText: '接单', cancelButtonText: '取消', type: 'info'
    })
    const response = await customerServiceApi.grabRequest(request.id)
    if (response && response.code === 200) {
      ElMessage.success('接单成功')
      pendingRequests.value = pendingRequests.value.filter(r => r.id !== request.id)
      myRequests.value.push(response.data)
      activeTab.value = 'active'
      selectMyRequest(response.data)
    } else {
      ElMessage.error(response?.message || response?.error || '接单失败')
    }
  } catch (err) {
    if (err !== 'cancel') {
      ElMessage.error('接单失败')
    }
  }
}

const selectMyRequest = async (request) => {
  currentRequest.value = request
  currentUserId.value = null
  chatMessages.value = []
  aiHistory.value = []
  showInactivityReminder.value = false
  inactivityMinutes.value = 0
  await loadChatHistory(request.id)
  subscribeToChatMessages(request.id)
}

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
      if (response.data.aiHistory && Array.isArray(response.data.aiHistory)) {
        aiHistory.value = response.data.aiHistory.map(msg => ({
          id: msg.id,
          role: msg.role,
          content: msg.content,
          time: formatTime(msg.createdAt)
        }))
      }
    }
  } catch (err) {
    ElMessage.error('加载历史记录失败')
  }
  if (currentSubscribedRecordId.value) {
    wsService.unsubscribeChatMessages(currentSubscribedRecordId.value)
    currentSubscribedRecordId.value = null
  }
}

const loadChatHistory = async (recordId) => {
  try {
    const response = await customerServiceApi.getChatHistory(recordId)
    if (response && response.code === 200) {
      chatMessages.value = response.data.messages || []
      if (response.data.aiHistory) {
        try { aiHistory.value = JSON.parse(response.data.aiHistory) } catch (e) { aiHistory.value = [] }
      }
    }
  } catch (err) {
    console.error('加载聊天记录失败:', err)
  }
}

const sendMessage = async () => {
  if (!inputMessage.value.trim() || !currentRequest.value) return
  sending.value = true
  try {
    await customerServiceApi.sendMessage(currentRequest.value.id, inputMessage.value, 'agent')
    inputMessage.value = ''
    scrollToBottom()
  } catch (err) {
    ElMessage.error('发送失败')
  } finally {
    sending.value = false
  }
}

const endSession = async () => {
  if (!currentRequest.value) return
  try {
    await ElMessageBox.confirm('确定要结束当前会话吗？', '结束会话', {
      confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
    })
    const response = await customerServiceApi.completeRequest(currentRequest.value.id)
    if (response && response.code === 200) {
      ElMessage.success('会话已结束')
      fetchMyRequests()
      fetchHistoryRequests()
      currentRequest.value = null
      chatMessages.value = []
    } else {
      ElMessage.error(response?.message || '操作失败')
    }
  } catch (err) {
    if (err !== 'cancel') ElMessage.error('操作失败')
  }
}

const subscribeToChatMessages = (newRecordId) => {
  if (currentSubscribedRecordId.value && currentSubscribedRecordId.value !== newRecordId) {
    wsService.unsubscribeChatMessages(currentSubscribedRecordId.value)
  }
  wsService.subscribeToChatMessages(newRecordId, (message) => {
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
      nextTick(() => scrollToBottom())
    }
  })
  currentSubscribedRecordId.value = newRecordId
}

const scrollToBottom = () => {
  if (messagesContainer.value) {
    messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
  }
}

const formatTime = (timeString) => {
  if (!timeString) return ''
  const date = new Date(timeString)
  return date.toLocaleString('zh-CN')
}

const availableTransferAgents = computed(() => onlineAgents.value.filter(agent => agent.agentId !== authStore.user?.id))

const getAgentLoadPercentage = (agent) => {
  if (!agent.maxConcurrent || agent.maxConcurrent === 0) return 0
  return Math.round((agent.currentConcurrent / agent.maxConcurrent) * 100)
}

const getAgentLoadColor = (agent) => {
  const percentage = getAgentLoadPercentage(agent)
  if (percentage >= 80) return '#ef4444'
  if (percentage >= 50) return '#f59e0b'
  return '#10b981'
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
    ElMessage.success('状态已更新')
    fetchOnlineAgents()
  } catch (err) {
    ElMessage.error('状态更新失败')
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
    const response = await customerServiceApi.transferSession(currentRequest.value.id, selectedTargetAgentId.value)
    if (response && response.code === 200) {
      ElMessage.success('转接成功')
      transferDialogVisible.value = false
      currentRequest.value = null
      chatMessages.value = []
      fetchMyRequests()
      fetchOnlineAgents()
    } else {
      ElMessage.error(response?.message || '转接失败')
    }
  } catch (err) {
    ElMessage.error('转接失败')
  } finally {
    transferring.value = false
  }
}

const connectWebSocket = async () => {
  try {
    const token = authStore.token
    if (!token) return
    await wsService.connect(token)
    wsService.subscribeToAgentRequests((message) => {
      if (message.type === 'new_request') {
        notificationService.notifyNewRequest(message.userId, message.reason)
        ElMessage.info('有新的客服请求')
        fetchPendingRequests()
      }
    })
    if (authStore.user?.id) {
      wsService.subscribeToAgentMessages(authStore.user.id, (message) => {
        if (message.type === 'session_completed' || message.type === 'user_left' || message.type === 'session_transferred_out') {
          ElMessage.info(message.type === 'session_completed' ? '会话已结束' : message.type === 'user_left' ? '用户已离开' : '会话已转接')
          fetchMyRequests()
          fetchHistoryRequests()
          fetchOnlineAgents()
          if (currentRequest.value?.id === message.recordId) {
            currentRequest.value = null
            chatMessages.value = []
          }
        } else if (message.type === 'session_transferred_in' || message.type === 'new_transfer_assigned') {
          ElMessage.info('收到新会话')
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
  if (userInactivityTimer.value) { clearTimeout(userInactivityTimer.value); userInactivityTimer.value = null }
  if (inactivityAlert.value) { clearTimeout(inactivityAlert.value); inactivityAlert.value = null }
}

const startInactivityTimers = () => {
  clearInactivityTimer()
  inactivityAlert.value = setTimeout(() => {
    showInactivityReminder.value = true
    inactivityMinutes.value = 5
    const updateMinutes = () => {
      inactivityMinutes.value++
      if (showInactivityReminder.value) inactivityAlert.value = setTimeout(updateMinutes, 60000)
    }
  }, 5 * 60 * 1000)
}

const sendReminderToUser = async () => {
  if (!currentRequest.value) return
  try {
    await customerServiceApi.sendMessage(currentRequest.value.id, '温馨提示：您已超过' + inactivityMinutes.value + '分钟未回复，请问还有什么需要帮助的吗？', 'agent')
    showInactivityReminder.value = false
    clearInactivityTimer()
    ElMessage.success('提醒已发送')
  } catch (err) {
    ElMessage.error('发送提醒失败')
  }
}

const updateUserStatus = (status) => {
  userOnlineStatus.value = status
  if (status === 'online') startInactivityTimers()
  else clearInactivityTimer()
}

const resetUserActivity = () => {
  if (userOnlineStatus.value === 'online') startInactivityTimers()
}

onMounted(async () => {
  await notificationService.requestPermission()
  fetchPendingRequests()
  fetchMyRequests()
  fetchHistoryRequests()
  fetchOnlineAgents()
  fetchCurrentWorkload()
  connectWebSocket()
})

onUnmounted(() => {
  if (currentSubscribedRecordId.value) wsService.unsubscribeChatMessages(currentSubscribedRecordId.value)
  clearInactivityTimer()
  wsService.disconnect()
})
</script>

<style scoped>
@import url('https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&family=Plus+Jakarta+Sans:wght@500;600;700&display=swap');

.customer-service-panel {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 64px - 48px);
  margin: -24px;
  background: #f1f5f9;
  overflow: hidden;
}

/* 顶部状态栏 */
.top-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 24px;
  background: white;
  border-bottom: 1px solid #e2e8f0;
  flex-shrink: 0;
}

.status-switcher {
  display: flex;
  align-items: center;
  gap: 12px;
}

.status-switcher .status-label {
  font-size: 14px;
  color: #64748b;
  font-weight: 500;
}

.status-switcher :deep(.el-radio-button__inner) {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 16px;
  border-radius: 8px;
  font-weight: 500;
}

.status-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
}

.status-dot.online { background: #10b981; }
.status-dot.busy { background: #f59e0b; }
.status-dot.offline { background: #94a3b8; }

.stats-group {
  display: flex;
  gap: 32px;
}

.stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
}

.stat-value {
  font-family: 'Plus Jakarta Sans', sans-serif;
  font-size: 24px;
  font-weight: 700;
  color: #1e293b;
}

.stat-label {
  font-size: 12px;
  color: #64748b;
}

.refresh-btn {
  background: #f1f5f9;
  border: 1px solid #e2e8f0;
  color: #64748b;
}

.refresh-btn:hover {
  background: #e2e8f0;
  color: #6366f1;
}

.notification-btn {
  background: #f1f5f9;
  border: 1px solid #e2e8f0;
  color: #64748b;
  margin-right: 8px;
}

.notification-btn:hover {
  background: #e2e8f0;
  color: #6366f1;
}

/* 主体三栏布局 */
.main-content {
  display: flex;
  flex: 1;
  overflow: hidden;
}

/* 左侧栏 */
.left-sidebar {
  width: 300px;
  background: white;
  border-right: 1px solid #e2e8f0;
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
}

.session-tabs {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.session-tabs :deep(.el-tabs__header) {
  margin: 0;
  padding: 0 16px;
  background: #f8fafc;
}

.session-tabs :deep(.el-tabs__nav-wrap::after) {
  display: none;
}

.session-tabs :deep(.el-tabs__item) {
  height: 48px;
  line-height: 48px;
  font-weight: 500;
}

.session-tabs :deep(.el-tabs__content) {
  flex: 1;
  overflow: hidden;
}

.session-tabs :deep(.el-tab-pane) {
  height: 100%;
}

.session-list {
  height: 100%;
  overflow-y: auto;
  padding: 12px;
}

.session-card {
  padding: 14px;
  background: #f8fafc;
  border-radius: 10px;
  margin-bottom: 10px;
  cursor: pointer;
  transition: all 0.2s ease;
  border: 2px solid transparent;
}

.session-card:hover {
  background: #f1f5f9;
  border-color: #e2e8f0;
}

.session-card.selected {
  background: linear-gradient(135deg, #eef2ff 0%, #e0e7ff 100%);
  border-color: #6366f1;
}

.session-card.pending {
  border-left: 3px solid #f59e0b;
}

.session-card.active {
  border-left: 3px solid #10b981;
}

.session-card-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 8px;
}

.user-avatar {
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%);
  color: white;
  font-size: 12px;
  font-weight: 600;
}

.session-meta {
  flex: 1;
  min-width: 0;
}

.user-id {
  display: block;
  font-size: 14px;
  font-weight: 600;
  color: #1e293b;
}

.session-time {
  font-size: 12px;
  color: #94a3b8;
}

.session-reason {
  font-size: 13px;
  color: #64748b;
  margin: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 在线客服栏 */
.online-agents-bar {
  padding: 12px 16px;
  border-top: 1px solid #e2e8f0;
  background: #f8fafc;
}

.agents-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.agents-title {
  font-size: 13px;
  font-weight: 600;
  color: #64748b;
}

.agents-count {
  font-size: 12px;
  color: #94a3b8;
}

.agents-avatars {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.agent-avatar {
  background: linear-gradient(135deg, #10b981 0%, #34d399 100%);
  color: white;
  font-size: 11px;
  font-weight: 600;
  cursor: pointer;
}

.agent-avatar.is-me {
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%);
  box-shadow: 0 0 0 2px rgba(99, 102, 241, 0.3);
}

/* 中间聊天区域 */
.chat-area {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: white;
  overflow: hidden;
}

.empty-chat {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f8fafc;
}

.empty-content {
  text-align: center;
  color: #94a3b8;
}

.empty-icon {
  color: #cbd5e1;
  margin-bottom: 16px;
}

.empty-content h3 {
  font-size: 18px;
  color: #64748b;
  margin: 0 0 8px 0;
}

.empty-content p {
  font-size: 14px;
  margin: 0;
}

.chat-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 24px;
  border-bottom: 1px solid #e2e8f0;
  background: white;
}

.chat-header-left {
  display: flex;
  align-items: center;
  gap: 14px;
}

.chat-user-avatar {
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%);
  color: white;
  font-size: 14px;
  font-weight: 600;
}

.chat-user-name {
  font-size: 16px;
  font-weight: 600;
  color: #1e293b;
  display: flex;
  align-items: center;
  gap: 8px;
}

.user-status-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  animation: pulse 2s infinite;
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.5; }
}

.user-status-dot.status-online { background: #10b981; box-shadow: 0 0 8px rgba(16, 185, 129, 0.5); }
.user-status-dot.status-away { background: #f59e0b; box-shadow: 0 0 8px rgba(245, 158, 11, 0.5); }
.user-status-dot.status-offline { background: #ef4444; box-shadow: 0 0 8px rgba(239, 68, 68, 0.5); }

.user-status-text {
  font-size: 13px;
  font-weight: 400;
  color: #64748b;
}

.chat-user-meta {
  margin-top: 4px;
}

.session-status {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  font-weight: 500;
}

.session-status.active { color: #10b981; }
.session-status.ended, .session-status.history { color: #64748b; }

.chat-header-actions {
  display: flex;
  gap: 8px;
}

/* 消息区域 */
.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 20px 24px;
  background: linear-gradient(180deg, #f8fafc 0%, #f1f5f9 100%);
}

.history-divider, .handover-divider, .session-round-divider {
  text-align: center;
  margin: 20px 0;
  position: relative;
}

.history-divider::before, .handover-divider::before, .session-round-divider::before {
  content: '';
  position: absolute;
  top: 50%;
  left: 0;
  right: 0;
  height: 1px;
  background: linear-gradient(90deg, transparent, #cbd5e1, transparent);
}

.history-divider span, .handover-divider span {
  position: relative;
  background: linear-gradient(180deg, #f8fafc 0%, #f1f5f9 100%);
  padding: 0 16px;
  font-size: 12px;
  font-weight: 500;
  color: #64748b;
}

.session-round-divider span {
  position: relative;
  background: linear-gradient(180deg, #f8fafc 0%, #f1f5f9 100%);
  padding: 0 16px;
  font-size: 12px;
  font-weight: 600;
  color: #6366f1;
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

.message-right { flex-direction: row-reverse; }
.message-left { flex-direction: row; }

.message-avatar { flex-shrink: 0; }

.ai-avatar {
  background: linear-gradient(135deg, #8b5cf6 0%, #a78bfa 100%);
  color: white;
  font-size: 12px;
  font-weight: 700;
}

.agent-avatar {
  background: linear-gradient(135deg, #10b981 0%, #34d399 100%);
  color: white;
  font-size: 11px;
  font-weight: 700;
}

.user-msg-avatar {
  background: linear-gradient(135deg, #64748b 0%, #94a3b8 100%);
  color: white;
  font-size: 12px;
  font-weight: 700;
}

.message-content { max-width: 60%; }

.message-sender {
  font-size: 12px;
  margin-bottom: 6px;
}

.message-bubble {
  padding: 12px 16px;
  border-radius: 16px;
  line-height: 1.6;
  word-break: break-word;
  font-size: 14px;
}

.message-right .message-bubble {
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%);
  color: white;
  border-bottom-right-radius: 4px;
  box-shadow: 0 2px 8px rgba(99, 102, 241, 0.2);
}

.message-left .message-bubble {
  background: white;
  color: #1e293b;
  border-bottom-left-radius: 4px;
  border: 1px solid #e2e8f0;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);
}

.message-time {
  font-size: 11px;
  color: #94a3b8;
  margin-top: 6px;
  text-align: right;
}

.message-left .message-time { text-align: left; }

.system-message {
  display: flex;
  justify-content: center;
  margin: 12px 0;
}

.system-bubble {
  background: #e2e8f0;
  color: #64748b;
  padding: 8px 20px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 500;
}

/* 输入区域 */
.chat-input-area {
  padding: 16px 24px;
  border-top: 1px solid #e2e8f0;
  background: white;
}

.chat-input-area.disabled {
  background: #f8fafc;
}

.input-wrapper {
  display: flex;
  gap: 12px;
  align-items: flex-end;
}

.input-wrapper .el-textarea {
  flex: 1;
}

.input-wrapper :deep(.el-textarea__inner) {
  border: 2px solid #e2e8f0;
  border-radius: 12px;
  padding: 12px 16px;
  font-size: 14px;
  resize: none;
}

.input-wrapper :deep(.el-textarea__inner:focus) {
  border-color: #6366f1;
  box-shadow: 0 0 0 3px rgba(99, 102, 241, 0.1);
}

.send-btn {
  height: 44px;
  padding: 0 24px;
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%);
  border: none;
  border-radius: 10px;
  font-weight: 600;
  box-shadow: 0 4px 12px rgba(99, 102, 241, 0.3);
}

.send-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 16px rgba(99, 102, 241, 0.4);
}

.inactivity-alert {
  margin-bottom: 12px;
  border-radius: 10px;
}

.alert-actions {
  margin-top: 10px;
  display: flex;
  gap: 8px;
}

/* 右侧信息面板 */
.right-panel {
  width: 280px;
  background: white;
  border-left: 1px solid #e2e8f0;
  overflow-y: auto;
  flex-shrink: 0;
}

.panel-section {
  border-bottom: 1px solid #e2e8f0;
}

.panel-section-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 14px 16px;
  font-size: 14px;
  font-weight: 600;
  color: #1e293b;
  background: #f8fafc;
}

.panel-section-header.collapsible {
  cursor: pointer;
}

.panel-section-header.collapsible:hover {
  background: #f1f5f9;
}

.collapse-icon {
  margin-left: auto;
  transition: transform 0.2s ease;
}

.collapse-icon.collapsed {
  transform: rotate(-90deg);
}

.panel-section-body {
  padding: 12px 16px;
}

.info-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 0;
}

.info-label {
  font-size: 13px;
  color: #64748b;
}

.info-value {
  font-size: 13px;
  color: #1e293b;
  font-weight: 500;
}

.ai-summary {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.ai-summary-item {
  display: flex;
  align-items: flex-start;
  gap: 8px;
}

.summary-text {
  font-size: 12px;
  color: #64748b;
  line-height: 1.5;
}

.transfer-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.transfer-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px;
  background: #f8fafc;
  border-radius: 8px;
}

.transfer-info {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
}

.transfer-time {
  font-size: 11px;
  color: #94a3b8;
}

/* 转接对话框 */
.transfer-dialog-content {
  padding: 0 10px;
}

.transfer-info {
  margin-bottom: 16px;
  font-size: 14px;
  color: #64748b;
}

.transfer-agent-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.transfer-agent-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  border: 2px solid #e2e8f0;
  border-radius: 10px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.transfer-agent-item:hover {
  border-color: #cbd5e1;
  background: #f8fafc;
}

.transfer-agent-item.selected {
  border-color: #6366f1;
  background: linear-gradient(135deg, #eef2ff 0%, #e0e7ff 100%);
}

.transfer-agent-item .agent-info {
  flex: 1;
}

.transfer-agent-item .agent-name {
  font-size: 14px;
  font-weight: 600;
  color: #1e293b;
}

.transfer-agent-item .agent-load {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 6px;
}

.transfer-agent-item .load-text {
  font-size: 12px;
  color: #64748b;
}

.check-icon {
  color: #6366f1;
  font-size: 20px;
}

/* 响应式 */
@media (max-width: 1200px) {
  .right-panel { display: none; }
}

@media (max-width: 900px) {
  .left-sidebar { width: 260px; }
  .stats-group { gap: 20px; }
}

@media (max-width: 768px) {
  .main-content { flex-direction: column; }
  .left-sidebar { width: 100%; max-height: 200px; }
  .online-agents-bar { display: none; }
  .top-bar { flex-wrap: wrap; gap: 12px; }
  .stats-group { display: none; }
}
</style>
