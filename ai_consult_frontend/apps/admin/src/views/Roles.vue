<template>
  <div class="roles">
    <div class="page-header">
      <h2>角色管理</h2>
      <el-button type="primary" @click="showAddDialog">
        <el-icon><Plus /></el-icon>
        添加角色
      </el-button>
    </div>

    <el-card>
      <el-table :data="roles" v-loading="loading" style="width: 100%">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="roleName" label="角色名称" width="150" />
        <el-table-column prop="roleCode" label="角色代码" width="150" />
        <el-table-column prop="description" label="描述" min-width="200" show-overflow-tooltip />
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">
              {{ row.status === 1 ? '正常' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="180">
          <template #default="{ row }">
            {{ formatTime(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="280" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="showEditDialog(row)">编辑</el-button>
            <el-button link type="warning" @click="showPermissionDialog(row)">分配权限</el-button>
            <el-button link type="danger" @click="handleDelete(row)" :disabled="row.roleCode === 'ADMIN'">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="addDialogVisible" title="添加角色" width="500px" @close="resetAddForm">
      <el-form :model="addForm" :rules="addRules" ref="addFormRef" label-width="80px">
        <el-form-item label="角色名称" prop="roleName">
          <el-input v-model="addForm.roleName" placeholder="请输入角色名称" />
        </el-form-item>
        <el-form-item label="角色代码" prop="roleCode">
          <el-input v-model="addForm.roleCode" placeholder="请输入角色代码" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="addForm.description" type="textarea" placeholder="请输入描述" :rows="3" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="addForm.status" style="width: 100%">
            <el-option label="正常" :value="1" />
            <el-option label="禁用" :value="0" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleAddSubmit" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="editDialogVisible" title="编辑角色" width="500px" @close="resetEditForm">
      <el-form :model="editForm" :rules="editRules" ref="editFormRef" label-width="80px">
        <el-form-item label="角色名称" prop="roleName">
          <el-input v-model="editForm.roleName" placeholder="请输入角色名称" />
        </el-form-item>
        <el-form-item label="角色代码">
          <el-input v-model="editForm.roleCode" placeholder="角色代码" disabled />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="editForm.description" type="textarea" placeholder="请输入描述" :rows="3" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="editForm.status" style="width: 100%">
            <el-option label="正常" :value="1" />
            <el-option label="禁用" :value="0" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleEditSubmit" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="permissionDialogVisible" title="分配权限" width="600px">
      <div style="margin-bottom: 16px">
        <el-tag>{{ currentRole.roleName }}</el-tag>
      </div>
      <el-tree
        ref="permissionTreeRef"
        :data="permissionTree"
        :props="{ children: 'children', label: 'permissionName' }"
        show-checkbox
        node-key="id"
        :default-checked-keys="selectedPermissionIds"
        :check-strictly="false"
      />
      <template #footer>
        <el-button @click="permissionDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handlePermissionSubmit" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { roleApi, permissionApi } from '@/services/roleService'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'

const roles = ref([])
const loading = ref(false)
const submitting = ref(false)
const addDialogVisible = ref(false)
const editDialogVisible = ref(false)
const permissionDialogVisible = ref(false)
const addFormRef = ref(null)
const editFormRef = ref(null)
const permissionTreeRef = ref(null)
const currentRole = ref({})
const permissionTree = ref([])
const selectedPermissionIds = ref([])

const addForm = reactive({
  roleName: '',
  roleCode: '',
  description: '',
  status: 1
})

const editForm = reactive({
  id: null,
  roleName: '',
  roleCode: '',
  description: '',
  status: 1
})

const addRules = {
  roleName: [{ required: true, message: '请输入角色名称', trigger: 'blur' }],
  roleCode: [{ required: true, message: '请输入角色代码', trigger: 'blur' }]
}

const editRules = {
  roleName: [{ required: true, message: '请输入角色名称', trigger: 'blur' }]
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

const buildPermissionTree = (permissions) => {
  const parentMap = {}
  const tree = []

  permissions.forEach(perm => {
    parentMap[perm.id] = { ...perm, children: [] }
  })

  permissions.forEach(perm => {
    if (perm.parentId === 0 || perm.parentId === null) {
      tree.push(parentMap[perm.id])
    } else if (parentMap[perm.parentId]) {
      parentMap[perm.parentId].children.push(parentMap[perm.id])
    }
  })

  return tree.filter(node => node.id !== undefined)
}

const loadRoles = async () => {
  loading.value = true
  try {
    const response = await roleApi.getRoles()
    if (response.success && response.data) {
      roles.value = response.data
    } else {
      ElMessage.error(response.message || '加载角色列表失败')
    }
  } catch (err) {
    ElMessage.error('加载角色列表失败')
  } finally {
    loading.value = false
  }
}

const loadPermissions = async () => {
  try {
    const response = await permissionApi.getPermissions()
    if (response.success && response.data) {
      permissionTree.value = buildPermissionTree(response.data)
    }
  } catch (err) {
    console.error('加载权限列表失败', err)
  }
}

const showAddDialog = () => {
  resetAddForm()
  addDialogVisible.value = true
}

const resetAddForm = () => {
  addForm.roleName = ''
  addForm.roleCode = ''
  addForm.description = ''
  addForm.status = 1
  if (addFormRef.value) addFormRef.value.clearValidate()
}

const handleAddSubmit = async () => {
  if (!addFormRef.value) return
  await addFormRef.value.validate(async (valid) => {
    if (!valid) return
    submitting.value = true
    try {
      const data = {
        roleName: addForm.roleName,
        roleCode: addForm.roleCode,
        description: addForm.description,
        status: addForm.status
      }
      const response = await roleApi.createRole(data)
      if (response.success) {
        ElMessage.success('添加角色成功')
        addDialogVisible.value = false
        await loadRoles()
      } else {
        ElMessage.error(response.message || '添加角色失败')
      }
    } catch (err) {
      ElMessage.error(err.response?.data?.message || '添加角色失败')
    } finally {
      submitting.value = false
    }
  })
}

const showEditDialog = (row) => {
  editForm.id = row.id
  editForm.roleName = row.roleName
  editForm.roleCode = row.roleCode
  editForm.description = row.description || ''
  editForm.status = row.status
  editDialogVisible.value = true
}

const resetEditForm = () => {
  editForm.id = null
  editForm.roleName = ''
  editForm.roleCode = ''
  editForm.description = ''
  editForm.status = 1
  if (editFormRef.value) editFormRef.value.clearValidate()
}

const handleEditSubmit = async () => {
  if (!editFormRef.value) return
  await editFormRef.value.validate(async (valid) => {
    if (!valid) return
    submitting.value = true
    try {
      const data = {
        roleName: editForm.roleName,
        roleCode: editForm.roleCode,
        description: editForm.description,
        status: editForm.status
      }
      const response = await roleApi.updateRole(editForm.id, data)
      if (response.success) {
        ElMessage.success('更新角色成功')
        editDialogVisible.value = false
        await loadRoles()
      } else {
        ElMessage.error(response.message || '更新角色失败')
      }
    } catch (err) {
      ElMessage.error(err.response?.data?.message || '更新角色失败')
    } finally {
      submitting.value = false
    }
  })
}

const showPermissionDialog = (row) => {
  currentRole.value = row
  selectedPermissionIds.value = row.permissions ? row.permissions.map(p => p.id) : []
  permissionDialogVisible.value = true
}

const handlePermissionSubmit = async () => {
  submitting.value = true
  try {
    const checkedKeys = permissionTreeRef.value.getCheckedKeys()
    const halfCheckedKeys = permissionTreeRef.value.getHalfCheckedKeys()
    const allPermissionIds = [...checkedKeys, ...halfCheckedKeys]

    const response = await roleApi.updateRolePermissions(currentRole.value.id, allPermissionIds)
    if (response.success) {
      ElMessage.success('权限分配成功')
      permissionDialogVisible.value = false
      await loadRoles()
    } else {
      ElMessage.error(response.message || '权限分配失败')
    }
  } catch (err) {
    ElMessage.error(err.response?.data?.message || '权限分配失败')
  } finally {
    submitting.value = false
  }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(`确认删除角色"${row.roleName}"吗？此操作不可恢复！`, '警告', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    const response = await roleApi.deleteRole(row.id)
    if (response.success) {
      ElMessage.success('删除成功')
      await loadRoles()
    } else {
      ElMessage.error(response.message || '删除失败')
    }
  } catch (err) {
    if (err !== 'cancel') {
      ElMessage.error(err.response?.data?.message || '删除失败')
    }
  }
}

onMounted(() => {
  loadRoles()
  loadPermissions()
})
</script>

<style scoped>
.roles {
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
</style>
