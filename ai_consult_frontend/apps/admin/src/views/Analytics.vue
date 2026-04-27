<template>
  <div class="analytics" v-loading="loading">
    <h2>数据洞察</h2>
    
    <el-row :gutter="20" class="stats-row">
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-icon consult-icon">
              <el-icon :size="32"><ChatDotRound /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ overview.totalQueries }}</div>
              <div class="stat-label">总咨询量</div>
            </div>
          </div>
        </el-card>
      </el-col>
      
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-icon user-icon">
              <el-icon :size="32"><User /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ overview.uniqueUsers }}</div>
              <div class="stat-label">独立用户数</div>
            </div>
          </div>
        </el-card>
      </el-col>
      
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-icon confidence-icon">
              <el-icon :size="32"><TrendCharts /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ overview.avgConfidence }}%</div>
              <div class="stat-label">平均置信度</div>
            </div>
          </div>
        </el-card>
      </el-col>
      
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-icon transfer-icon">
              <el-icon :size="32"><Service /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ formatRate(overview.humanTransferRate) }}%</div>
              <div class="stat-label">转人工率</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="always" class="classification-card">
      <template #header>
        <div class="card-header">
          <span>问题分类统计</span>
          <div class="header-actions">
            <el-input-number 
              v-model="classificationLimit" 
              :min="10" 
              :max="500" 
              :step="10"
              size="small"
              style="width: 100px; margin-right: 10px;"
            />
            <el-button 
              type="primary" 
              size="small" 
              @click="startClassificationTask"
              :loading="classificationLoading"
              :disabled="classificationLoading"
            >
              {{ classificationLoading ? '分类中...' : '开始分类' }}
            </el-button>
            <el-button 
              v-if="classificationTask && classificationTask.status === 'RUNNING'"
              type="danger" 
              size="small" 
              @click="cancelClassificationTask"
            >
              取消
            </el-button>
          </div>
        </div>
      </template>

      <div v-if="classificationTask" class="task-progress">
        <el-progress 
          :percentage="classificationTask.progress" 
          :status="getTaskStatus(classificationTask.status)"
        />
        <div class="task-info">
          <span>状态: {{ getTaskStatusText(classificationTask.status) }}</span>
          <span>已处理: {{ classificationTask.processed }} / {{ classificationTask.total }}</span>
          <span v-if="classificationTask.elapsedTime">耗时: {{ classificationTask.elapsedTime }}</span>
        </div>
        <div v-if="classificationTask.errorMessage" class="task-error">
          <el-alert :title="classificationTask.errorMessage" type="error" show-icon />
        </div>
      </div>

      <el-table 
        :data="categorizedQuestions" 
        style="width: 100%"
        max-height="400"
        :empty-text="categorizedEmptyText"
      >
        <el-table-column type="index" label="#" width="50" />
        <el-table-column prop="category" label="问题类别" width="200">
          <template #default="{ row }">
            <el-tag type="primary">{{ row.category }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="count" label="问题数量" width="100" align="center">
          <template #default="{ row }">
            <el-tag type="success">{{ row.count }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="percentage" label="占比" width="100" align="center">
          <template #default="{ row }">
            {{ row.percentage }}%
          </template>
        </el-table-column>
        <el-table-column prop="sampleQuestions" label="示例问题">
          <template #default="{ row }">
            <div class="sample-questions">
              <div v-for="(sample, idx) in row.sampleQuestions" :key="idx" class="sample-item">
                {{ idx + 1 }}. {{ sample }}
              </div>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
    
    <el-row :gutter="20" class="table-row">
      <el-col :span="12">
        <el-card shadow="always">
          <template #header>
            <div class="card-header">
              <span>TOP10 热门问题</span>
            </div>
          </template>
          <el-table 
            :data="topQuestions" 
            style="width: 100%"
            max-height="400"
            :empty-text="topQuestionsEmptyText"
          >
            <el-table-column type="index" label="#" width="50" />
            <el-table-column prop="question" label="问题内容" show-overflow-tooltip />
            <el-table-column prop="count" label="提问次数" width="100" align="center">
              <template #default="{ row }">
                <el-tag type="primary">{{ row.count }}</el-tag>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
      
      <el-col :span="12">
        <el-card shadow="always">
          <template #header>
            <div class="card-header">
              <span>低置信度问题</span>
              <el-tooltip content="置信度低于 70% 的问题，需要关注优化" placement="top">
                <el-icon class="help-icon"><QuestionFilled /></el-icon>
              </el-tooltip>
            </div>
          </template>
          <el-table 
            :data="lowConfidenceQuestions" 
            style="width: 100%"
            max-height="400"
            :empty-text="lowConfidenceEmptyText"
          >
            <el-table-column prop="question" label="问题内容" show-overflow-tooltip />
            <el-table-column prop="avgConfidence" label="平均置信度" width="110" align="center">
              <template #default="{ row }">
                <el-progress 
                  :percentage="row.avgConfidence" 
                  :color="getConfidenceColor(row.avgConfidence)"
                  :stroke-width="8"
                />
              </template>
            </el-table-column>
            <el-table-column prop="count" label="出现次数" width="90" align="center">
              <template #default="{ row }">
                <el-tag type="warning">{{ row.count }}</el-tag>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>
    
    <el-card shadow="always" class="distribution-card">
      <template #header>
        <div class="card-header">
          <span>咨询时段分布</span>
        </div>
      </template>
      <el-table 
        :data="hourlyDistribution" 
        style="width: 100%"
        :empty-text="distributionEmptyText"
      >
        <el-table-column prop="hour" label="时段" width="100" align="center">
          <template #default="{ row }">
            {{ formatHour(row.hour) }}
          </template>
        </el-table-column>
        <el-table-column prop="count" label="咨询量" align="center">
          <template #default="{ row }">
            <div class="bar-container">
              <div 
                class="bar" 
                :style="{ width: getBarWidth(row.count) + '%' }"
              ></div>
              <span class="bar-value">{{ row.count }}</span>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
    
    <el-alert
      v-if="error"
      :title="error"
      type="error"
      show-icon
      class="error-alert"
      @close="error = ''"
    />
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed, onUnmounted } from 'vue'
import { analyticsApi } from '@/services/analytics'
import { ElMessage } from 'element-plus'

const loading = ref(false)
const error = ref('')

const overview = reactive({
  totalQueries: 0,
  uniqueUsers: 0,
  avgConfidence: 0,
  humanTransferRate: 0
})

const topQuestions = ref([])
const lowConfidenceQuestions = ref([])
const hourlyDistribution = ref([])
const categorizedQuestions = ref([])

const classificationLimit = ref(100)
const classificationLoading = ref(false)
const classificationTask = ref(null)
let statusCheckInterval = null

const topQuestionsEmptyText = computed(() => loading.value ? '加载中...' : '暂无数据')
const lowConfidenceEmptyText = computed(() => loading.value ? '加载中...' : '暂无数据')
const distributionEmptyText = computed(() => loading.value ? '加载中...' : '暂无数据')
const categorizedEmptyText = computed(() => classificationLoading.value ? '分类中...' : '暂无数据，请点击"开始分类"')

const formatHour = (hour) => {
  return `${hour.toString().padStart(2, '0')}:00 - ${(hour + 1).toString().padStart(2, '0')}:00`
}

const formatRate = (rate) => {
  if (rate === null || rate === undefined) return '0.0'
  return Number(rate).toFixed(1)
}

const getConfidenceColor = (confidence) => {
  if (confidence < 50) return '#f56c6c'
  if (confidence < 70) return '#e6a23c'
  return '#67c23a'
}

const getBarWidth = (count) => {
  const maxCount = Math.max(...hourlyDistribution.value.map(h => h.count), 1)
  return (count / maxCount) * 100
}

const getTaskStatus = (status) => {
  switch (status) {
    case 'COMPLETED': return 'success'
    case 'FAILED': return 'exception'
    case 'RUNNING': return ''
    default: return ''
  }
}

const getTaskStatusText = (status) => {
  switch (status) {
    case 'PENDING': return '等待中'
    case 'RUNNING': return '运行中'
    case 'COMPLETED': return '已完成'
    case 'FAILED': return '失败'
    case 'CANCELLED': return '已取消'
    default: return status
  }
}

const loadOverview = async () => {
  try {
    const response = await analyticsApi.getOverview()
    if (response.success && response.data) {
      Object.assign(overview, response.data)
    }
  } catch (err) {
    console.error('加载概览数据失败:', err)
  }
}

const loadTopQuestions = async () => {
  try {
    const response = await analyticsApi.getTopQuestions(10)
    if (response.success && response.data) {
      topQuestions.value = response.data
    }
  } catch (err) {
    console.error('加载热门问题失败:', err)
  }
}

const loadLowConfidenceQuestions = async () => {
  try {
    const response = await analyticsApi.getLowConfidenceQuestions(0.7)
    if (response.success && response.data) {
      lowConfidenceQuestions.value = response.data
    }
  } catch (err) {
    console.error('加载低置信度问题失败:', err)
  }
}

const loadHourlyDistribution = async () => {
  try {
    const response = await analyticsApi.getHourlyDistribution()
    if (response.success && response.data) {
      hourlyDistribution.value = response.data
    }
  } catch (err) {
    console.error('加载时段分布失败:', err)
  }
}

const loadCategorizedQuestions = async () => {
  try {
    const response = await analyticsApi.getCategorizedQuestions(20)
    if (response.success && response.data) {
      categorizedQuestions.value = response.data
    }
  } catch (err) {
    console.error('加载分类问题失败:', err)
  }
}

const startClassificationTask = async () => {
  classificationLoading.value = true
  try {
    const response = await analyticsApi.startClassification(classificationLimit.value)
    if (response.success) {
      ElMessage.success('分类任务已启动')
      classificationTask.value = {
        taskId: response.taskId,
        status: 'RUNNING',
        progress: 0,
        total: classificationLimit.value,
        processed: 0
      }
      startStatusCheck(response.taskId)
    } else {
      ElMessage.error(response.message || '启动分类任务失败')
    }
  } catch (err) {
    console.error('启动分类任务失败:', err)
    ElMessage.error('启动分类任务失败')
  } finally {
    classificationLoading.value = false
  }
}

const startStatusCheck = (taskId) => {
  if (statusCheckInterval) {
    clearInterval(statusCheckInterval)
  }
  
  statusCheckInterval = setInterval(async () => {
    try {
      const response = await analyticsApi.getClassificationStatus(taskId)
      if (response.success && response.data) {
        classificationTask.value = response.data
        
        if (response.data.status === 'COMPLETED' || 
            response.data.status === 'FAILED' || 
            response.data.status === 'CANCELLED') {
          clearInterval(statusCheckInterval)
          statusCheckInterval = null
          
          if (response.data.status === 'COMPLETED') {
            ElMessage.success('分类任务完成')
            await loadCategorizedQuestions()
          } else if (response.data.status === 'FAILED') {
            ElMessage.error('分类任务失败: ' + (response.data.errorMessage || '未知错误'))
          }
        }
      }
    } catch (err) {
      console.error('获取任务状态失败:', err)
    }
  }, 2000)
}

const cancelClassificationTask = async () => {
  if (!classificationTask.value) return
  
  try {
    const response = await analyticsApi.cancelClassification(classificationTask.value.taskId)
    if (response.success) {
      ElMessage.success('任务已取消')
      if (statusCheckInterval) {
        clearInterval(statusCheckInterval)
        statusCheckInterval = null
      }
      classificationTask.value = { ...classificationTask.value, status: 'CANCELLED' }
    }
  } catch (err) {
    console.error('取消任务失败:', err)
    ElMessage.error('取消任务失败')
  }
}

const loadAllData = async () => {
  loading.value = true
  error.value = ''
  
  try {
    await Promise.all([
      loadOverview(),
      loadTopQuestions(),
      loadLowConfidenceQuestions(),
      loadHourlyDistribution(),
      loadCategorizedQuestions()
    ])
  } catch (err) {
    error.value = '加载数据失败，请稍后重试'
    ElMessage.error('加载数据失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadAllData()
})

onUnmounted(() => {
  if (statusCheckInterval) {
    clearInterval(statusCheckInterval)
  }
})
</script>

<style scoped>
.analytics {
  padding: 20px;
}

.analytics h2 {
  margin-bottom: 20px;
  color: #333;
}

.stats-row {
  margin-bottom: 20px;
}

.stat-card {
  border-radius: 8px;
}

.stat-content {
  display: flex;
  align-items: center;
  padding: 10px;
}

.stat-icon {
  width: 60px;
  height: 60px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 15px;
  color: white;
}

.consult-icon {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.user-icon {
  background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
}

.confidence-icon {
  background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);
}

.transfer-icon {
  background: linear-gradient(135deg, #fa709a 0%, #fee140 100%);
}

.stat-info {
  flex: 1;
}

.stat-value {
  font-size: 28px;
  font-weight: bold;
  color: #333;
  margin-bottom: 5px;
}

.stat-label {
  font-size: 14px;
  color: #999;
}

.classification-card {
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-actions {
  display: flex;
  align-items: center;
}

.task-progress {
  margin-bottom: 20px;
  padding: 15px;
  background: #f5f7fa;
  border-radius: 8px;
}

.task-info {
  display: flex;
  gap: 20px;
  margin-top: 10px;
  font-size: 14px;
  color: #606266;
}

.task-error {
  margin-top: 10px;
}

.sample-questions {
  font-size: 13px;
  color: #606266;
}

.sample-item {
  padding: 2px 0;
  border-bottom: 1px dashed #ebeef5;
}

.sample-item:last-child {
  border-bottom: none;
}

.table-row {
  margin-bottom: 20px;
}

.help-icon {
  cursor: help;
  color: #909399;
}

.distribution-card {
  margin-top: 20px;
}

.bar-container {
  display: flex;
  align-items: center;
  width: 100%;
}

.bar {
  height: 20px;
  background: linear-gradient(90deg, #667eea 0%, #764ba2 100%);
  border-radius: 4px;
  transition: width 0.3s ease;
  min-width: 2px;
}

.bar-value {
  margin-left: 10px;
  color: #606266;
  font-weight: 500;
}

.error-alert {
  position: fixed;
  bottom: 20px;
  right: 20px;
  max-width: 400px;
  z-index: 1000;
}
</style>
