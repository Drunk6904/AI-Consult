<template>
  <div class="order-management">
    <h2>订单管理</h2>

    <el-card>
      <div class="toolbar">
        <div class="toolbar-left">
          <el-input v-model="searchQuery" placeholder="搜索订单号/产品名" style="width: 250px" clearable>
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <el-select v-model="statusFilter" placeholder="订单状态" clearable style="width: 150px">
            <el-option label="待处理" value="pending" />
            <el-option label="进行中" value="active" />
            <el-option label="已完成" value="completed" />
            <el-option label="已取消" value="cancelled" />
          </el-select>
        </div>
        <el-button type="primary" @click="showCreateDialog">
          <el-icon><Plus /></el-icon>
          新增订单
        </el-button>
      </div>

      <el-table :data="filteredOrders" style="width: 100%" v-loading="loading">
        <el-table-column prop="orderNo" label="订单号" width="150" />
        <el-table-column prop="productName" label="产品名称" min-width="150" show-overflow-tooltip />
        <el-table-column prop="productType" label="产品类型" width="120" />
        <el-table-column prop="amount" label="金额" width="100" align="right">
          <template #default="{ row }">
            ¥{{ row.amount || '0.00' }}
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)">{{ getStatusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="orderDate" label="下单日期" width="120" />
        <el-table-column prop="userId" label="用户ID" width="80" />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="showEditDialog(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑订单' : '新增订单'" width="500px">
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
        <el-form-item label="订单号" required>
          <el-input v-model="form.orderNo" placeholder="如: ORD-2026-001" />
        </el-form-item>
        <el-form-item label="产品名称" required>
          <el-input v-model="form.productName" />
        </el-form-item>
        <el-form-item label="产品类型">
          <el-input v-model="form.productType" placeholder="如：云服务器、带宽、存储等" />
        </el-form-item>
        <el-form-item label="金额">
          <el-input-number v-model="form.amount" :min="0" :precision="2" style="width: 100%" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" style="width: 100%">
            <el-option label="待处理" value="pending" />
            <el-option label="进行中" value="active" />
            <el-option label="已完成" value="completed" />
            <el-option label="已取消" value="cancelled" />
          </el-select>
        </el-form-item>
        <el-form-item label="下单日期">
          <el-date-picker v-model="form.orderDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" :rows="3" />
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
import { orderApi } from '@/services/order'
import { userApi } from '@/services/userService'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'

const loading = ref(false)
const submitting = ref(false)
const orders = ref([])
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
  orderNo: '',
  productName: '',
  productType: '',
  amount: 0,
  status: 'pending',
  orderDate: '',
  description: ''
})

const filteredOrders = computed(() => {
  let result = orders.value
  if (searchQuery.value) {
    const q = searchQuery.value.toLowerCase()
    result = result.filter(o =>
      (o.orderNo && o.orderNo.toLowerCase().includes(q)) ||
      (o.productName && o.productName.toLowerCase().includes(q))
    )
  }
  if (statusFilter.value) {
    result = result.filter(o => o.status === statusFilter.value)
  }
  return result
})

const getStatusType = (status) => {
  const map = { pending: 'warning', active: 'primary', completed: 'success', cancelled: 'info' }
  return map[status] || 'info'
}

const getStatusLabel = (status) => {
  const map = { pending: '待处理', active: '进行中', completed: '已完成', cancelled: '已取消' }
  return map[status] || status
}

const loadOrders = async () => {
  loading.value = true
  try {
    const response = await orderApi.getAll()
    if (response.success) {
      orders.value = response.data || []
    }
  } catch (err) {
    ElMessage.error('加载订单失败')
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
  form.value = { userId: null, orderNo: '', productName: '', productType: '', amount: 0, status: 'pending', orderDate: '', description: '' }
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
      const response = await orderApi.update(editId.value, form.value)
      if (response.success) {
        ElMessage.success('更新成功')
        dialogVisible.value = false
        await loadOrders()
      }
    } else {
      const response = await orderApi.create(form.value)
      if (response.success) {
        ElMessage.success('创建成功')
        dialogVisible.value = false
        await loadOrders()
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
    await ElMessageBox.confirm('确认删除该订单？', '提示', { type: 'warning' })
    const response = await orderApi.delete(row.id)
    if (response.success) {
      ElMessage.success('删除成功')
      await loadOrders()
    }
  } catch (err) {
    if (err !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

onMounted(() => {
  loadOrders()
})
</script>

<style scoped>
.order-management {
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
