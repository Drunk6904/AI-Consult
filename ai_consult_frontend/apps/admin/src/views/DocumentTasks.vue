<template>
  <div class="document-tasks">
    <div class="page-header">
      <h2>文档处理任务</h2>
      <el-button type="primary" @click="refreshTasks">
        <el-icon><Refresh /></el-icon>
        刷新
      </el-button>
    </div>
    
    <!-- 搜索栏 -->
    <el-card class="search-card">
      <el-form :inline="true">
        <el-form-item label="状态">
          <el-select v-model="searchForm.status" placeholder="全部状态" clearable @change="handleSearch">
            <el-option label="待处理" value="pending" />
            <el-option label="转换中" value="converting" />
            <el-option label="保存原始文件" value="saving_raw" />
            <el-option label="生成大纲" value="generating_outline" />
            <el-option label="保存大纲" value="saving_outline" />
            <el-option label="清洗内容" value="cleaning_content" />
            <el-option label="保存清洗结果" value="saving_cleaned" />
            <el-option label="上传到Dify" value="uploading_to_dify" />
            <el-option label="完成" value="completed" />
            <el-option label="失败" value="failed" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
    
    <!-- 任务列表 -->
    <el-card class="table-card">
      <el-table :data="tasks" v-loading="loading" style="width: 100%">
        <el-table-column prop="taskId" label="任务ID" width="280" show-overflow-tooltip />
        <el-table-column prop="fileName" label="文件名" min-width="200" show-overflow-tooltip />
        <el-table-column prop="fileType" label="类型" width="100">
          <template #default="{ row }">
            <el-tag :type="getFileTypeTag(row.fileType)">{{ row.fileType.toUpperCase() }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="fileSize" label="大小" width="120">
          <template #default="{ row }">
            {{ formatFileSize(row.fileSize) }}
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="140">
          <template #default="{ row }">
            <el-tag :type="getStatusTag(row.status)">{{ getStatusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="progress" label="进度" width="180">
          <template #default="{ row }">
            <el-progress :percentage="row.progress" :status="getProgressStatus(row.status)" />
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="180" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="viewTaskDetail(row)">详情</el-button>
            <el-button link type="primary" @click="refreshTask(row.taskId)">刷新</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
    
    <!-- 任务详情对话框 -->
    <el-dialog v-model="showTaskDetail" title="任务详情" width="60%">
      <el-descriptions v-if="currentTask" :column="1" border>
        <el-descriptions-item label="任务ID">{{ currentTask.taskId }}</el-descriptions-item>
        <el-descriptions-item label="文件名">{{ currentTask.fileName }}</el-descriptions-item>
        <el-descriptions-item label="文件路径">{{ currentTask.filePath }}</el-descriptions-item>
        <el-descriptions-item label="文件类型">{{ currentTask.fileType.toUpperCase() }}</el-descriptions-item>
        <el-descriptions-item label="文件大小">{{ formatFileSize(currentTask.fileSize) }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="getStatusTag(currentTask.status)">{{ getStatusText(currentTask.status) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="进度">
          <el-progress :percentage="currentTask.progress" :status="getProgressStatus(currentTask.status)" />
        </el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ currentTask.createdAt }}</el-descriptions-item>
        <el-descriptions-item label="更新时间">{{ currentTask.updatedAt }}</el-descriptions-item>
        <el-descriptions-item v-if="currentTask.errorMessage" label="错误信息">
          <el-alert type="error" :message="currentTask.errorMessage" show-icon />
        </el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="showTaskDetail = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import { documentProcessApi } from '../services/documentProcess'

const searchForm = reactive({
  status: ''
})

const tasks = ref([])
const loading = ref(false)
const showTaskDetail = ref(false)
const currentTask = ref(null)

let refreshInterval = null

const loadTasks = async (status) => {
  loading.value = true
  try {
    const result = await documentProcessApi.getTasks(status)
    if (result && result.code === 200 && result.data) {
      tasks.value = result.data
    }
  } catch (error) {
    console.error('加载任务失败:', error)
    ElMessage.error('加载任务失败')
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  loadTasks(searchForm.status)
}

const handleReset = () => {
  searchForm.status = ''
  loadTasks()
}

const refreshTasks = () => {
  loadTasks(searchForm.status)
}

const refreshTask = async (taskId) => {
  try {
    const result = await documentProcessApi.getTaskStatus(taskId)
    if (result && result.code === 200 && result.data) {
      const index = tasks.value.findIndex(task => task.taskId === taskId)
      if (index !== -1) {
        tasks.value[index] = result.data
      }
      ElMessage.success('任务状态已刷新')
    }
  } catch (error) {
    console.error('刷新任务失败:', error)
    ElMessage.error('刷新任务失败')
  }
}

const viewTaskDetail = (task) => {
  currentTask.value = task
  showTaskDetail.value = true
}

const getFileTypeTag = (type) => {
  const typeMap = {
    'pdf': 'danger',
    'doc': 'primary',
    'docx': 'primary',
    'txt': 'success',
    'md': 'info'
  }
  return typeMap[type] || 'info'
}

const getStatusTag = (status) => {
  const statusMap = {
    'pending': 'info',
    'converting': 'warning',
    'saving_raw': 'warning',
    'generating_outline': 'warning',
    'saving_outline': 'warning',
    'cleaning_content': 'warning',
    'saving_cleaned': 'warning',
    'uploading_to_dify': 'warning',
    'completed': 'success',
    'failed': 'danger'
  }
  return statusMap[status] || 'info'
}

const getStatusText = (status) => {
  const statusMap = {
    'pending': '待处理',
    'converting': '转换中',
    'saving_raw': '保存原始文件',
    'generating_outline': '生成大纲',
    'saving_outline': '保存大纲',
    'cleaning_content': '清洗内容',
    'saving_cleaned': '保存清洗结果',
    'uploading_to_dify': '上传到Dify',
    'completed': '完成',
    'failed': '失败'
  }
  return statusMap[status] || status
}

const getProgressStatus = (status) => {
  if (status === 'completed') {
    return 'success'
  } else if (status === 'failed') {
    return 'exception'
  }
  return undefined
}

const formatFileSize = (bytes) => {
  if (bytes === null || bytes === undefined) return '-'
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(2) + ' KB'
  return (bytes / (1024 * 1024)).toFixed(2) + ' MB'
}

onMounted(() => {
  loadTasks()
  refreshInterval = setInterval(() => {
    const hasProcessingTasks = tasks.value.some(task => 
      !['completed', 'failed'].includes(task.status)
    )
    if (hasProcessingTasks) {
      loadTasks(searchForm.status)
    }
  }, 5000)
})

onUnmounted(() => {
  if (refreshInterval) {
    clearInterval(refreshInterval)
  }
})
</script>

<style scoped>
.document-tasks {
  padding: 20px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.page-header h2 {
  margin: 0;
}

.search-card {
  margin-bottom: 20px;
}

.table-card {
  margin-bottom: 20px;
}
</style>
