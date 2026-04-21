<template>
  <div class="service-record-management">
    <h2>服务记录管理</h2>

    <el-card>
      <div class="toolbar">
        <div class="toolbar-left">
          <el-input v-model="searchQuery" placeholder="搜索服务类型/描述" style="width: 250px" clearable>
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <el-select v-model="statusFilter" placeholder="服务状态" clearable style="width: 150px">
            <el-option label="处理中" value="processing" />
            <el-option label="已解决" value="resolved" />
            <el-option label="已关闭" value="closed" />
          </el-select>
        </div>
        <el-button type="primary" @click="showCreateDialog">
          <el-icon><Plus /></el-icon>
          新增服务记录
        </el-button>
      </div>

      <el-table :data="filteredRecords" style="width: 100%" v-loading="loading">
        <el-table-column prop="serviceType" label="服务类型" width="120" />
        <el-table-column prop="description" label="问题描述" min-width="200" show-overflow-tooltip />
        <el-table-column prop="status" label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)">{{ getStatusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="resolution" label="解决方案" min-width="150" show-overflow-tooltip />
        <el-table-column prop="userId" label="用户ID" width="80" />
        <el-table-column prop="createdAt" label="创建时间" width="160">
          <template #default="{ row }">
            {{ formatDateTime(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="showEditDialog(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑服务记录' : '新增服务记录'" width="500px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="用户" required>
          <el-select
            v-model="selectedUser"
            filterable
            remote
            reserve-keyword
            placeholder="搜索用户名/昵称/手机号"
            :remote-method="searchUsers"
            :loading="userLoading"
            @change="handleUserSelect"
            style="width: 100%"
          >
            <el-option
              v-for="user in userOptions"
              :key="user.id"
              :label="`${user.username}${user.email ? ' (' + user.email + ')' : ''}`"
              :value="user.id"
            >
              <span>{{ user.username }}</span>
              <span v-if="user.email" style="color: #999; margin-left: 8px;">{{ user.email }}</span>
              <span v-if="user.phone" style="color: #999; margin-left: 8px;">{{ user.phone }}</span>
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="服务类型" required>
          <el-input v-model="form.serviceType" placeholder="如：技术咨询、故障处理、投诉等" />
        </el-form-item>
        <el-form-item label="问题描述" required>
          <el-input v-model="form.description" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" style="width: 100%">
            <el-option label="处理中" value="processing" />
            <el-option label="已解决" value="resolved" />
            <el-option label="已关闭" value="closed" />
          </el-select>
        </el-form-item>
        <el-form-item label="解决方案">
          <el-input v-model="form.resolution" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { serviceRecordApi } from '@/services/serviceRecord'
import { userApi } from '@/services/userService'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'

const loading = ref(false)
const submitting = ref(false)
const records = ref([])
const searchQuery = ref('')
const statusFilter = ref('')
const dialogVisible = ref(false)
const isEdit = ref(false)
const editId = ref(null)
const userOptions = ref([])
const userLoading = ref(false)
const selectedUser = ref(null)

const form = ref({
  userId: null,
  serviceType: '',
  description: '',
  status: 'processing',
  resolution: ''
})

const filteredRecords = computed(() => {
  let result = records.value
  if (searchQuery.value) {
    const q = searchQuery.value.toLowerCase()
    result = result.filter(r =>
      (r.serviceType && r.serviceType.toLowerCase().includes(q)) ||
      (r.description && r.description.toLowerCase().includes(q))
    )
  }
  if (statusFilter.value) {
    result = result.filter(r => r.status === statusFilter.value)
  }
  return result
})

const getStatusType = (status) => {
  const map = { processing: 'warning', resolved: 'success', closed: 'info' }
  return map[status] || 'info'
}

const getStatusLabel = (status) => {
  const map = { processing: '处理中', resolved: '已解决', closed: '已关闭' }
  return map[status] || status
}

const formatDateTime = (dateStr) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

const loadRecords = async () => {
  loading.value = true
  try {
    const response = await serviceRecordApi.getAll()
    if (response.success) {
      records.value = response.data || []
    }
  } catch (err) {
    ElMessage.error('加载服务记录失败')
  } finally {
    loading.value = false
  }
}

const searchUsers = async (query) => {
  if (!query) {
    userOptions.value = []
    return
  }
  userLoading.value = true
  try {
    const response = await userApi.searchUsers(query)
    if (response.success) {
      userOptions.value = response.data || []
    }
  } catch (err) {
    console.error('搜索用户失败', err)
  } finally {
    userLoading.value = false
  }
}

const handleUserSelect = (userId) => {
  form.value.userId = userId
}

const showCreateDialog = () => {
  isEdit.value = false
  editId.value = null
  form.value = { userId: null, serviceType: '', description: '', status: 'processing', resolution: '' }
  selectedUser.value = null
  userOptions.value = []
  dialogVisible.value = true
}

const showEditDialog = async (row) => {
  isEdit.value = true
  editId.value = row.id
  form.value = { ...row }
  if (row.userId) {
    try {
      const response = await userApi.getUserById(row.userId)
      if (response.success && response.data) {
        selectedUser.value = response.data.id
        userOptions.value = [response.data]
      }
    } catch (err) {
      console.error('加载用户信息失败', err)
    }
  }
  dialogVisible.value = true
}

const handleSubmit = async () => {
  submitting.value = true
  try {
    if (isEdit.value) {
      const response = await serviceRecordApi.update(editId.value, form.value)
      if (response.success) {
        ElMessage.success('更新成功')
        dialogVisible.value = false
        await loadRecords()
      }
    } else {
      const response = await serviceRecordApi.create(form.value)
      if (response.success) {
        ElMessage.success('创建成功')
        dialogVisible.value = false
        await loadRecords()
      }
    }
  } catch (err) {
    ElMessage.error(isEdit.value ? '更新失败' : '创建失败')
  } finally {
    submitting.value = false
  }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm('确认删除该服务记录？', '提示', { type: 'warning' })
    const response = await serviceRecordApi.delete(row.id)
    if (response.success) {
      ElMessage.success('删除成功')
      await loadRecords()
    }
  } catch (err) {
    if (err !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

onMounted(() => {
  loadRecords()
})
</script>

<style scoped>
.service-record-management {
  padding: 20px;
}

.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.toolbar-left {
  display: flex;
  gap: 12px;
}
</style>
