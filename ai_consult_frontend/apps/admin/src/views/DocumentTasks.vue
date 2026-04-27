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
            <el-option label="处理中" value="processing" />
            <el-option label="转换中" value="converting" />
            <el-option label="保存原始文件" value="saving_raw" />
            <el-option label="生成大纲" value="generating_outline" />
            <el-option label="保存大纲" value="saving_outline" />
            <el-option label="清洗内容" value="cleaning_content" />
            <el-option label="保存清洗结果" value="saving_cleaned" />
            <el-option label="上传到Dify" value="uploading_to_dify" />
            <el-option label="Dify已上传" value="dify_uploaded" />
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
            <el-tag :type="getFileTypeTag(row.fileType)">{{ row.fileType ? row.fileType.toUpperCase() : '-' }}</el-tag>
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
            <el-progress :percentage="row.progress || 0" :status="getProgressStatus(row.status)" />
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="180">
          <template #default="{ row }">
            {{ formatDate(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="320" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="viewTaskDetail(row)" :disabled="isProcessing(row)">详情</el-button>
            <el-button v-if="row.status === 'pending'" type="success" @click="startProcessing(row)" :loading="processingTaskId === row.taskId">开始处理</el-button>
            <el-button v-if="row.status === 'failed'" type="warning" @click="retryTask(row)" :loading="processingTaskId === row.taskId">重试</el-button>
            <el-button v-if="row.status === 'completed'" type="primary" @click="uploadToDify(row)" :loading="uploadingTaskId === row.taskId">上传Dify</el-button>
            <el-button v-if="row.status === 'dify_uploaded'" type="warning" @click="reuploadToDify(row)" :loading="uploadingTaskId === row.taskId">重新上传</el-button>
            <el-button link type="primary" @click="refreshTask(row.taskId)">刷新</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 任务详情对话框 -->
    <el-dialog v-model="showTaskDetail" title="任务详情" width="80%" @closed="clearContent">
      <el-tabs v-if="currentTask" v-model="activeTab">
        <el-tab-pane label="基本信息" name="info">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="任务ID" :span="2">{{ currentTask.taskId }}</el-descriptions-item>
            <el-descriptions-item label="文件名">{{ currentTask.fileName }}</el-descriptions-item>
            <el-descriptions-item label="文件大小">{{ formatFileSize(currentTask.fileSize) }}</el-descriptions-item>
            <el-descriptions-item label="文件类型">{{ currentTask.fileType ? currentTask.fileType.toUpperCase() : '-' }}</el-descriptions-item>
            <el-descriptions-item label="状态">
              <el-tag :type="getStatusTag(currentTask.status)">{{ getStatusText(currentTask.status) }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="进度" :span="2">
              <el-progress :percentage="currentTask.progress || 0" :status="getProgressStatus(currentTask.status)" />
            </el-descriptions-item>
            <el-descriptions-item label="创建时间">{{ formatDate(currentTask.createdAt) }}</el-descriptions-item>
            <el-descriptions-item label="更新时间">{{ formatDate(currentTask.updatedAt) }}</el-descriptions-item>
            <el-descriptions-item v-if="currentTask.errorMessage" label="错误信息" :span="2">
              <el-alert type="error" :message="currentTask.errorMessage" show-icon :closable="false" />
            </el-descriptions-item>
          </el-descriptions>
        </el-tab-pane>
        <el-tab-pane label="原始文件" name="original">
          <div class="original-file-container">
            <div class="download-btn">
              <el-button type="primary" @click="downloadOriginalFile">
                <el-icon><Download /></el-icon>
                下载原始文件
              </el-button>
            </div>
            <div v-if="currentTask && isPdfFile(currentTask.fileType) && pdfBlobUrl" class="pdf-viewer">
              <iframe :src="pdfBlobUrl" width="100%" height="600px" />
            </div>
            <div v-else-if="currentTask && isTextFile(currentTask.fileType)" class="text-viewer">
              <pre class="content-pre">{{ originalTextContent }}</pre>
            </div>
            <el-empty v-else-if="currentTask && isPdfFile(currentTask.fileType)" description="PDF加载中..." />
            <el-empty v-else description="原始文件无法直接预览，请点击下载按钮下载查看" />
          </div>
        </el-tab-pane>
        <el-tab-pane label="转换后内容" name="raw">
          <div v-loading="loadingContent">
            <pre v-if="rawMarkdown" class="content-pre">{{ rawMarkdown }}</pre>
            <el-empty v-else description="暂无原始内容或内容未加载" />
          </div>
        </el-tab-pane>
        <el-tab-pane label="清洗后内容" name="cleaned">
          <div v-loading="loadingContent">
            <div v-if="cleanedContent" class="content-json">
              <pre>{{ cleanedContent }}</pre>
            </div>
            <el-empty v-else description="暂无清洗后内容，请先完成处理" />
          </div>
        </el-tab-pane>
      </el-tabs>
      <template #footer>
        <el-button @click="showTaskDetail = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Download, Refresh } from '@element-plus/icons-vue'
import { documentProcessApi } from '../services/documentProcess'

const searchForm = reactive({
  status: ''
})

const tasks = ref([])
const loading = ref(false)
const showTaskDetail = ref(false)
const currentTask = ref(null)
const activeTab = ref('info')
const rawMarkdown = ref('')
const cleanedContent = ref('')
const originalTextContent = ref('')
const pdfBlobUrl = ref('')
const loadingContent = ref(false)
const processingTaskId = ref(null)
const uploadingTaskId = ref(null)
const baseUrl = ref(window.location.origin)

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

const startProcessing = async (task) => {
  processingTaskId.value = task.taskId
  try {
    const result = await documentProcessApi.startProcessing(task.taskId)
    if (result && result.code === 200) {
      ElMessage.success('处理已开始')
      await refreshTask(task.taskId)
    } else {
      ElMessage.error(result?.message || '启动处理失败')
    }
  } catch (error) {
    console.error('启动处理失败:', error)
    ElMessage.error(error.response?.data?.message || '启动处理失败')
  } finally {
    processingTaskId.value = null
  }
}

const retryTask = async (task) => {
  processingTaskId.value = task.taskId
  try {
    const result = await documentProcessApi.startProcessing(task.taskId)
    if (result && result.code === 200) {
      ElMessage.success('重试已开始')
      await refreshTask(task.taskId)
    } else {
      ElMessage.error(result?.message || '重试失败')
    }
  } catch (error) {
    console.error('重试失败:', error)
    ElMessage.error(error.response?.data?.message || '重试失败')
  } finally {
    processingTaskId.value = null
  }
}

const uploadToDify = async (task) => {
  uploadingTaskId.value = task.taskId
  try {
    const result = await documentProcessApi.uploadToDify(task.taskId)
    if (result && result.code === 200) {
      ElMessage.success('上传到Dify已开始')
      await refreshTask(task.taskId)
    } else {
      ElMessage.error(result?.message || '上传Dify失败')
    }
  } catch (error) {
    console.error('上传Dify失败:', error)
    ElMessage.error(error.response?.data?.message || '上传Dify失败')
  } finally {
    uploadingTaskId.value = null
  }
}

const reuploadToDify = async (task) => {
  uploadingTaskId.value = task.taskId
  try {
    const result = await documentProcessApi.uploadToDify(task.taskId)
    if (result && result.code === 200) {
      ElMessage.success('重新上传已开始')
      await refreshTask(task.taskId)
    } else {
      ElMessage.error(result?.message || '重新上传失败')
    }
  } catch (error) {
    console.error('重新上传失败:', error)
    ElMessage.error(error.response?.data?.message || '重新上传失败')
  } finally {
    uploadingTaskId.value = null
  }
}

const viewTaskDetail = async (task) => {
  currentTask.value = task
  showTaskDetail.value = true
  activeTab.value = 'info'
  originalTextContent.value = ''
  pdfBlobUrl.value = ''

  if (task.status === 'completed' || task.status === 'dify_uploaded' || task.status === 'failed') {
    await loadTaskContent(task.taskId)
  } else {
    rawMarkdown.value = ''
    cleanedContent.value = ''
  }

  if (isPdfFile(task.fileType)) {
    await loadPdfBlobUrl(task.taskId)
  }
}

const loadTaskContent = async (taskId) => {
  loadingContent.value = true
  try {
    const result = await documentProcessApi.getTaskContent(taskId)
    if (result && result.code === 200 && result.data) {
      rawMarkdown.value = result.data.rawMarkdown || ''
      cleanedContent.value = result.data.cleanedContent || ''
      if (result.data.filePath && isTextFile(result.data.fileType)) {
        originalTextContent.value = await loadOriginalTextContent(taskId)
      }
    }
  } catch (error) {
    console.error('加载任务内容失败:', error)
  } finally {
    loadingContent.value = false
  }
}

const loadPdfBlobUrl = async (taskId) => {
  try {
    const response = await documentProcessApi.downloadOriginalFile(taskId)
    if (pdfBlobUrl.value) {
      window.URL.revokeObjectURL(pdfBlobUrl.value)
    }
    pdfBlobUrl.value = window.URL.createObjectURL(response.data)
  } catch (error) {
    console.error('加载PDF预览失败:', error)
    pdfBlobUrl.value = ''
  }
}

const loadOriginalTextContent = async (taskId) => {
  try {
    const response = await documentProcessApi.downloadOriginalFile(taskId)
    const text = await response.data.text()
    return text
  } catch (error) {
    console.error('加载原始文件内容失败:', error)
    return ''
  }
}

const downloadOriginalFile = async () => {
  if (!currentTask.value) return
  try {
    const response = await documentProcessApi.downloadOriginalFile(currentTask.value.taskId)
    const url = window.URL.createObjectURL(new Blob([response.data]))
    const link = document.createElement('a')
    link.href = url
    link.setAttribute('download', currentTask.value.fileName)
    document.body.appendChild(link)
    link.click()
    link.remove()
    window.URL.revokeObjectURL(url)
    ElMessage.success('文件下载成功')
  } catch (error) {
    console.error('下载文件失败:', error)
    ElMessage.error('下载文件失败')
  }
}

const getOriginalFileUrl = () => {
  if (!currentTask.value || !currentTask.value.filePath) return ''
  return `/api/v1/document-process/tasks/${currentTask.value.taskId}/download`
}

const getPdfViewerUrl = () => {
  return getOriginalFileUrl()
}

const isPdfFile = (fileType) => {
  if (!fileType) return false
  return ['pdf'].includes(fileType.toLowerCase())
}

const isTextFile = (fileType) => {
  if (!fileType) return false
  return ['txt', 'md', 'json', 'xml', 'csv'].includes(fileType.toLowerCase())
}

const clearContent = () => {
  if (pdfBlobUrl.value) {
    window.URL.revokeObjectURL(pdfBlobUrl.value)
    pdfBlobUrl.value = ''
  }
  rawMarkdown.value = ''
  cleanedContent.value = ''
  originalTextContent.value = ''
  currentTask.value = null
}

const isProcessing = (task) => {
  const processingStatuses = ['processing', 'converting', 'saving_raw', 'generating_outline', 'saving_outline', 'cleaning_content', 'saving_cleaned', 'uploading_to_dify']
  return processingStatuses.includes(task.status)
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
    'processing': 'warning',
    'converting': 'warning',
    'saving_raw': 'warning',
    'generating_outline': 'warning',
    'saving_outline': 'warning',
    'cleaning_content': 'warning',
    'saving_cleaned': 'warning',
    'uploading_to_dify': 'warning',
    'dify_uploaded': 'success',
    'completed': 'success',
    'failed': 'danger'
  }
  return statusMap[status] || 'info'
}

const getStatusText = (status) => {
  const statusMap = {
    'pending': '待处理',
    'processing': '处理中',
    'converting': '转换中',
    'saving_raw': '保存原始文件',
    'generating_outline': '生成大纲',
    'saving_outline': '保存大纲',
    'cleaning_content': '清洗内容',
    'saving_cleaned': '保存清洗结果',
    'uploading_to_dify': '上传到Dify',
    'dify_uploaded': 'Dify已上传',
    'completed': '完成',
    'failed': '失败'
  }
  return statusMap[status] || status
}

const getProgressStatus = (status) => {
  if (status === 'completed' || status === 'dify_uploaded') {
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

const formatDate = (dateStr) => {
  if (!dateStr) return '-'
  const date = new Date(dateStr)
  return date.toLocaleString('zh-CN')
}

onMounted(() => {
  loadTasks()
  refreshInterval = setInterval(() => {
    const hasProcessingTasks = tasks.value.some(task =>
      !['completed', 'failed', 'pending', 'dify_uploaded'].includes(task.status)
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

.content-pre {
  background-color: #f5f7fa;
  padding: 15px;
  border-radius: 4px;
  max-height: 500px;
  overflow: auto;
  white-space: pre-wrap;
  word-wrap: break-word;
  font-size: 13px;
  line-height: 1.6;
}

.content-json {
  background-color: #f5f7fa;
  padding: 15px;
  border-radius: 4px;
  max-height: 500px;
  overflow: auto;
}

.content-json pre {
  margin: 0;
  white-space: pre-wrap;
  word-wrap: break-word;
  font-size: 13px;
  line-height: 1.6;
}

.original-file-container {
  padding: 10px 0;
}

.download-btn {
  margin-bottom: 15px;
}

.pdf-viewer {
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  overflow: hidden;
}

.text-viewer {
  background-color: #f5f7fa;
  padding: 15px;
  border-radius: 4px;
  max-height: 600px;
  overflow: auto;
}
</style>
