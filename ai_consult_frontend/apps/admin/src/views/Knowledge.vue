<template>
  <div class="knowledge">
    <div class="page-header">
      <h2>知识库管理</h2>
      <el-button type="primary" @click="showUploadDialog = true">
        <el-icon><Upload /></el-icon>
        上传文档
      </el-button>
    </div>
    
    <!-- 知识库 Tab -->
    <el-tabs v-model="activeKnowledgeBase" @tab-change="loadDocuments" class="knowledge-tabs">
      <el-tab-pane label="公开知识库" name="public" />
      <el-tab-pane label="私有知识库" name="private" />
    </el-tabs>

    <!-- 搜索栏 -->
    <el-card class="search-card">
      <el-form :inline="true">
        <el-form-item label="关键词">
          <el-input 
            v-model="searchForm.keyword" 
            placeholder="搜索文档标题" 
            clearable 
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">
            <el-icon><Search /></el-icon>
            查询
          </el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
    
    <!-- 文档列表 -->
    <el-card class="table-card">
      <div class="table-toolbar">
        <span class="toolbar-info">共 {{ documents.length }} 个文档</span>
        <el-button 
          type="danger" 
          :disabled="selectedDocuments.length === 0"
          @click="handleBatchDelete"
        >
          <el-icon><Delete /></el-icon>
          批量删除 ({{ selectedDocuments.length }})
        </el-button>
      </div>

      <el-table 
        :data="filteredDocuments" 
        v-loading="loading" 
        style="width: 100%"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="55" />
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="title" label="文档名称" min-width="250" show-overflow-tooltip />
        <el-table-column prop="word_count" label="字数" width="100" />
        <el-table-column prop="created_at" label="创建时间" width="180">
          <template #default="{ row }">
            {{ formatDate(row.created_at) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button link type="danger" @click="handleDelete(row)">
              <el-icon><Delete /></el-icon>
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <!-- 分页 -->
      <el-pagination
        v-model:current-page="pagination.page"
        v-model:page-size="pagination.size"
        :total="filteredDocuments.length"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleSizeChange"
        @current-change="handlePageChange"
        class="pagination"
      />
    </el-card>

    <!-- 上传对话框 -->
    <el-dialog v-model="showUploadDialog" title="上传文档" width="600px">
      <el-upload
        drag
        :auto-upload="false"
        :on-change="handleFileChange"
        :on-remove="handleFileRemove"
        :limit="1"
        accept=".pdf,.doc,.docx,.txt,.md"
      >
        <el-icon class="el-icon--upload"><upload-filled /></el-icon>
        <div class="el-upload__text">
          将文件拖到此处，或<em>点击上传</em>
        </div>
        <template #tip>
          <div class="el-upload__tip">
            支持 PDF、DOC、DOCX、TXT、Markdown 格式，文件大小不超过 100MB
          </div>
        </template>
      </el-upload>

      <el-divider />
      
      <div class="knowledge-base-selector">
        <p class="selector-label">选择目标知识库：</p>
        <el-checkbox-group v-model="selectedKnowledgeBases">
          <el-checkbox label="public">公开知识库</el-checkbox>
          <el-checkbox label="private">私有知识库</el-checkbox>
        </el-checkbox-group>
      </div>

      <template #footer>
        <el-button @click="showUploadDialog = false">取消</el-button>
        <el-button 
          type="primary" 
          :loading="uploading" 
          :disabled="!selectedFile || selectedKnowledgeBases.length === 0"
          @click="handleUpload"
        >
          上传
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Upload, UploadFilled, Delete, Search } from '@element-plus/icons-vue'
import { knowledgeApi } from '../services/knowledge'

// 知识库 Tab
const activeKnowledgeBase = ref('public')

// 搜索表单
const searchForm = reactive({
  keyword: ''
})

// 文档列表
const documents = ref([])
const loading = ref(false)

// 分页
const pagination = reactive({
  page: 1,
  size: 10
})

// 上传状态
const showUploadDialog = ref(false)
const selectedFile = ref(null)
const uploading = ref(false)
const selectedKnowledgeBases = ref(['public'])

// 批量选择
const selectedDocuments = ref([])

// 过滤后的文档列表
const filteredDocuments = computed(() => {
  let result = documents.value
  
  // 按关键词过滤
  if (searchForm.keyword) {
    const keyword = searchForm.keyword.toLowerCase()
    result = result.filter(doc => 
      doc.title && doc.title.toLowerCase().includes(keyword)
    )
  }
  
  return result
})

// 加载文档列表
const loadDocuments = async () => {
  loading.value = true
  try {
    const isPublic = activeKnowledgeBase.value === 'public'
    const result = await knowledgeApi.getDocuments(isPublic)
    
    if (result.success && result.data) {
      // Dify API 返回的数据结构
      const data = result.data
      documents.value = data.data?.documents || data.documents || []
    } else {
      documents.value = []
      ElMessage.warning(result.message || '加载文档列表失败')
    }
  } catch (error) {
    console.error('加载文档列表失败:', error)
    documents.value = []
    ElMessage.error('加载文档列表失败')
  } finally {
    loading.value = false
  }
}

// 搜索
const handleSearch = () => {
  // 搜索通过 computed 自动处理
}

// 重置
const handleReset = () => {
  searchForm.keyword = ''
}

// 分页
const handleSizeChange = () => {
  // 分页大小改变
}

const handlePageChange = () => {
  // 页码改变
}

// 文件选择
const handleFileChange = (file) => {
  selectedFile.value = file
}

// 文件移除
const handleFileRemove = () => {
  selectedFile.value = null
}

// 上传文档
const handleUpload = async () => {
  if (!selectedFile.value) {
    ElMessage.warning('请选择文件')
    return
  }

  if (selectedKnowledgeBases.value.length === 0) {
    ElMessage.warning('请至少选择一个知识库')
    return
  }

  uploading.value = true
  try {
    const uploadPromises = selectedKnowledgeBases.value.map(async (kb) => {
      const isPublic = kb === 'public'
      const result = await knowledgeApi.uploadDocument(selectedFile.value.raw, isPublic)
      return { kb, result }
    })

    const results = await Promise.all(uploadPromises)
    const successCount = results.filter(r => r.result.success).length
    const failCount = results.length - successCount

    if (successCount > 0) {
      ElMessage.success(`成功上传到 ${successCount} 个知识库`)
      if (failCount > 0) {
        ElMessage.warning(`${failCount} 个知识库上传失败`)
      }
      showUploadDialog.value = false
      selectedFile.value = null
      selectedKnowledgeBases.value = ['public']
      await loadDocuments()
    } else {
      ElMessage.error('上传失败')
    }
  } catch (error) {
    console.error('上传失败:', error)
    ElMessage.error(error.response?.data?.message || '上传失败')
  } finally {
    uploading.value = false
  }
}

// 删除文档
const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确认删除文档"${row.title}"吗？此操作将同时删除本地文件和知识库文档。`,
      '提示',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    const isPublic = activeKnowledgeBase.value === 'public'
    const result = await knowledgeApi.deleteDocument(row.id, isPublic)

    if (result.success) {
      ElMessage.success('删除成功')
      await loadDocuments()
    } else {
      ElMessage.error(result.message || '删除失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除失败:', error)
      ElMessage.error('删除失败')
    }
  }
}

// 批量选择
const handleSelectionChange = (selection) => {
  selectedDocuments.value = selection
}

// 批量删除
const handleBatchDelete = async () => {
  if (selectedDocuments.value.length === 0) {
    ElMessage.warning('请选择要删除的文档')
    return
  }

  try {
    await ElMessageBox.confirm(
      `确认删除选中的 ${selectedDocuments.value.length} 个文档吗？`,
      '提示',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    const isPublic = activeKnowledgeBase.value === 'public'
    const documentIds = selectedDocuments.value.map(doc => doc.id)
    
    const result = await knowledgeApi.batchDeleteDocuments(documentIds, isPublic)

    if (result.success) {
      ElMessage.success(`成功删除 ${result.deletedIds?.length || 0} 个文档`)
      if (result.failedIds?.length > 0) {
        ElMessage.warning(`${result.failedIds.length} 个文档删除失败`)
      }
      selectedDocuments.value = []
      await loadDocuments()
    } else {
      ElMessage.error(result.message || '批量删除失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('批量删除失败:', error)
      ElMessage.error('批量删除失败')
    }
  }
}

// 格式化日期
const formatDate = (dateStr) => {
  if (!dateStr) return '-'
  const date = new Date(dateStr)
  return date.toLocaleString('zh-CN')
}

// 生命周期
onMounted(() => {
  loadDocuments()
})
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
  font-size: 24px;
  font-weight: 600;
}

.knowledge-tabs {
  margin-bottom: 20px;
}

.search-card {
  margin-bottom: 20px;
}

.table-card {
  margin-bottom: 20px;
}

.table-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
  padding: 12px 16px;
  background-color: #f5f7fa;
  border-radius: 4px;
}

.toolbar-info {
  font-size: 14px;
  color: #606266;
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

.knowledge-base-selector {
  margin-top: 20px;
}

.selector-label {
  margin-bottom: 12px;
  font-size: 14px;
  font-weight: 500;
  color: #606266;
}
</style>
