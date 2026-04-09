<template>
  <div class="knowledge">
    <div class="page-header">
      <h2>知识库管理</h2>
      <div>
        <el-button @click="goToTasks">
          <el-icon><List /></el-icon>
          查看处理任务
        </el-button>
        <el-button type="primary" @click="showUploadDialog = true">
          <el-icon><Upload /></el-icon>
          上传文档
        </el-button>
      </div>
    </div>
    
    <!-- 搜索栏 -->
    <el-card class="search-card">
      <el-form :inline="true">
        <el-form-item label="关键词">
          <el-input v-model="searchForm.keyword" placeholder="搜索文档标题或内容" clearable />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="searchForm.status" placeholder="全部状态" clearable>
            <el-option label="待处理" value="pending" />
            <el-option label="处理中" value="processing" />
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
    
    <!-- 文档列表 -->
    <el-card class="table-card">
      <el-table :data="documents" v-loading="loading" style="width: 100%">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="title" label="标题" min-width="200" />
        <el-table-column prop="fileType" label="类型" width="100">
          <template #default="{ row }">
            <el-tag :type="getFileTypeTag(row.fileType)">{{ row.fileType }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="wordCount" label="字数" width="100" />
        <el-table-column prop="chunkCount" label="切片数" width="100" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="getStatusTag(row.status)">{{ getStatusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="180" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleView(row)">查看</el-button>
            <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <!-- 分页 -->
      <el-pagination
        v-model:current-page="pagination.page"
        v-model:page-size="pagination.size"
        :total="pagination.total"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleSizeChange"
        @current-change="handlePageChange"
        class="pagination"
      />
    </el-card>
    
    <!-- 上传对话框 -->
    <el-dialog v-model="showUploadDialog" title="上传文档" width="500px">
      <el-upload
        drag
        :auto-upload="false"
        :on-change="handleFileChange"
        :on-remove="handleFileRemove"
        :limit="1"
      >
        <el-icon class="el-icon--upload"><upload-filled /></el-icon>
        <div class="el-upload__text">
          将文件拖到此处，或<em>点击上传</em>
        </div>
        <template #tip>
          <div class="el-upload__tip">
            支持 PDF、DOCX、TXT、Markdown 格式
          </div>
        </template>
      </el-upload>
      <template #footer>
        <el-button @click="showUploadDialog = false">取消</el-button>
        <el-button type="primary" :loading="uploading" @click="handleUpload">上传</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useRouter } from 'vue-router'
import { documentProcessApi } from '../services/documentProcess'

const router = useRouter()

// 搜索表单
const searchForm = reactive({
  keyword: '',
  status: ''
})

// 文档列表
const documents = ref([
  {
    id: 1,
    title: '产品手册.pdf',
    fileType: 'PDF',
    wordCount: 15000,
    chunkCount: 45,
    status: 'completed',
    createdAt: '2026-04-03 10:30:00'
  },
  {
    id: 2,
    title: '常见问题.docx',
    fileType: 'DOCX',
    wordCount: 8000,
    chunkCount: 20,
    status: 'processing',
    createdAt: '2026-04-03 11:15:00'
  },
  {
    id: 3,
    title: '技术文档.txt',
    fileType: 'TXT',
    wordCount: 5000,
    chunkCount: 12,
    status: 'pending',
    createdAt: '2026-04-03 12:00:00'
  }
])

// 分页
const pagination = reactive({
  page: 1,
  size: 10,
  total: 3
})

// 状态
const loading = ref(false)
const showUploadDialog = ref(false)
const selectedFile = ref(null)

// 获取文件类型标签颜色
const getFileTypeTag = (type) => {
  const typeMap = {
    'PDF': 'danger',
    'DOCX': 'primary',
    'TXT': 'success',
    'MD': 'info'
  }
  return typeMap[type] || 'info'
}

// 获取状态标签颜色
const getStatusTag = (status) => {
  const statusMap = {
    'pending': 'info',
    'processing': 'warning',
    'completed': 'success',
    'failed': 'danger'
  }
  return statusMap[status] || 'info'
}

// 获取状态文本
const getStatusText = (status) => {
  const statusMap = {
    'pending': '待处理',
    'processing': '处理中',
    'completed': '完成',
    'failed': '失败'
  }
  return statusMap[status] || status
}

// 搜索
const handleSearch = () => {
  ElMessage.info('搜索功能待开发')
}

// 重置
const handleReset = () => {
  searchForm.keyword = ''
  searchForm.status = ''
}

// 查看
const handleView = (row) => {
  ElMessage.info(`查看文档：${row.title}`)
}

// 编辑
const handleEdit = (row) => {
  ElMessage.info(`编辑文档：${row.title}`)
}

// 删除
const handleDelete = (row) => {
  ElMessageBox.confirm(`确认删除文档"${row.title}"吗？`, '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    ElMessage.success('删除成功')
  })
}

// 文件选择
const handleFileChange = (file) => {
  selectedFile.value = file
}

// 文件移除
const handleFileRemove = () => {
  selectedFile.value = null
}

// 上传
const uploading = ref(false)
const handleUpload = async () => {
  if (!selectedFile.value) {
    ElMessage.warning('请选择文件')
    return
  }
  
  uploading.value = true
  try {
    const result = await documentProcessApi.uploadAndProcessDocument(selectedFile.value.raw)
    if (result && result.code === 200) {
      ElMessage.success('文档上传成功，正在处理中...')
      showUploadDialog.value = false
      selectedFile.value = null
    } else {
      ElMessage.error(result?.message || '上传失败')
    }
  } catch (error) {
    console.error('上传失败:', error)
    ElMessage.error(error.response?.data?.message || '上传失败')
  } finally {
    uploading.value = false
  }
}

// 分页
const handleSizeChange = () => {
  ElMessage.info('分页大小改变')
}

const handlePageChange = () => {
  ElMessage.info('页码改变')
}

const goToTasks = () => {
  router.push('/document-tasks')
}
</script>

<style scoped>
.knowledge {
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

.pagination {
  margin-top: 20px;
  justify-content: flex-end;
}

.el-icon--upload {
  font-size: 67px;
  color: #8c939d;
  margin: 40px 0 16px;
}
</style>
