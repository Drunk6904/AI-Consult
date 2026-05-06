<template>
  <div class="service-records-page">
    <div class="page-bg">
      <div class="gradient-orb orb-1"></div>
      <div class="gradient-orb orb-2"></div>
    </div>
    
    <div class="page-container">
      <div class="page-header">
        <button class="back-btn" @click="$router.push('/user')">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <line x1="19" y1="12" x2="5" y2="12"/>
            <polyline points="12 19 5 12 12 5"/>
          </svg>
        </button>
        <h1>客服记录</h1>
        <div class="header-spacer"></div>
      </div>
      
      <div class="records-content" v-loading="loading">
        <div v-if="!loading && records.length === 0" class="empty-state">
          <div class="empty-icon">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
              <path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/>
              <circle cx="9" cy="7" r="4"/>
              <path d="M23 21v-2a4 4 0 0 0-3-3.87"/>
              <path d="M16 3.13a4 4 0 0 1 0 7.75"/>
            </svg>
          </div>
          <h3>暂无客服记录</h3>
          <p>您还没有人工客服服务记录</p>
        </div>
        
        <div v-else class="records-list">
          <div
            v-for="record in records"
            :key="record.id"
            class="record-card"
          >
            <div class="record-header">
              <div class="record-id">
                <span class="label">服务编号</span>
                <span class="value">#{{ record.id }}</span>
              </div>
              <div class="record-status" :class="record.status">
                {{ getStatusLabel(record.status) }}
              </div>
            </div>
            
            <div class="record-body">
              <div class="record-info">
                <div class="info-row">
                  <div class="info-item">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                      <path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/>
                      <circle cx="9" cy="7" r="4"/>
                    </svg>
                    <div class="info-content">
                      <span class="info-label">客服人员</span>
                      <span class="info-value">{{ record.agentName || '未分配' }}</span>
                    </div>
                  </div>
                  
                  <div class="info-item">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                      <circle cx="12" cy="12" r="10"/>
                      <polyline points="12 6 12 12 16 14"/>
                    </svg>
                    <div class="info-content">
                      <span class="info-label">服务时长</span>
                      <span class="info-value">{{ record.duration || '-' }}</span>
                    </div>
                  </div>
                </div>
                
                <div class="info-row">
                  <div class="info-item">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                      <rect x="3" y="4" width="18" height="18" rx="2" ry="2"/>
                      <line x1="16" y1="2" x2="16" y2="6"/>
                      <line x1="8" y1="2" x2="8" y2="6"/>
                      <line x1="3" y1="10" x2="21" y2="10"/>
                    </svg>
                    <div class="info-content">
                      <span class="info-label">开始时间</span>
                      <span class="info-value">{{ formatDate(record.createdAt) }}</span>
                    </div>
                  </div>
                  
                  <div class="info-item">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                      <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/>
                    </svg>
                    <div class="info-content">
                      <span class="info-label">消息数</span>
                      <span class="info-value">{{ record.messageCount || 0 }} 条</span>
                    </div>
                  </div>
                </div>
                
                <div v-if="record.reason" class="reason-section">
                  <span class="reason-label">转接原因</span>
                  <p class="reason-text">{{ record.reason }}</p>
                </div>
              </div>
            </div>
            
            <div class="record-footer">
              <button class="detail-btn" @click="viewDetail(record)">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/>
                  <circle cx="12" cy="12" r="3"/>
                </svg>
                查看详情
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { customerServiceApi } from '@/services/customerService'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const authStore = useAuthStore()

const loading = ref(false)
const records = ref([])

const getStatusLabel = (status) => {
  const map = {
    0: '等待接入',
    1: '进行中',
    2: '已完成',
    3: '已取消'
  }
  return map[status] || '未知'
}

const formatDate = (date) => {
  if (!date) return '-'
  const d = new Date(date)
  return d.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

const loadRecords = async () => {
  if (!authStore.isAuthenticated) {
    ElMessage.warning('请先登录')
    router.push('/login')
    return
  }

  loading.value = true
  try {
    const response = await customerServiceApi.getMyServiceRecords()
    if (response && response.success) {
      records.value = response.data || []
    }
  } catch (err) {
    console.error('获取客服记录失败:', err)
    ElMessage.error('获取客服记录失败')
  } finally {
    loading.value = false
  }
}

const viewDetail = (record) => {
  router.push({
    path: '/service-record-detail',
    query: { id: record.id }
  })
}

onMounted(() => {
  loadRecords()
})
</script>

<style scoped>
@import url('https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700;800&display=swap');

.service-records-page {
  font-family: 'Inter', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
  min-height: 100vh;
  background: #0f172a;
  color: white;
  position: relative;
  overflow-x: hidden;
}

.page-bg {
  position: fixed;
  inset: 0;
  overflow: hidden;
  pointer-events: none;
}

.gradient-orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(100px);
  opacity: 0.3;
}

