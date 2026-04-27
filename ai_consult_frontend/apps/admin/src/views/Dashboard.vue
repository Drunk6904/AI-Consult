<template>
  <div class="dashboard" v-loading="loading">
    <div class="page-header">
      <div class="header-content">
        <h1 class="page-title">数据洞察</h1>
        <p class="page-subtitle">实时监控系统运营数据与关键指标</p>
      </div>
      <div class="header-actions">
        <el-button @click="loadAllData" :loading="loading" class="refresh-btn">
          <el-icon><Refresh /></el-icon>
          刷新数据
        </el-button>
      </div>
    </div>
    
    <div class="stats-grid">
      <div class="stat-card" v-for="(stat, index) in statCards" :key="index">
        <div class="stat-card-content">
          <div class="stat-icon" :style="{ background: stat.gradient }">
            <component :is="stat.icon" />
          </div>
          <div class="stat-details">
            <div class="stat-value">{{ stat.value }}</div>
            <div class="stat-label">{{ stat.label }}</div>
          </div>
        </div>
        <div class="stat-trend" v-if="stat.trend !== null">
          <span :class="['trend-badge', stat.trend > 0 ? 'up' : 'down']">
            <el-icon><component :is="stat.trend > 0 ? 'Top' : 'Bottom'" /></el-icon>
            {{ Math.abs(stat.trend).toFixed(1) }}%
          </span>
          <span class="trend-label">较昨日</span>
        </div>
      </div>
    </div>
    
    <div class="content-grid">
      <div class="card top-questions-card">
        <div class="card-header">
          <div class="card-title-group">
            <h3 class="card-title">问题分类统计</h3>
            <span class="card-subtitle">按类别聚合的用户咨询</span>
          </div>
          <div class="card-actions">
            <el-radio-group v-model="questionViewMode" size="small" style="margin-right: 12px;">
              <el-radio-button value="category">分类</el-radio-button>
              <el-radio-button value="raw">原始</el-radio-button>
            </el-radio-group>
            <el-button 
              v-if="questionViewMode === 'category'"
              type="primary" 
              size="small"
              :loading="classificationLoading"
              :disabled="classificationStatus === 'RUNNING'"
              @click="startClassification"
            >
              {{ classificationStatus === 'RUNNING' ? '分类中...' : '开始整理' }}
            </el-button>
          </div>
        </div>
        <div class="card-body">
          <div v-if="questionViewMode === 'category'">
            <div v-if="classificationStatus === 'RUNNING'" class="classification-progress">
              <div class="progress-header">
                <span class="progress-title">正在分析问题...</span>
                <span class="progress-stats">{{ classificationProcessed }} / {{ classificationTotal }}</span>
              </div>
              <el-progress 
                :percentage="classificationProgress" 
                :stroke-width="12"
                :format="() => `${classificationProgress}%`"
              />
              <div class="progress-info">
                <span>已处理: {{ classificationProcessed }} 条</span>
                <span>失败: {{ classificationFailed }} 条</span>
                <span>耗时: {{ classificationElapsedTime }}秒</span>
              </div>
              <el-button 
                type="danger" 
                size="small" 
                plain 
                style="margin-top: 12px;"
                @click="cancelClassification"
              >
                取消任务
              </el-button>
            </div>
            <div v-else-if="classificationStatus === 'FAILED'" class="classification-error">
              <el-icon :size="32" color="#ef4444"><CircleClose /></el-icon>
              <p>分类失败: {{ classificationError }}</p>
              <el-button type="primary" size="small" @click="startClassification">重试</el-button>
            </div>
            <div v-else-if="categorizedQuestions.length === 0" class="empty-state">
              <el-icon :size="48"><Document /></el-icon>
              <p>点击"开始整理"按钮进行问题分类</p>
            </div>
            <div v-else>
              <div v-if="classificationStats" class="classification-stats-summary">
                <div class="stat-item">
                  <span class="stat-label">规则匹配</span>
                  <span class="stat-value rule">{{ classificationStats.ruleClassified || 0 }} ({{ classificationStats.rulePercentage || 0 }}%)</span>
                </div>
                <div class="stat-item">
                  <span class="stat-label">相似度匹配</span>
                  <span class="stat-value similarity">{{ classificationStats.similarityClassified || 0 }} ({{ classificationStats.similarityPercentage || 0 }}%)</span>
                </div>
                <div class="stat-item">
                  <span class="stat-label">AI分类</span>
                  <span class="stat-value ai">{{ classificationStats.aiClassified || 0 }} ({{ classificationStats.aiPercentage || 0 }}%)</span>
                </div>
                <div class="stat-item">
                  <span class="stat-label">总耗时</span>
                  <span class="stat-value">{{ classificationElapsedTime }}秒</span>
                </div>
              </div>
              <div class="category-list">
                <div 
                  v-for="(item, index) in categorizedQuestions" 
                  :key="index" 
                  class="category-item"
                >
                  <div class="category-header">
                    <div class="category-name">{{ item.category }}</div>
                    <div class="category-stats">
                      <span class="category-count">{{ item.count }}次</span>
                      <span class="category-percent">{{ item.percentage }}%</span>
                    </div>
                  </div>
                  <el-progress 
                    :percentage="item.percentage" 
                    :color="getCategoryColor(index)"
                    :stroke-width="8"
                    :show-text="false"
                  />
                  <div class="category-samples">
                    <span v-for="(sample, i) in item.sampleQuestions" :key="i" class="sample-tag">
                      {{ truncateText(sample, 20) }}
                    </span>
                  </div>
                </div>
              </div>
            </div>
          </div>
          <div v-else>
            <div v-if="topQuestions.length === 0" class="empty-state">
              <el-icon :size="48"><Document /></el-icon>
              <p>暂无数据</p>
            </div>
            <div v-else class="question-list">
              <div 
                v-for="(item, index) in topQuestions" 
                :key="index" 
                class="question-item"
              >
                <div class="question-rank" :class="{ top: index < 3 }">{{ index + 1 }}</div>
                <div class="question-content">{{ item.question }}</div>
                <div class="question-count">
                  <el-tag :type="index < 3 ? 'danger' : 'info'" size="small">
                    {{ item.count }}次
                  </el-tag>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
      
      <div class="card low-confidence-card">
        <div class="card-header">
          <div class="card-title-group">
            <h3 class="card-title">低置信度问题</h3>
            <span class="card-subtitle">需要关注优化的问答</span>
          </div>
          <div class="card-actions">
            <el-tooltip content="置信度低于 70% 的问题" placement="top">
              <el-icon class="help-icon"><QuestionFilled /></el-icon>
            </el-tooltip>
          </div>
        </div>
        <div class="card-body">
          <div v-if="lowConfidenceQuestions.length === 0" class="empty-state">
            <el-icon :size="48"><CircleCheck /></el-icon>
            <p>暂无低置信度问题</p>
          </div>
          <div v-else class="confidence-list">
            <div 
              v-for="(item, index) in lowConfidenceQuestions" 
              :key="index" 
              class="confidence-item"
            >
              <div class="confidence-question">{{ item.question }}</div>
              <div class="confidence-meta">
                <div class="confidence-bar">
                  <el-progress 
                    :percentage="item.avgConfidence" 
                    :color="getConfidenceColor(item.avgConfidence)"
                    :stroke-width="6"
                    :show-text="false"
                  />
                </div>
                <span class="confidence-value">{{ item.avgConfidence.toFixed(1) }}%</span>
                <el-tag type="warning" size="small">{{ item.count }}次</el-tag>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
    
    <div class="card wordcloud-card">
      <div class="card-header">
        <div class="card-title-group">
          <h3 class="card-title">热词云</h3>
          <span class="card-subtitle">用户咨询高频词汇分析</span>
        </div>
      </div>
      <div class="card-body">
        <div v-if="wordCloudData.length === 0" class="empty-state">
          <el-icon :size="48"><TrendCharts /></el-icon>
          <p>暂无数据</p>
        </div>
        <div v-else class="wordcloud-container">
          <span 
            v-for="(item, index) in wordCloudData" 
            :key="index"
            class="word-item"
            :style="getWordStyle(item, index)"
          >
            {{ item.word }}
          </span>
        </div>
      </div>
    </div>
    
    <div class="card distribution-card">
      <div class="card-header">
        <div class="card-title-group">
          <h3 class="card-title">咨询时段分布</h3>
          <span class="card-subtitle">24小时咨询量趋势分析</span>
        </div>
      </div>
      <div class="card-body">
        <div v-if="hourlyDistribution.length === 0" class="empty-state">
          <el-icon :size="48"><TrendCharts /></el-icon>
          <p>暂无数据</p>
        </div>
        <div v-else class="distribution-chart">
          <div class="chart-bars">
            <div 
              v-for="item in hourlyDistribution" 
              :key="item.hour" 
              class="chart-bar-item"
            >
              <div class="bar-wrapper">
                <div 
                  class="bar" 
                  :style="{ 
                    height: getBarHeight(item.count) + '%',
                    background: getBarGradient(item.hour)
                  }"
                >
                  <span class="bar-tooltip">{{ item.count }}</span>
                </div>
              </div>
              <span class="bar-label">{{ item.hour }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>
    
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
import { ref, reactive, onMounted, onUnmounted, computed } from 'vue'
import { dashboardApi } from '@/services/dashboard'
import { analyticsApi } from '@/services/analytics'
import { ElMessage } from 'element-plus'
import { 
  User, Document, ChatDotRound, TrendCharts, Service,
  Refresh, Top, Bottom, CircleCheck, QuestionFilled, Connection, CircleClose
} from '@element-plus/icons-vue'

const loading = ref(false)
const error = ref('')

const stats = reactive({
  userCount: 0,
  apiCallCount: 0,
  documentCount: 0,
  totalWordCount: 0,
  userCountTrend: null,
  apiCallCountTrend: null,
  documentCountTrend: null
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
const wordCloudData = ref([])
const categorizedQuestions = ref([])
const questionViewMode = ref('category')

const classificationLoading = ref(false)
const classificationStatus = ref('')
const classificationTaskId = ref('')
const classificationProgress = ref(0)
const classificationTotal = ref(0)
const classificationProcessed = ref(0)
const classificationFailed = ref(0)
const classificationElapsedTime = ref(0)
const classificationError = ref('')
const classificationStats = ref(null)
let classificationPollTimer = null

const categoryColors = [
  '#6366f1', '#8b5cf6', '#ec4899', '#f43f5e', 
  '#f59e0b', '#10b981', '#0ea5e9', '#06b6d4'
]

const getCategoryColor = (index) => {
  return categoryColors[index % categoryColors.length]
}

const truncateText = (text, maxLength) => {
  if (!text) return ''
  return text.length > maxLength ? text.substring(0, maxLength) + '...' : text
}

const statCards = computed(() => [
  {
    label: '用户数量',
    value: stats.userCount,
    icon: User,
    gradient: 'linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%)',
    trend: stats.userCountTrend
  },
  {
    label: 'API 调用次数',
    value: stats.apiCallCount,
    icon: Connection,
    gradient: 'linear-gradient(135deg, #ec4899 0%, #f43f5e 100%)',
    trend: stats.apiCallCountTrend
  },
  {
    label: '知识库文档',
    value: stats.documentCount,
    icon: Document,
    gradient: 'linear-gradient(135deg, #0ea5e9 0%, #06b6d4 100%)',
    trend: stats.documentCountTrend
  },
  {
    label: '总咨询量',
    value: overview.totalQueries,
    icon: ChatDotRound,
    gradient: 'linear-gradient(135deg, #10b981 0%, #34d399 100%)',
    trend: null
  },
  {
    label: '平均置信度',
    value: `${overview.avgConfidence}%`,
    icon: TrendCharts,
    gradient: 'linear-gradient(135deg, #f59e0b 0%, #fbbf24 100%)',
    trend: null
  },
  {
    label: '转人工率',
    value: `${formatRate(overview.humanTransferRate)}%`,
    icon: Service,
    gradient: 'linear-gradient(135deg, #8b5cf6 0%, #a78bfa 100%)',
    trend: null
  }
])

const formatRate = (rate) => {
  if (rate === null || rate === undefined) return '0.0'
  return Number(rate).toFixed(1)
}

const getConfidenceColor = (confidence) => {
  if (confidence < 50) return '#ef4444'
  if (confidence < 70) return '#f59e0b'
  return '#10b981'
}

const getBarHeight = (count) => {
  const maxCount = Math.max(...hourlyDistribution.value.map(h => h.count), 1)
  return (count / maxCount) * 100
}

const getBarGradient = (hour) => {
  if (hour >= 9 && hour <= 18) {
    return 'linear-gradient(180deg, #6366f1 0%, #8b5cf6 100%)'
  } else if (hour >= 6 && hour < 9) {
    return 'linear-gradient(180deg, #f59e0b 0%, #fbbf24 100%)'
  } else {
    return 'linear-gradient(180deg, #64748b 0%, #94a3b8 100%)'
  }
}

const wordColors = [
  '#6366f1', '#8b5cf6', '#ec4899', '#f43f5e', 
  '#f59e0b', '#10b981', '#0ea5e9', '#06b6d4',
  '#7c3aed', '#2563eb', '#db2777', '#ea580c'
]

const getWordStyle = (item, index) => {
  const maxCount = wordCloudData.value.length > 0 ? wordCloudData.value[0].count : 1
  const ratio = item.count / maxCount
  const minSize = 14
  const maxSize = 36
  const fontSize = minSize + (maxSize - minSize) * ratio
  
  return {
    fontSize: `${fontSize}px`,
    color: wordColors[index % wordColors.length],
    opacity: 0.6 + ratio * 0.4
  }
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

const loadCategorizedQuestions = async () => {
  try {
    const response = await analyticsApi.getCategorizedQuestions(20)
    if (response.success && response.data) {
      categorizedQuestions.value = response.data
      if (categorizedQuestions.value.length > 0) {
        classificationStatus.value = 'COMPLETED'
      }
    }
  } catch (err) {
    console.error('加载分类问题失败:', err)
  }
}

const startClassification = async () => {
  try {
    classificationLoading.value = true
    classificationStatus.value = 'PENDING'
    classificationProgress.value = 0
    classificationProcessed.value = 0
    classificationFailed.value = 0
    classificationElapsedTime.value = 0
    classificationError.value = ''
    classificationStats.value = null
    categorizedQuestions.value = []
    
    const response = await analyticsApi.startClassification(100)
    if (response.success) {
      classificationTaskId.value = response.taskId
      classificationStatus.value = 'RUNNING'
      startClassificationPoll()
      ElMessage.success('分类任务已启动')
    } else {
      classificationStatus.value = 'FAILED'
      classificationError.value = response.message || '启动失败'
    }
  } catch (err) {
    classificationStatus.value = 'FAILED'
    classificationError.value = err.message || '启动失败'
    ElMessage.error('启动分类任务失败')
  } finally {
    classificationLoading.value = false
  }
}

const startClassificationPoll = () => {
  if (classificationPollTimer) {
    clearInterval(classificationPollTimer)
  }
  
  classificationPollTimer = setInterval(async () => {
    try {
      const response = await analyticsApi.getClassificationStatus(classificationTaskId.value)
      if (response.success && response.data) {
        const data = response.data
        classificationStatus.value = data.status
        classificationProgress.value = data.progress || 0
        classificationTotal.value = data.total || 0
        classificationProcessed.value = data.processed || 0
        classificationFailed.value = data.failed || 0
        classificationElapsedTime.value = data.elapsedTime || 0
        
        if (data.status === 'COMPLETED') {
          clearInterval(classificationPollTimer)
          classificationPollTimer = null
          if (data.result) {
            categorizedQuestions.value = data.result
          }
          if (data.classificationStats) {
            classificationStats.value = data.classificationStats
          }
          ElMessage.success(`分类完成，共处理 ${data.processed} 条问题`)
        } else if (data.status === 'FAILED') {
          clearInterval(classificationPollTimer)
          classificationPollTimer = null
          classificationError.value = data.errorMessage || '分类失败'
        } else if (data.status === 'CANCELLED') {
          clearInterval(classificationPollTimer)
          classificationPollTimer = null
          ElMessage.info('任务已取消')
        }
      }
    } catch (err) {
      console.error('获取分类状态失败:', err)
    }
  }, 2000)
}

const cancelClassification = async () => {
  try {
    const response = await analyticsApi.cancelClassification(classificationTaskId.value)
    if (response.success) {
      if (classificationPollTimer) {
        clearInterval(classificationPollTimer)
        classificationPollTimer = null
      }
      classificationStatus.value = 'CANCELLED'
      ElMessage.info('任务已取消')
    }
  } catch (err) {
    ElMessage.error('取消任务失败')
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

const loadWordCloud = async () => {
  try {
    const response = await analyticsApi.getWordCloud(50)
    if (response.success && response.data) {
      wordCloudData.value = response.data
    }
  } catch (err) {
    console.error('加载词云数据失败:', err)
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
      loadCategorizedQuestions(),
      loadLowConfidenceQuestions(),
      loadHourlyDistribution(),
      loadWordCloud()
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
  if (classificationPollTimer) {
    clearInterval(classificationPollTimer)
    classificationPollTimer = null
  }
})
</script>

<style scoped>
@import url('https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&family=Plus+Jakarta+Sans:wght@500;600;700&display=swap');

.dashboard {
  padding: 0;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 32px;
}

.page-title {
  font-family: 'Plus Jakarta Sans', sans-serif;
  font-size: 28px;
  font-weight: 700;
  color: #1e293b;
  margin: 0 0 8px 0;
}

.page-subtitle {
  font-size: 15px;
  color: #64748b;
  margin: 0;
}

.refresh-btn {
  background: white;
  border: 1px solid #e2e8f0;
  color: #64748b;
  border-radius: 10px;
  font-weight: 500;
}

.refresh-btn:hover {
  background: #f8fafc;
  border-color: #cbd5e1;
  color: #6366f1;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 20px;
  margin-bottom: 24px;
}

.stat-card {
  background: white;
  border-radius: 16px;
  padding: 20px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);
  transition: all 0.3s ease;
}

.stat-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 12px 24px rgba(0, 0, 0, 0.1);
}

.stat-card-content {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 12px;
}

.stat-icon {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-size: 24px;
  flex-shrink: 0;
}

.stat-details {
  flex: 1;
  min-width: 0;
}

.stat-value {
  font-family: 'Plus Jakarta Sans', sans-serif;
  font-size: 24px;
  font-weight: 700;
  color: #1e293b;
  line-height: 1.2;
}

.stat-label {
  font-size: 13px;
  color: #64748b;
  margin-top: 4px;
}

.stat-trend {
  display: flex;
  align-items: center;
  gap: 6px;
}

.trend-badge {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  font-size: 12px;
  font-weight: 600;
  padding: 2px 6px;
  border-radius: 6px;
}

.trend-badge.up {
  background: #dcfce7;
  color: #16a34a;
}

.trend-badge.down {
  background: #fee2e2;
  color: #dc2626;
}

.trend-label {
  font-size: 12px;
  color: #94a3b8;
}

.content-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 24px;
  margin-bottom: 24px;
}

.card {
  background: white;
  border-radius: 16px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);
  overflow: hidden;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px 24px;
  border-bottom: 1px solid #f1f5f9;
}

.card-title-group {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.card-title {
  font-family: 'Plus Jakarta Sans', sans-serif;
  font-size: 16px;
  font-weight: 600;
  color: #1e293b;
  margin: 0;
}

.card-subtitle {
  font-size: 13px;
  color: #94a3b8;
}

.card-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.help-icon {
  cursor: help;
  color: #94a3b8;
  font-size: 18px;
}

.card-body {
  padding: 20px 24px;
}

.top-questions-card .card-body,
.low-confidence-card .card-body {
  max-height: 400px;
  overflow-y: auto;
}

.top-questions-card .card-body::-webkit-scrollbar,
.low-confidence-card .card-body::-webkit-scrollbar {
  width: 6px;
}

.top-questions-card .card-body::-webkit-scrollbar-track,
.low-confidence-card .card-body::-webkit-scrollbar-track {
  background: #f1f5f9;
  border-radius: 3px;
}

.top-questions-card .card-body::-webkit-scrollbar-thumb,
.low-confidence-card .card-body::-webkit-scrollbar-thumb {
  background: #cbd5e1;
  border-radius: 3px;
}

.top-questions-card .card-body::-webkit-scrollbar-thumb:hover,
.low-confidence-card .card-body::-webkit-scrollbar-thumb:hover {
  background: #94a3b8;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 48px 24px;
  color: #94a3b8;
}

.empty-state p {
  margin: 16px 0 0 0;
  font-size: 14px;
}

.classification-progress {
  padding: 24px;
  background: linear-gradient(135deg, #f0f9ff 0%, #e0f2fe 100%);
  border-radius: 12px;
  text-align: center;
}

.progress-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.progress-title {
  font-size: 16px;
  font-weight: 600;
  color: #1e293b;
}

.progress-stats {
  font-size: 14px;
  color: #6366f1;
  font-weight: 500;
}

.progress-info {
  display: flex;
  justify-content: center;
  gap: 24px;
  margin-top: 12px;
  font-size: 13px;
  color: #64748b;
}

.classification-error {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 32px 24px;
  color: #ef4444;
}

.classification-error p {
  margin: 12px 0 16px 0;
  font-size: 14px;
}

.classification-stats-summary {
  display: flex;
  justify-content: space-around;
  padding: 16px;
  background: linear-gradient(135deg, #f8fafc 0%, #f1f5f9 100%);
  border-radius: 12px;
  margin-bottom: 16px;
}

.classification-stats-summary .stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.classification-stats-summary .stat-label {
  font-size: 12px;
  color: #64748b;
}

.classification-stats-summary .stat-value {
  font-size: 14px;
  font-weight: 600;
  color: #1e293b;
}

.classification-stats-summary .stat-value.rule {
  color: #10b981;
}

.classification-stats-summary .stat-value.similarity {
  color: #f59e0b;
}

.classification-stats-summary .stat-value.ai {
  color: #6366f1;
}

.question-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.question-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  background: #f8fafc;
  border-radius: 10px;
  transition: all 0.2s ease;
}

.question-item:hover {
  background: #f1f5f9;
}

.question-rank {
  width: 28px;
  height: 28px;
  border-radius: 8px;
  background: #e2e8f0;
  color: #64748b;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  font-weight: 600;
  flex-shrink: 0;
}

.question-rank.top {
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%);
  color: white;
}

.question-content {
  flex: 1;
  font-size: 14px;
  color: #374151;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.question-count {
  flex-shrink: 0;
}

.category-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.category-item {
  padding: 16px;
  background: #f8fafc;
  border-radius: 12px;
  transition: all 0.2s ease;
}

.category-item:hover {
  background: #f1f5f9;
}

.category-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.category-name {
  font-size: 15px;
  font-weight: 600;
  color: #1e293b;
}

.category-stats {
  display: flex;
  gap: 12px;
  align-items: center;
}

.category-count {
  font-size: 14px;
  font-weight: 500;
  color: #64748b;
}

.category-percent {
  font-size: 14px;
  font-weight: 600;
  color: #6366f1;
}

.category-samples {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}

.sample-tag {
  font-size: 12px;
  color: #64748b;
  background: white;
  padding: 4px 10px;
  border-radius: 6px;
  border: 1px solid #e2e8f0;
}

.confidence-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.confidence-item {
  padding: 16px;
  background: #f8fafc;
  border-radius: 10px;
}

.confidence-question {
  font-size: 14px;
  color: #374151;
  margin-bottom: 12px;
  line-height: 1.5;
}

.confidence-meta {
  display: flex;
  align-items: center;
  gap: 12px;
}

.confidence-bar {
  flex: 1;
}

.confidence-value {
  font-size: 14px;
  font-weight: 600;
  color: #64748b;
  min-width: 50px;
  text-align: right;
}

.wordcloud-card {
  margin-bottom: 24px;
}

.wordcloud-container {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  align-items: center;
  gap: 12px;
  padding: 24px;
  min-height: 200px;
}

.word-item {
  display: inline-block;
  padding: 4px 12px;
  cursor: default;
  transition: all 0.2s ease;
  font-weight: 500;
}

.word-item:hover {
  transform: scale(1.1);
}

.distribution-card {
  margin-bottom: 24px;
}

.distribution-chart {
  padding: 16px 0;
}

.chart-bars {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  height: 200px;
  padding: 0 8px;
  gap: 4px;
}

.chart-bar-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  height: 100%;
}

.bar-wrapper {
  flex: 1;
  width: 100%;
  display: flex;
  align-items: flex-end;
  justify-content: center;
}

.bar {
  width: 100%;
  max-width: 32px;
  border-radius: 4px 4px 0 0;
  position: relative;
  cursor: pointer;
  transition: all 0.2s ease;
}

.bar:hover {
  filter: brightness(1.1);
}

.bar-tooltip {
  position: absolute;
  top: -28px;
  left: 50%;
  transform: translateX(-50%);
  background: #1e293b;
  color: white;
  font-size: 12px;
  font-weight: 500;
  padding: 4px 8px;
  border-radius: 4px;
  white-space: nowrap;
  opacity: 0;
  transition: opacity 0.2s ease;
}

.bar:hover .bar-tooltip {
  opacity: 1;
}

.bar-label {
  font-size: 11px;
  color: #94a3b8;
  margin-top: 8px;
}

.error-alert {
  position: fixed;
  bottom: 20px;
  right: 20px;
  max-width: 400px;
  z-index: 1000;
}

@media (max-width: 1400px) {
  .stats-grid {
    grid-template-columns: repeat(3, 1fr);
  }
}

@media (max-width: 1024px) {
  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .content-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 768px) {
  .page-header {
    flex-direction: column;
    gap: 16px;
  }
  
  .stats-grid {
    grid-template-columns: 1fr;
  }
  
  .chart-bars {
    height: 150px;
  }
}
</style>
