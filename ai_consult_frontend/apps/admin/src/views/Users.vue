<template>
  <div class="users">
    <div class="page-header">
      <h2>用户管理</h2>
      <el-button type="primary" @click="showAddDialog">
        <el-icon><Plus /></el-icon>
        添加用户
      </el-button>
    </div>

    <el-card>
      <div class="toolbar">
        <div class="toolbar-left">
          <el-input
            v-model="searchKeyword"
            placeholder="搜索用户名/邮箱/手机号"
            style="width: 250px"
            clearable
            @clear="loadUsers"
            @keyup.enter="loadUsers"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <el-select v-model="statusFilter" placeholder="状态筛选" clearable style="width: 130px" @change="loadUsers">
            <el-option label="正常" :value="1" />
            <el-option label="禁用" :value="0" />
          </el-select>
          <el-button type="primary" @click="loadUsers">搜索</el-button>
        </div>
      </div>

      <el-table :data="users" v-loading="loading" style="width: 100%">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="username" label="用户名" width="130" />
        <el-table-column prop="email" label="邮箱" min-width="180" show-overflow-tooltip />
        <el-table-column prop="phone" label="手机号" width="130" />
        <el-table-column prop="roles" label="角色" width="180">
          <template #default="{ row }">
            <el-tag
              v-for="role in row.roles"
              :key="role.id"
              size="small"
              style="margin-right: 4px"
            >
              {{ role.roleName }}
            </el-tag>
            <span v-if="!row.roles || row.roles.length === 0" style="color: #999">未分配</span>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-switch
              :model-value="row.status === 1"
              @change="(val) => handleStatusChange(row, val)"
              active-text="正常"
              inactive-text="禁用"
              inline-prompt
            />
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="注册时间" width="170">
          <template #default="{ row }">
            {{ formatTime(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="showDetailDialog(row)">详情</el-button>
            <el-button link type="primary" @click="showEditDialog(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="pagination.page"
        v-model:page-size="pagination.size"
        :total="pagination.total"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        class="pagination"
        @current-change="loadUsers"
        @size-change="loadUsers"
      />
    </el-card>

    <el-dialog v-model="addDialogVisible" title="添加用户" width="500px" @close="resetAddForm">
      <el-form :model="addForm" :rules="addRules" ref="addFormRef" label-width="80px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="addForm.username" placeholder="请输入用户名" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="addForm.email" placeholder="请输入邮箱" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="addForm.phone" placeholder="请输入手机号" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="addForm.password" type="password" placeholder="请输入密码" show-password />
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="addForm.roleIds" multiple placeholder="请选择角色" style="width: 100%">
            <el-option
              v-for="role in roleOptions"
              :key="role.id"
              :label="role.roleName"
              :value="role.id"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleAddSubmit" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="editDialogVisible" title="编辑用户" width="500px" @close="resetEditForm">
      <el-form :model="editForm" label-width="80px">
        <el-form-item label="用户名">
          <el-input v-model="editForm.username" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="editForm.email" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="editForm.phone" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="editForm.password" type="password" placeholder="留空则不修改" show-password />
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="editForm.roleIds" multiple placeholder="请选择角色" style="width: 100%">
            <el-option
              v-for="role in roleOptions"
              :key="role.id"
              :label="role.roleName"
              :value="role.id"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleEditSubmit" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="detailDialogVisible" title="用户详情" width="550px">
      <template v-if="detailUser">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="ID">{{ detailUser.id }}</el-descriptions-item>
          <el-descriptions-item label="用户名">{{ detailUser.username }}</el-descriptions-item>
          <el-descriptions-item label="邮箱">{{ detailUser.email || '-' }}</el-descriptions-item>
          <el-descriptions-item label="手机号">{{ detailUser.phone || '-' }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="detailUser.status === 1 ? 'success' : 'info'">
              {{ detailUser.status === 1 ? '正常' : '禁用' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="注册时间">{{ formatTime(detailUser.createdAt) }}</el-descriptions-item>
          <el-descriptions-item label="更新时间">{{ formatTime(detailUser.updatedAt) }}</el-descriptions-item>
          <el-descriptions-item label="角色" :span="2">
            <el-tag
              v-for="role in detailUser.roles"
              :key="role.id"
              size="small"
              style="margin-right: 4px"
            >
              {{ role.roleName }}
            </el-tag>
            <span v-if="!detailUser.roles || detailUser.roles.length === 0" style="color: #999">未分配</span>
          </el-descriptions-item>
        </el-descriptions>
        <div v-if="detailUser.roles && detailUser.roles.length > 0" style="margin-top: 16px">
          <h4 style="margin-bottom: 8px">角色权限详情</h4>
          <el-collapse>
            <el-collapse-item
              v-for="role in detailUser.roles"
              :key="role.id"
              :title="role.roleName"
            >
              <div v-if="role.permissions && role.permissions.length > 0">
                <el-tag
                  v-for="perm in role.permissions"
                  :key="perm.id"
                  size="small"
                  type="info"
                  style="margin: 2px"
                >
                  {{ perm.name }}
                </el-tag>
              </div>
              <div v-else style="color: #999">暂无权限</div>
            </el-collapse-item>
          </el-collapse>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { userApi } from '@/services/userService'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import axios from 'axios'

const API_BASE_URL = '/api/v1'
const apiClient = axios.create({
  baseURL: API_BASE_URL,
  headers: { 'Content-Type': 'application/json' }
})
apiClient.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

const users = ref([])
const loading = ref(false)
const submitting = ref(false)
const searchKeyword = ref('')
const statusFilter = ref(null)
const roleOptions = ref([])

const pagination = reactive({
  page: 1,
  size: 10,
  total: 0
})

const addDialogVisible = ref(false)
const editDialogVisible = ref(false)
const detailDialogVisible = ref(false)
const addFormRef = ref(null)
const detailUser = ref(null)

const addForm = reactive({
  username: '',
  email: '',
  phone: '',
  password: '',
  roleIds: []
})

const editForm = reactive({
  id: null,
  username: '',
  email: '',
  phone: '',
  password: '',
  roleIds: []
})

const addRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  email: [{ required: true, message: '请输入邮箱', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const formatTime = (time) => {
  if (!time) return '-'
  if (Array.isArray(time)) {
    const [y, m, d, h = 0, min = 0, s = 0] = time
    return `${y}-${String(m).padStart(2, '0')}-${String(d).padStart(2, '0')} ${String(h).padStart(2, '0')}:${String(min).padStart(2, '0')}:${String(s).padStart(2, '0')}`
  }
  if (typeof time === 'string') return time.replace('T', ' ').substring(0, 19)
  return time
}

const loadUsers = async () => {
  loading.value = true
  try {
    const params = {
      page: pagination.page,
      size: pagination.size
    }
    if (searchKeyword.value) params.keyword = searchKeyword.value
    if (statusFilter.value !== null && statusFilter.value !== '') params.status = statusFilter.value

    const response = await userApi.getUsers(params)
    if (response.code === 200 && response.data) {
      users.value = response.data.content || []
      pagination.total = response.data.total || 0
    }
  } catch (err) {
    ElMessage.error('加载用户列表失败')
  } finally {
    loading.value = false
  }
}

const loadRoles = async () => {
  try {
    const response = await apiClient.get('/roles')
    if (response.data && response.data.success) {
      roleOptions.value = response.data.data || []
    }
  } catch (err) {
    console.error('加载角色列表失败', err)
  }
}

const showAddDialog = () => {
  resetAddForm()
  addDialogVisible.value = true
}

const resetAddForm = () => {
  addForm.username = ''
  addForm.email = ''
  addForm.phone = ''
  addForm.password = ''
  addForm.roleIds = []
}

const handleAddSubmit = async () => {
  if (!addFormRef.value) return
  await addFormRef.value.validate(async (valid) => {
    if (!valid) return
    submitting.value = true
    try {
      const data = {
        username: addForm.username,
        email: addForm.email,
        phone: addForm.phone || null,
        password: addForm.password,
        roleIds: addForm.roleIds
      }
      const response = await userApi.createUser(data)
      if (response.code === 200) {
        ElMessage.success('添加用户成功')
        addDialogVisible.value = false
        await loadUsers()
      } else {
        ElMessage.error(response.message || '添加用户失败')
      }
    } catch (err) {
      ElMessage.error(err.response?.data?.message || '添加用户失败')
    } finally {
      submitting.value = false
    }
  })
}

const showEditDialog = (row) => {
  editForm.id = row.id
  editForm.username = row.username
  editForm.email = row.email
  editForm.phone = row.phone || ''
  editForm.password = ''
  editForm.roleIds = row.roles ? row.roles.map(r => r.id) : []
  editDialogVisible.value = true
}

const resetEditForm = () => {
  editForm.id = null
  editForm.username = ''
  editForm.email = ''
  editForm.phone = ''
  editForm.password = ''
  editForm.roleIds = []
}

const handleEditSubmit = async () => {
  submitting.value = true
  try {
    const data = {
      username: editForm.username,
      email: editForm.email,
      phone: editForm.phone || null,
      roleIds: editForm.roleIds
    }
    if (editForm.password) data.password = editForm.password

    const response = await userApi.updateUser(editForm.id, data)
    if (response.code === 200) {
      ElMessage.success('更新用户成功')
      editDialogVisible.value = false
      await loadUsers()
    } else {
      ElMessage.error(response.message || '更新用户失败')
    }
  } catch (err) {
    ElMessage.error(err.response?.data?.message || '更新用户失败')
  } finally {
    submitting.value = false
  }
}

const handleStatusChange = async (row, val) => {
  const newStatus = val ? 1 : 0
  const action = newStatus === 1 ? '启用' : '禁用'
  try {
    await ElMessageBox.confirm(`确认${action}用户"${row.username}"吗？`, '提示', { type: 'warning' })
    const response = await userApi.updateStatus(row.id, newStatus)
    if (response.code === 200) {
      ElMessage.success(`${action}成功`)
      await loadUsers()
    } else {
      ElMessage.error(response.message || `${action}失败`)
    }
  } catch (err) {
    if (err !== 'cancel') {
      ElMessage.error(err.response?.data?.message || `${action}失败`)
    }
  }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(`确认删除用户"${row.username}"吗？此操作不可恢复！`, '警告', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    const response = await userApi.deleteUser(row.id)
    if (response.code === 200) {
      ElMessage.success('删除成功')
      await loadUsers()
    } else {
      ElMessage.error(response.message || '删除失败')
    }
  } catch (err) {
    if (err !== 'cancel') {
      ElMessage.error(err.response?.data?.message || '删除失败')
    }
  }
}

const showDetailDialog = async (row) => {
  try {
    const response = await userApi.getUserById(row.id)
    if (response.code === 200 && response.data) {
      detailUser.value = response.data
      detailDialogVisible.value = true
    } else {
      ElMessage.error('获取用户详情失败')
    }
  } catch (err) {
    ElMessage.error('获取用户详情失败')
  }
}

onMounted(() => {
  loadUsers()
  loadRoles()
})
</script>

<style scoped>
.users {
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

.pagination {
  margin-top: 20px;
  justify-content: flex-end;
}
</style>