.orb-1 {
  width: 400px;
  height: 400px;
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%);
  top: -100px;
  right: -100px;
}

.orb-2 {
  width: 300px;
  height: 300px;
  background: linear-gradient(135deg, #06b6d4 0%, #3b82f6 100%);
  bottom: -50px;
  left: -50px;
}

.page-container {
  position: relative;
  z-index: 1;
  max-width: 800px;
  margin: 0 auto;
  padding: 20px;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20px 0;
  margin-bottom: 20px;
}

.back-btn {
  width: 44px;
  height: 44px;
  background: rgba(255, 255, 255, 0.1);
  border: none;
  border-radius: 12px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s;
}

.back-btn:hover {
  background: rgba(255, 255, 255, 0.15);
}

.back-btn svg {
  width: 20px;
  height: 20px;
  color: white;
}

.page-header h1 {
  font-size: 20px;
  font-weight: 600;
}

.header-spacer {
  width: 44px;
}

.records-content {
  min-height: 400px;
}

.empty-state {
  text-align: center;
  padding: 60px 20px;
}

.empty-icon {
  width: 80px;
  height: 80px;
  margin: 0 auto 20px;
  background: rgba(16, 185, 129, 0.2);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.empty-icon svg {
  width: 40px;
  height: 40px;
  color: #34d399;
}

.empty-state h3 {
  font-size: 18px;
  font-weight: 600;
  margin-bottom: 8px;
}

.empty-state p {
  font-size: 14px;
  color: #64748b;
}

.records-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.record-card {
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 16px;
  overflow: hidden;
  transition: all 0.2s;
}

.record-card:hover {
  background: rgba(255, 255, 255, 0.08);
  border-color: rgba(99, 102, 241, 0.3);
}

.record-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  background: rgba(255, 255, 255, 0.03);
  border-bottom: 1px solid rgba(255, 255, 255, 0.05);
}

.record-id .label {
  font-size: 12px;
  color: #64748b;
  margin-right: 8px;
}

.record-id .value {
  font-size: 13px;
  font-weight: 500;
  font-family: 'Monaco', 'Consolas', monospace;
}

.record-status {
  padding: 6px 14px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 500;
}

.record-status.status-0 {
  background: rgba(251, 191, 36, 0.2);
  color: #fbbf24;
}

.record-status.status-1 {
  background: rgba(59, 130, 246, 0.2);
  color: #60a5fa;
}

.record-status.status-2 {
  background: rgba(16, 185, 129, 0.2);
  color: #34d399;
}

.record-status.status-3 {
  background: rgba(100, 116, 139, 0.2);
  color: #94a3b8;
}

.record-body {
  padding: 20px;
}

.record-info {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.info-row {
  display: flex;
  gap: 24px;
}

.info-item {
  display: flex;
  align-items: center;
  gap: 12px;
  flex: 1;
}

.info-item svg {
  width: 18px;
  height: 18px;
  color: #64748b;
  flex-shrink: 0;
}

.info-content {
  display: flex;
  flex-direction: column;
}

.info-label {
  font-size: 11px;
  color: #64748b;
  margin-bottom: 2px;
}

.info-value {
  font-size: 14px;
  font-weight: 500;
}

.reason-section {
  padding-top: 16px;
  border-top: 1px solid rgba(255, 255, 255, 0.05);
}

.reason-label {
  font-size: 12px;
  color: #64748b;
  margin-bottom: 8px;
  display: block;
}

.reason-text {
  font-size: 14px;
  color: #cbd5e1;
  line-height: 1.6;
  background: rgba(255, 255, 255, 0.03);
  padding: 12px 16px;
  border-radius: 10px;
}

.record-footer {
  padding: 16px 20px;
  border-top: 1px solid rgba(255, 255, 255, 0.05);
  display: flex;
  justify-content: flex-end;
}

.detail-btn {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 10px 20px;
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%);
  border: none;
  border-radius: 10px;
  color: white;
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
  font-family: inherit;
}

.detail-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 16px rgba(99, 102, 241, 0.4);
}

.detail-btn svg {
  width: 16px;
  height: 16px;
}

@media (max-width: 640px) {
  .info-row {
    flex-direction: column;
    gap: 12px;
  }

  .page-header h1 {
    font-size: 18px;
  }
}
</style>
