<template>
  <div class="my-orders">
    <h2>我的订单</h2>
    <el-table :data="orders" style="width: 100%" v-loading="loading" :empty-text="'暂无订单'">
      <el-table-column prop="orderNo" label="订单号" width="150" />
      <el-table-column prop="productName" label="产品名称" min-width="150" />
      <el-table-column prop="productType" label="类型" width="100" />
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
    </el-table>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { orderApi } from '@/services/order'
import { ElMessage } from 'element-plus'

const loading = ref(false)
const orders = ref([])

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
    const response = await orderApi.getMyOrders()
    if (response.success) {
      orders.value = response.data || []
    }
  } catch (err) {
    ElMessage.error('加载订单失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadOrders()
})
</script>

<style scoped>
.my-orders {
  padding: 20px;
}
.my-orders h2 {
  margin-bottom: 20px;
}
</style>
