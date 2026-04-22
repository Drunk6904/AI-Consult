<template>
  <div class="dashboard" v-loading="loading">
    <h2>数据洞察</h2>
    
    <el-row :gutter="20" class="stats-row">
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-icon user-icon">
              <el-icon :size="32"><User /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ stats.userCount }}</div>
              <div class="stat-label">用户数量</div>
            </div>
          </div>
        </el-card>
      </el-col>
      
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-icon api-icon">
              <el-icon :size="32"><Connection /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ stats.apiCallCount }}</div>
              <div class="stat-label">API 调用次数</div>
            </div>
          </div>
        </el-card>
      </el-col>
      
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-icon doc-icon">
              <el-icon :size="32"><Document /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ stats.documentCount }}</div>
              <div class="stat-label">知识库文档数</div>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-icon consult-icon">
              <el-icon :size="28"><ChatDotRound /></el-icon>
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
            <div class="stat-icon confidence-icon">
              <el-icon :size="28"><TrendCharts /></el-icon>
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
              <el-icon :size="28"><Service /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ formatRate(overview.humanTransferRate) }}%</div>
              <div class="stat-label">转人工率</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>
    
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
import { ref, reactive, onMounted, computed } from 'vue'
import { dashboardApi } from '@/services/dashboard'
import { analyticsApi } from '@/services/analytics'
import { ElMessage } from 'element-plus'

const loading = ref(false)
const error = ref('')

const stats = reactive({
  userCount: 0,
  apiCallCount: 0,
  documentCount: 0,
  totalWordCount: 0
})

const overview = reactive({
  totalQueries: 0,
  uniqueUsers: 0,
  avgConfidence: 0,
  humanTransferRate: 0
})

const topQuestions = ref([])
const lowConfidenceQuestions = ref([])
const hourlyDistribution = ref([])

const topQuestionsEmptyText = computed(() => loading.value ? '加载中...' : '暂无数据')
const lowConfidenceEmptyText = computed(() => loading.value ? '加载中...' : '暂无数据')
const distributionEmptyText = computed(() => loading.value ? '加载中...' : '暂无数据')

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

const loadStats = async () => {
  try {
    const response = await dashboardApi.getStats()
    if (response.success && response.data) {
      Object.assign(stats, response.data)
    }
  } catch (err) {
    console.error('加载统计数据失败:', err)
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

const loadAllData = async () => {
  loading.value = true
  error.value = ''
  
  try {
    await Promise.all([
      loadStats(),
      loadOverview(),
      loadTopQuestions(),
      loadLowConfidenceQuestions(),
      loadHourlyDistribution()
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
</script>

<style scoped>
.dashboard {
  padding: 20px;
}

.dashboard h2 {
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
  padding: 8px;
}

.stat-icon {
  width: 50px;
  height: 50px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 12px;
  color: white;
}

.user-icon {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.api-icon {
  background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
}

.doc-icon {
  background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);
}

.consult-icon {
  background: linear-gradient(135deg, #43e97b 0%, #38f9d7 100%);
}

.confidence-icon {
  background: linear-gradient(135deg, #fa709a 0%, #fee140 100%);
}

.transfer-icon {
  background: linear-gradient(135deg, #a18cd1 0%, #fbc2eb 100%);
}

.stat-info {
  flex: 1;
}

.stat-value {
  font-size: 22px;
  font-weight: bold;
  color: #333;
  margin-bottom: 2px;
}

.stat-label {
  font-size: 12px;
  color: #999;
}

.table-row {
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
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
