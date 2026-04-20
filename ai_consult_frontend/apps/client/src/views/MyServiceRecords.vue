<template>
  <div class="my-service-records">
    <h2>服务记录</h2>
    <el-table :data="records" style="width: 100%" v-loading="loading" :empty-text="'暂无服务记录'">
      <el-table-column prop="serviceType" label="服务类型" width="120">
        <template #default="{ row }">
          {{ getTypeLabel(row.serviceType) }}
        </template>
      </el-table-column>
      <el-table-column prop="description" label="描述" min-width="200" show-overflow-tooltip />
      <el-table-column prop="status" label="状态" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="getStatusType(row.status)">{{ getStatusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="resolution" label="解决方案" min-width="200" show-overflow-tooltip />
      <el-table-column prop="createdAt" label="时间" width="180">
        <template #default="{ row }">
          {{ formatTime(row.createdAt) }}
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { serviceRecordApi } from '@/services/serviceRecord'
import { ElMessage } from 'element-plus'

const loading = ref(false)
const records = ref([])

const getTypeLabel = (type) => {
  const map = { ai_consultation: 'AI咨询', human_service: '人工客服', complaint: '投诉', other: '其他' }
  return map[type] || type || '咨询'
}

const getStatusType = (status) => {
  const map = { pending: 'warning', in_progress: 'primary', resolved: 'success', closed: 'info' }
  return map[status] || 'info'
}

const getStatusLabel = (status) => {
  const map = { pending: '待处理', in_progress: '处理中', resolved: '已解决', closed: '已关闭' }
  return map[status] || status
}

const formatTime = (time) => {
  if (!time) return ''
  return new Date(time).toLocaleString('zh-CN')
}

const loadRecords = async () => {
  loading.value = true
  try {
    const response = await serviceRecordApi.getMyRecords()
    if (response.success) {
      records.value = response.data || []
    }
  } catch (err) {
    ElMessage.error('加载服务记录失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadRecords()
})
</script>

<style scoped>
.my-service-records {
  padding: 20px;
}
.my-service-records h2 {
  margin-bottom: 20px;
}
</style>
