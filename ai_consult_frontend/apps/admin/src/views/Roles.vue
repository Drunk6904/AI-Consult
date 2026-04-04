<template>
  <div class="roles">
    <div class="page-header">
      <h2>角色管理</h2>
      <el-button type="primary" @click="handleAdd">
        <el-icon><Plus /></el-icon>
        添加角色
      </el-button>
    </div>
    
    <!-- 角色列表 -->
    <el-card>
      <el-table :data="roles" v-loading="loading" style="width: 100%">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="name" label="角色名称" width="150" />
        <el-table-column prop="code" label="角色代码" width="150" />
        <el-table-column prop="description" label="描述" min-width="200" />
        <el-table-column prop="createdAt" label="创建时间" width="180" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)" :disabled="row.code === 'ADMIN'">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'

const roles = ref([
  {
    id: 1,
    name: '超级管理员',
    code: 'ADMIN',
    description: '系统超级管理员，拥有所有权限',
    createdAt: '2026-04-01 10:00:00'
  },
  {
    id: 2,
    name: '普通用户',
    code: 'USER',
    description: '普通用户，拥有基本使用权限',
    createdAt: '2026-04-01 10:00:00'
  },
  {
    id: 3,
    name: '访客',
    code: 'GUEST',
    description: '访客，仅拥有查看权限',
    createdAt: '2026-04-01 10:00:00'
  }
])

const loading = ref(false)

const handleAdd = () => {
  ElMessage.info('添加角色功能待开发')
}

const handleEdit = (row) => {
  ElMessage.info(`编辑角色：${row.name}`)
}

const handleDelete = (row) => {
  ElMessageBox.confirm(`确认删除角色"${row.name}"吗？`, '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    ElMessage.success('删除成功')
  })
}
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
