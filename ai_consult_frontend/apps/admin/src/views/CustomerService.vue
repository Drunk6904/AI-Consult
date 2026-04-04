<template>
  <div class="customer-service-panel">
    <div class="panel-header">
      <h2>人工客服接单</h2>
      <el-button type="primary" @click="refreshRequests" :loading="loading">
        <el-icon><Refresh /></el-icon>
        刷新
      </el-button>
    </div>
    
    <!-- 待处理请求列表 -->
    <div class="requests-list">
      <el-empty v-if="pendingRequests.length === 0" description="暂无待处理的请求" />
      
      <el-card v-for="request in pendingRequests" :key="request.id" class="request-card" shadow="hover">
        <div class="request-header">
          <el-tag type="warning">待处理</el-tag>
          <span class="request-time">{{ formatTime(request.createdAt) }}</span>
        </div>
        
        <div class="request-content">
          <div class="request-info">
            <el-icon><User /></el-icon>
            <span>用户 ID: {{ request.userId }}</span>
          </div>
          <div class="request-reason">
            <strong>问题描述：</strong>
            <span>{{ request.reason || '无' }}</span>
          </div>
        </div>
        
        <div class="request-actions">
          <el-button type="primary" @click="grabRequest(request.id)" :loading="grabbingId === request.id">
            <el-icon><Check /></el-icon>
            抢单
          </el-button>
          <el-button type="info" @click="viewDetail(request)">
            <el-icon><View /></el-icon>
            详情
          </el-button>
        </div>
      </el-card>
    </div>
    
    <!-- 已接单列表 -->
    <div class="my-requests" v-if="myRequests.length > 0">
      <h3>我的已接单</h3>
      <el-card v-for="request in myRequests" :key="request.id" class="request-card" shadow="hover">
        <div class="request-header">
          <el-tag type="success">已接单</el-tag>
          <span class="request-time">{{ formatTime(request.createdAt) }}</span>
        </div>
        
        <div class="request-content">
          <div class="request-info">
            <el-icon><User /></el-icon>
            <span>用户 ID: {{ request.userId }}</span>
          </div>
          <div class="request-reason">
            <strong>问题描述：</strong>
            <span>{{ request.reason || '无' }}</span>
          </div>
        </div>
        
        <div class="request-actions">
          <el-button type="success" @click="startChat(request)">
            <el-icon><ChatDotRound /></el-icon>
            开始聊天
          </el-button>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh, User, Check, View, ChatDotRound } from '@element-plus/icons-vue'
import { customerServiceApi } from '@/services/customerService'

const pendingRequests = ref([])
const myRequests = ref([])
const loading = ref(false)
const grabbingId = ref(null)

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

// 刷新请求列表
const refreshRequests = () => {
  fetchPendingRequests()
  ElMessage.success('刷新成功')
}

// 抢单
const grabRequest = async (recordId) => {
  grabbingId.value = recordId
  try {
    const response = await customerServiceApi.grabRequest(recordId)
    if (response.success) {
      ElMessage.success('抢单成功')
      // 从待处理列表移除
      pendingRequests.value = pendingRequests.value.filter(r => r.id !== recordId)
      // 添加到已接单列表
      myRequests.value.push(response.data)
    } else {
      ElMessage.error(response.error || '抢单失败')
    }
  } catch (err) {
    ElMessage.error('抢单失败')
    console.error(err)
  } finally {
    grabbingId.value = null
  }
}

// 查看详情
const viewDetail = (request) => {
  ElMessageBox.alert(
    `用户 ID: ${request.userId}\n问题描述：${request.reason || '无'}\n请求时间：${formatTime(request.createdAt)}`,
    '请求详情',
    {
      confirmButtonText: '确定'
    }
  )
}

// 开始聊天
const startChat = (request) => {
  // TODO: 跳转到与用户的聊天页面
  ElMessage.info('聊天功能开发中...')
}

// 格式化时间
const formatTime = (timeString) => {
  if (!timeString) return ''
  const date = new Date(timeString)
  return date.toLocaleString('zh-CN')
}

// 生命周期
onMounted(() => {
  fetchPendingRequests()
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

.requests-list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(350px, 1fr));
  gap: 20px;
  margin-bottom: 30px;
}

.request-card {
  transition: all 0.3s;
}

.request-card:hover {
  transform: translateY(-4px);
}

.request-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.request-time {
  font-size: 12px;
  color: #909399;
}

.request-content {
  margin-bottom: 16px;
}

.request-info {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
  color: #606266;
}

.request-reason {
  padding: 12px;
  background-color: #f5f7fa;
  border-radius: 4px;
  font-size: 14px;
  line-height: 1.6;
}

.request-reason strong {
  color: #303133;
}

.request-actions {
  display: flex;
  gap: 12px;
  justify-content: flex-end;
}

.my-requests {
  background-color: #fff;
  padding: 20px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.my-requests h3 {
  margin-top: 0;
  margin-bottom: 20px;
  color: #303133;
}
</style>
