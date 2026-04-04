<template>
  <div class="customer-service-chat">
    <!-- 聊天窗口头部 -->
    <div class="chat-header">
      <div class="header-left">
        <el-button text @click="$emit('back')">
          <el-icon><ArrowLeft /></el-icon>
        </el-button>
        <span class="header-title">人工客服</span>
      </div>
      <div class="header-status">
        <el-tag v-if="isConnected" type="success" size="small">已连接</el-tag>
        <el-tag v-else type="warning" size="small">连接中...</el-tag>
      </div>
    </div>
    
    <!-- 消息展示区域 -->
    <div class="chat-messages" ref="messagesContainer">
      <div
        v-for="message in messages"
        :key="message.id"
        class="message-item"
        :class="message.role === 'user' ? 'message-user' : 'message-agent'"
      >
        <div class="message-avatar">
          <el-avatar v-if="message.role === 'agent'" :size="40">
            <el-icon><Service /></el-icon>
          </el-avatar>
          <el-avatar v-else :size="40">{{ message.role === 'user' ? '我' : '客' }}</el-avatar>
        </div>
        <div class="message-content">
          <div class="message-bubble">
            {{ message.content }}
          </div>
          <div class="message-time">{{ message.time }}</div>
        </div>
      </div>
      
      <!-- 系统消息 -->
      <div v-if="systemMessages.length > 0" class="system-messages">
        <div v-for="msg in systemMessages" :key="msg.id" class="system-message">
          {{ msg.content }}
        </div>
      </div>
    </div>
    
    <!-- 输入区域 -->
    <div class="chat-input-area">
      <el-input
        v-model="inputMessage"
        placeholder="请输入消息..."
        :disabled="!isConnected"
        @keydown.enter.prevent="sendMessage"
        maxlength="500"
        show-word-limit
      >
        <template #append>
          <el-button type="primary" @click="sendMessage" :disabled="!inputMessage.trim() || !isConnected">
            发送
          </el-button>
        </template>
      </el-input>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import { ArrowLeft, Service } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { wsService } from '@/services/websocket'
import { useAuthStore } from '@/stores/auth'

const emit = defineEmits(['back'])
const authStore = useAuthStore()

const messages = ref([
  {
    id: 1,
    role: 'agent',
    content: '您好，我是人工客服，很高兴为您服务！',
    time: new Date().toLocaleTimeString()
  }
])
const systemMessages = ref([])
const inputMessage = ref('')
const isConnected = ref(false)
const messagesContainer = ref(null)

// 连接 WebSocket
const connectWebSocket = async () => {
  try {
    const token = localStorage.getItem('token')
    await wsService.connect(token)
    isConnected.value = true
    
    // 订阅消息
    wsService.subscribeToPublic(handleMessage)
    
    ElMessage.success('已连接到人工客服')
  } catch (err) {
    console.error('WebSocket 连接失败:', err)
    ElMessage.error('连接失败，请稍后重试')
  }
}

// 处理接收到的消息
const handleMessage = (message) => {
  if (message.type === 'chat_message') {
    messages.value.push({
      id: Date.now(),
      role: message.role || 'agent',
      content: message.content,
      time: new Date().toLocaleTimeString()
    })
    scrollToBottom()
  } else if (message.type === 'system') {
    systemMessages.value.push({
      id: Date.now(),
      content: message.content
    })
  }
}

// 发送消息
const sendMessage = () => {
  if (!inputMessage.value.trim() || !isConnected.value) return
  
  const content = inputMessage.value.trim()
  
  // 添加用户消息到本地
  messages.value.push({
    id: Date.now(),
    role: 'user',
    content: content,
    time: new Date().toLocaleTimeString()
  })
  
  // 通过 WebSocket 发送
  wsService.send('/app/chat.sendMessage', {
    type: 'chat_message',
    content: content,
    sender: 'user'
  })
  
  inputMessage.value = ''
  scrollToBottom()
}

// 滚动到底部
const scrollToBottom = () => {
  nextTick(() => {
    if (messagesContainer.value) {
      messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
    }
  })
}

// 生命周期
onMounted(() => {
  connectWebSocket()
})

onUnmounted(() => {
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
  padding: 16px 20px;
  background-color: #fff;
  border-bottom: 1px solid #e0e0e0;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.header-title {
  font-size: 18px;
  font-weight: 600;
}

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
}

.message-item {
  display: flex;
  gap: 12px;
  margin-bottom: 20px;
}

.message-user {
  flex-direction: row-reverse;
}

.message-content {
  max-width: 70%;
}

.message-bubble {
  padding: 12px 16px;
  border-radius: 8px;
  background-color: #fff;
  word-wrap: break-word;
}

.message-user .message-bubble {
  background-color: #409EFF;
  color: #fff;
}

.message-time {
  font-size: 12px;
  color: #999;
  margin-top: 4px;
  text-align: right;
}

.system-messages {
  text-align: center;
  margin: 20px 0;
}

.system-message {
  display: inline-block;
  padding: 4px 12px;
  background-color: rgba(0, 0, 0, 0.1);
  border-radius: 12px;
  font-size: 12px;
  color: #666;
}

.chat-input-area {
  padding: 16px 20px;
  background-color: #fff;
  border-top: 1px solid #e0e0e0;
}
</style>
