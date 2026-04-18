<template>
  <div class="history-detail">
    <div class="detail-header">
      <el-button link @click="goBack" class="back-btn">
        <el-icon><ArrowLeft /></el-icon>
        <span>返回列表</span>
      </el-button>
      <div class="header-info">
        <h2>{{ sessionInfo?.title || '对话详情' }}</h2>
        <span class="session-time" v-if="sessionInfo">
          {{ formatDateTime(sessionInfo.createdAt) }}
        </span>
      </div>
    </div>

    <div class="detail-content" v-loading="loading">
      <el-empty v-if="!loading && messages.length === 0" description="暂无消息记录" />
      
      <div v-else class="message-list">
        <div 
          v-for="msg in messages" 
          :key="msg.id"
          class="message-item"
          :class="getMessageClass(msg.role)"
        >
          <div v-if="msg.role === 'system'" class="system-message">
            <span>{{ msg.content }}</span>
          </div>
          
          <template v-else>
            <div class="message-avatar">
              <el-avatar v-if="msg.role === 'assistant'" :size="36" class="avatar-ai">
                <el-icon><Service /></el-icon>
              </el-avatar>
              <el-avatar v-else-if="msg.role === 'agent'" :size="36" class="avatar-agent">
                <el-icon><User /></el-icon>
              </el-avatar>
              <el-avatar v-else :size="36" class="avatar-user">
                <el-icon><User /></el-icon>
              </el-avatar>
            </div>
            <div class="message-body">
              <div class="message-role">
                {{ getRoleLabel(msg.role) }}
              </div>
              <div class="message-bubble" :class="getBubbleClass(msg.role)">
                <div class="message-text">{{ msg.content }}</div>
              </div>
              <div class="message-time">
                {{ formatDateTime(msg.createdAt || msg.timestamp) }}
              </div>
            </div>
          </template>
        </div>
      </div>
    </div>

    <div class="detail-footer">
      <el-button @click="goBack">返回列表</el-button>
      <el-button type="primary" @click="continueChat">继续对话</el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft, Service, User } from '@element-plus/icons-vue'
import { chatApi } from '@/services/chatApi'
import { useChatStore } from '@/stores/chat'

const route = useRoute()
const router = useRouter()
const chatStore = useChatStore()

const loading = ref(false)
const sessionInfo = ref(null)
const messages = ref([])

const sessionId = computed(() => route.params.id)

const getMessageClass = (role) => {
  switch (role) {
    case 'user':
      return 'message-user'
    case 'assistant':
    case 'agent':
      return 'message-ai'
    case 'system':
      return 'message-system'
    default:
      return ''
  }
}

const getBubbleClass = (role) => {
  switch (role) {
    case 'user':
      return 'bubble-user'
    case 'assistant':
      return 'bubble-ai'
    case 'agent':
      return 'bubble-agent'
    default:
      return ''
  }
}

const getRoleLabel = (role) => {
  switch (role) {
    case 'user':
      return '我'
    case 'assistant':
      return 'AI 客服'
    case 'agent':
      return '人工客服'
    default:
      return ''
  }
}

const formatDateTime = (dateStr) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

const fetchSessionDetail = async () => {
  if (!sessionId.value) {
    ElMessage.error('缺少会话 ID')
    return
  }

  loading.value = true
  try {
    const sessionRes = await chatApi.getSession(sessionId.value)
    if (sessionRes.data?.success) {
      sessionInfo.value = sessionRes.data.data
    }

    const messagesRes = await chatApi.getMessages(sessionId.value)
    if (messagesRes.data?.success) {
      messages.value = messagesRes.data.data || []
    }
  } catch (error) {
    console.error('获取会话详情失败:', error)
    ElMessage.error('获取会话详情失败')
  } finally {
    loading.value = false
  }
}

const goBack = () => {
  router.push('/history')
}

const continueChat = () => {
  if (sessionInfo.value?.sessionKey) {
    chatStore.selectConversation(sessionInfo.value.sessionKey)
  }
  router.push('/chat')
}

onMounted(() => {
  fetchSessionDetail()
})
</script>

<style scoped>
.history-detail {
  min-height: 100vh;
  background: #f5f7fa;
  display: flex;
  flex-direction: column;
}

.detail-header {
  background: white;
  padding: 16px 24px;
  border-bottom: 1px solid #e6e6e6;
  display: flex;
  align-items: center;
  gap: 16px;
  position: sticky;
  top: 0;
  z-index: 10;
}

.back-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 14px;
}

.header-info {
  flex: 1;
}

.header-info h2 {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}

.session-time {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
  display: block;
}

.detail-content {
  flex: 1;
  padding: 20px;
  overflow-y: auto;
}

.message-list {
  max-width: 800px;
  margin: 0 auto;
}

.message-item {
  display: flex;
  gap: 12px;
  margin-bottom: 24px;
}

.message-user {
  flex-direction: row-reverse;
}

.message-ai {
  flex-direction: row;
}

.message-system {
  justify-content: center;
  width: 100%;
}

.system-message {
  background: #f4f4f5;
  color: #909399;
  padding: 8px 16px;
  border-radius: 16px;
  font-size: 13px;
  text-align: center;
  max-width: 80%;
  margin: 0 auto;
}

.message-avatar {
  flex-shrink: 0;
}

.avatar-ai {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.avatar-agent {
  background: #67c23a;
}

.avatar-user {
  background: #409eff;
}

.message-body {
  max-width: 70%;
  display: flex;
  flex-direction: column;
}

.message-user .message-body {
  align-items: flex-end;
}

.message-ai .message-body {
  align-items: flex-start;
}

.message-role {
  font-size: 12px;
  color: #909399;
  margin-bottom: 4px;
  padding: 0 4px;
}

.message-bubble {
  padding: 12px 16px;
  border-radius: 12px;
  line-height: 1.6;
  word-break: break-word;
}

.bubble-user {
  background: #409eff;
  color: white;
  border-bottom-right-radius: 4px;
}

.bubble-ai {
  background: #ffffff;
  color: #303133;
  border: 1px solid #e4e7ed;
  border-bottom-left-radius: 4px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.04);
}

.bubble-agent {
  background: #f0f9eb;
  color: #303133;
  border: 1px solid #e1f3d8;
  border-bottom-left-radius: 4px;
}

.message-text {
  white-space: pre-wrap;
}

.message-time {
  font-size: 12px;
  color: #c0c4cc;
  margin-top: 6px;
  padding: 0 4px;
}

.detail-footer {
  background: white;
  padding: 16px 24px;
  border-top: 1px solid #e6e6e6;
  display: flex;
  justify-content: center;
  gap: 12px;
  position: sticky;
  bottom: 0;
}

@media (max-width: 768px) {
  .detail-header {
    padding: 12px 16px;
  }

  .detail-content {
    padding: 16px;
  }

  .message-body {
    max-width: 85%;
  }

  .detail-footer {
    padding: 12px 16px;
  }
}
</style>
