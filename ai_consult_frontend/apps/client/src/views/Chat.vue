<template>
  <div class="chat">
    <div class="chat-container">
      <!-- 标题栏 -->
      <div class="chat-header">
        <div class="header-left">
          <el-button link @click="$router.push('/')">
            <el-icon><ArrowLeft /></el-icon>
          </el-button>
          <span class="chat-title">智能客服</span>
        </div>
        <div class="header-right">
          <el-button link @click="transferToAgent" title="转人工客服">
            <el-icon><Service /></el-icon>
          </el-button>
          <el-button link @click="showHistory = true">
            <el-icon><History /></el-icon>
          </el-button>
        </div>
      </div>
      
      <!-- 消息列表 -->
      <div class="chat-messages" ref="messagesContainer">
        <div v-if="messages.length === 0" class="welcome-message">
          <el-empty description="有什么可以帮您？" />
        </div>
        
        <div v-for="message in messages" :key="message.id" 
             class="message-item" 
             :class="message.role === 'assistant' ? 'message-ai' : 'message-user'">
          <div class="message-avatar">
            <el-avatar v-if="message.role === 'assistant'" icon="Service" />
            <el-avatar v-else icon="User" />
          </div>
          <div class="message-content">
            <div class="message-bubble">
              {{ message.content }}
            </div>
            <div class="message-time">
              {{ message.time }}
            </div>
          </div>
        </div>
        
        <div v-if="loading" class="message-item message-ai">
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
          :disabled="isHumanServiceMode"
        />
        <el-button type="primary" @click="sendMessage" :loading="loading" :disabled="!inputMessage.trim() || isHumanServiceMode">
          <el-icon><Promotion /></el-icon>
          发送
        </el-button>
      </div>
    </div>
    
    <!-- 历史对话侧边栏 -->
    <el-drawer v-model="showHistory" title="历史对话" size="300px">
      <el-empty v-if="history.length === 0" description="暂无历史对话" />
      <el-collapse v-else accordion>
        <el-collapse-item v-for="session in history" :key="session.id" :name="session.id">
          <template #title>
            <div class="session-title">
              <el-icon><ChatLineSquare /></el-icon>
              <span>{{ session.title || '新对话' }}</span>
            </div>
          </template>
          <div class="session-content">
            {{ session.preview }}
          </div>
        </el-collapse-item>
      </el-collapse>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, reactive, nextTick, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Service } from '@element-plus/icons-vue'
import { customerServiceApi } from '@/services/customerService'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const authStore = useAuthStore()

// 使用 computed 确保响应式
const isAuthenticated = computed(() => authStore.isAuthenticated)
const user = computed(() => authStore.user)

console.log('[Chat] 认证状态:', isAuthenticated.value)
console.log('[Chat] 用户信息:', user.value)
console.log('[Chat] authStore:', authStore)
const messages = ref([
  {
    id: 1,
    role: 'assistant',
    content: '您好！我是 AI 智能客服，有什么可以帮您？',
    time: '10:00'
  }
])

const history = ref([])
const inputMessage = ref('')
const loading = ref(false)
const showHistory = ref(false)
const messagesContainer = ref(null)
const isHumanServiceMode = ref(false)

// 转人工客服
const transferToAgent = async () => {
  console.log('========== [Chat] 转人工客服开始 ==========')
  console.log('[Chat] 1. 点击转人工客服按钮')
  console.log('[Chat] 2. 当前认证状态 isAuthenticated:', isAuthenticated.value)
  console.log('[Chat] 3. authStore.isAuthenticated:', authStore.isAuthenticated)
  console.log('[Chat] 4. authStore.token 存在:', !!authStore.token)
  console.log('[Chat] 5. authStore:', JSON.stringify(authStore))

  if (!isAuthenticated.value) {
    console.log('[Chat] 6. 用户未登录，跳转到登录页面')
    ElMessage.warning('请先登录后再转接人工客服')
    router.push('/login')
    console.log('[Chat] 7. 跳转完成')
    return
  }

  console.log('[Chat] 8. 用户已登录，继续转人工流程')

  try {
    console.log('[Chat] 9. 显示确认对话框')
    await ElMessageBox.confirm(
      '确定要转接人工客服吗？当前 AI 对话将会暂停。',
      '转人工客服',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'info'
      }
    )
    console.log('[Chat] 10. 用户点击了确定')

    const aiHistory = JSON.stringify(messages.value)
    console.log('[Chat] 11. AI历史记录:', aiHistory ? '有' : '无')
    console.log('[Chat] 12. 准备调用 requestAgent API...')

    const result = await customerServiceApi.requestAgent('需要人工客服帮助', aiHistory)
    console.log('[Chat] 13. API返回结果:', result)

    if (result && result.code === 200) {
      console.log('[Chat] 14. API成功，准备跳转页面')
      
      // 检查是否是现有会话
      if (result.data && result.data.exists) {
        console.log('[Chat] 检测到现有会话，recordId:', result.data.recordId)
        ElMessage.info('您有一个进行中的会话，将为您直接连接')
        // 直接跳转到现有会话
        await router.push(`/customer-service-chat?recordId=${result.data.recordId}`)
      } else {
        console.log('[Chat] 新会话，recordId:', result.data.recordId)
        ElMessage.success('已发送请求，正在为您转接...')
        // 新会话，跳转到等待页面
        await router.push('/customer-service-chat')
      }
      
      console.log('[Chat] 16. 跳转完成，当前路径:', router.currentRoute.value.path)
    } else {
      console.log('[Chat] 17. API失败，result:', result)
      ElMessage.error(result?.message || result?.error || '转接失败')
    }
  } catch (err) {
    console.error('[Chat] 18. 捕获到错误:', err)
    console.error('[Chat] 错误类型:', typeof err)
    console.error('[Chat] 错误消息:', err.message)
    console.error('[Chat] 错误栈:', err.stack)
    if (err !== 'cancel') {
      ElMessage.error('转接失败：' + (err.message || '未知错误'))
    }
  }
  console.log('========== [Chat] 转人工客服结束 ==========')
}

const sendMessage = async () => {
  if (!inputMessage.value.trim() || loading.value) return
  
  // 添加用户消息
  messages.value.push({
    id: Date.now(),
    role: 'user',
    content: inputMessage.value,
    time: new Date().toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
  })
  
  const userMessage = inputMessage.value
  inputMessage.value = ''
  loading.value = true
  
  // 滚动到底部
  await nextTick()
  scrollToBottom()
  
  // 模拟 AI 回复
  setTimeout(() => {
    messages.value.push({
      id: Date.now() + 1,
      role: 'assistant',
      content: `您好，关于"${userMessage}"，这是一个很好的问题。作为 AI 客服，我会尽力为您解答...`,
      time: new Date().toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
    })
    loading.value = false
    
    nextTick(() => {
      scrollToBottom()
    })
  }, 1500)
}

const scrollToBottom = () => {
  if (messagesContainer.value) {
    messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
  }
}
</script>

<style scoped>
.chat {
  height: 100vh;
  display: flex;
  flex-direction: column;
}

.chat-container {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: #f5f5f5;
}

.chat-header {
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

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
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

.message-avatar {
  flex-shrink: 0;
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

.message-ai .message-bubble {
  background: white;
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

.chat-input-area {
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
}
</style>
