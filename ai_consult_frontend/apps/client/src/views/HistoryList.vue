<template>
  <div class="history-list">
    <div class="history-header">
      <h2>历史记录</h2>
      <el-button type="primary" @click="$router.push('/chat')">
        新建对话
      </el-button>
    </div>

    <el-card class="filter-card">
      <div class="filter-section">
        <el-input
          v-model="searchKeyword"
          placeholder="搜索对话标题..."
          clearable
          @input="handleSearch"
          class="search-input"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>

        <el-radio-group v-model="timeFilter" @change="handleFilterChange" class="time-filter">
          <el-radio-button label="today">今天</el-radio-button>
          <el-radio-button label="week">本周</el-radio-button>
          <el-radio-button label="month">本月</el-radio-button>
          <el-radio-button label="all">全部</el-radio-button>
        </el-radio-group>
      </div>
    </el-card>

    <div v-loading="loading" class="history-content">
      <div v-if="!loading && filteredSessions.length === 0" class="empty-state">
        <el-empty description="暂无历史记录">
          <el-button type="primary" @click="$router.push('/chat')">开始对话</el-button>
        </el-empty>
      </div>

      <div v-else class="session-list">
        <div
          v-for="session in paginatedSessions"
          :key="session.sessionKey || session.id"
          class="session-item"
          @click="handleSessionClick(session)"
        >
          <div class="session-info">
            <div class="session-title">{{ session.title || '新会话' }}</div>
            <div class="session-meta">
              <span class="meta-item">
                <el-icon><Clock /></el-icon>
                {{ formatDate(session.updatedAt || session.createdAt) }}
              </span>
              <span class="meta-item">
                <el-icon><ChatDotRound /></el-icon>
                {{ session.messageCount || 0 }} 条消息
              </span>
            </div>
            <div v-if="session.lastMessagePreview" class="session-preview">
              {{ session.lastMessagePreview }}
            </div>
          </div>
          <div class="session-actions">
            <el-button
              type="danger"
              size="small"
              text
              @click.stop="handleDelete(session)"
            >
              <el-icon><Delete /></el-icon>
            </el-button>
          </div>
        </div>
      </div>

      <div v-if="filteredSessions.length > pageSize" class="pagination">
        <el-pagination
          v-model:current-page="currentPage"
          :page-size="pageSize"
          :total="filteredSessions.length"
          layout="prev, pager, next"
          @current-change="handlePageChange"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Clock, ChatDotRound, Delete } from '@element-plus/icons-vue'
import { chatApi } from '@/services/chatApi'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const authStore = useAuthStore()

const sessions = ref([])
const loading = ref(false)
const searchKeyword = ref('')
const timeFilter = ref('all')
const currentPage = ref(1)
const pageSize = ref(10)

const filteredSessions = computed(() => {
  let result = [...sessions.value]

  if (searchKeyword.value) {
    const keyword = searchKeyword.value.toLowerCase()
    result = result.filter(s => 
      (s.title && s.title.toLowerCase().includes(keyword)) ||
      (s.lastMessagePreview && s.lastMessagePreview.toLowerCase().includes(keyword))
    )
  }

  if (timeFilter.value !== 'all') {
    const now = new Date()
    const today = new Date(now.getFullYear(), now.getMonth(), now.getDate())
    const weekAgo = new Date(today.getTime() - 7 * 24 * 60 * 60 * 1000)
    const monthAgo = new Date(today.getTime() - 30 * 24 * 60 * 60 * 1000)

    result = result.filter(s => {
      const date = new Date(s.updatedAt || s.createdAt)
      switch (timeFilter.value) {
        case 'today':
          return date >= today
        case 'week':
          return date >= weekAgo
        case 'month':
          return date >= monthAgo
        default:
          return true
      }
    })
  }

  result.sort((a, b) => {
    const dateA = new Date(a.updatedAt || a.createdAt)
    const dateB = new Date(b.updatedAt || b.createdAt)
    return dateB - dateA
  })

  return result
})

const paginatedSessions = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value
  const end = start + pageSize.value
  return filteredSessions.value.slice(start, end)
})

const fetchSessions = async () => {
  if (!authStore.isAuthenticated) {
    ElMessage.warning('请先登录')
    router.push('/login')
    return
  }

  loading.value = true
  try {
    const response = await chatApi.getSessions()
    if (response && response.success) {
      sessions.value = response.data || []
    }
  } catch (error) {
    console.error('获取历史记录失败:', error)
    ElMessage.error('获取历史记录失败')
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  currentPage.value = 1
}

const handleFilterChange = () => {
  currentPage.value = 1
}

const handlePageChange = (page) => {
  currentPage.value = page
}

const handleSessionClick = (session) => {
  router.push({
    path: '/chat',
    query: { sessionKey: session.sessionKey }
  })
}

const handleDelete = async (session) => {
  try {
    await ElMessageBox.confirm('确定要删除这条对话记录吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    if (session.id) {
      await chatApi.deleteSession(session.id)
    } else if (session.sessionKey) {
      await chatApi.deleteSessionByKey(session.sessionKey)
    }

    const index = sessions.value.findIndex(s => 
      s.id === session.id || s.sessionKey === session.sessionKey
    )
    if (index >= 0) {
      sessions.value.splice(index, 1)
    }

    ElMessage.success('删除成功')
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除失败:', error)
      ElMessage.error('删除失败')
    }
  }
}

const formatDate = (date) => {
  if (!date) return '-'
  const d = new Date(date)
  const now = new Date()
  const diff = now - d
  const oneDay = 24 * 60 * 60 * 1000

  if (diff < oneDay) {
    const hours = Math.floor(diff / (60 * 60 * 1000))
    if (hours < 1) {
      const minutes = Math.floor(diff / (60 * 1000))
      return minutes < 1 ? '刚刚' : `${minutes}分钟前`
    }
    return `${hours}小时前`
  } else if (diff < 7 * oneDay) {
    const days = Math.floor(diff / oneDay)
    return `${days}天前`
  } else {
    return d.toLocaleDateString('zh-CN', {
      year: 'numeric',
      month: '2-digit',
      day: '2-digit'
    })
  }
}

onMounted(() => {
  fetchSessions()
})
</script>

<style scoped>
.history-list {
  max-width: 800px;
  margin: 0 auto;
  padding: 20px;
  min-height: 100vh;
  background: #f5f7fa;
}

.history-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  padding: 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 10px;
  color: white;
}

.history-header h2 {
  margin: 0;
  font-size: 24px;
}

.filter-card {
  margin-bottom: 20px;
  border-radius: 10px;
}

.filter-section {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.search-input {
  width: 100%;
}

.time-filter {
  display: flex;
  flex-wrap: wrap;
}

.history-content {
  min-height: 400px;
}

.empty-state {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 400px;
}

.session-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.session-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px;
  background: white;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
}

.session-item:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.session-info {
  flex: 1;
  overflow: hidden;
}

.session-title {
  font-size: 16px;
  font-weight: 500;
  color: #303133;
  margin-bottom: 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.session-meta {
  display: flex;
  gap: 16px;
  margin-bottom: 6px;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 13px;
  color: #909399;
}

.session-preview {
  font-size: 13px;
  color: #909399;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 500px;
}

.session-actions {
  display: flex;
  gap: 8px;
  margin-left: 16px;
}

.pagination {
  display: flex;
  justify-content: center;
  margin-top: 20px;
  padding: 20px 0;
}

@media (max-width: 768px) {
  .history-list {
    padding: 10px;
  }

  .history-header {
    flex-direction: column;
    gap: 15px;
    text-align: center;
  }

  .filter-section {
    gap: 10px;
  }

  .time-filter {
    justify-content: center;
  }

  .session-meta {
    flex-direction: column;
    gap: 4px;
  }

  .session-preview {
    max-width: 100%;
  }
}
</style>
