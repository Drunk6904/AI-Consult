<template>
  <div class="user-center">
    <div class="user-header">
      <el-avatar :size="80" icon="User" />
      <h2>{{ user.username || '用户' }}</h2>
      <p>{{ user.email || '未设置邮箱' }}</p>
    </div>
    
    <el-card class="user-info">
      <template #header>
        <span>个人信息</span>
      </template>
      <el-descriptions :column="1" border>
        <el-descriptions-item label="用户名">{{ user.username || '-' }}</el-descriptions-item>
        <el-descriptions-item label="邮箱">{{ user.email || '-' }}</el-descriptions-item>
        <el-descriptions-item label="注册时间">2026-04-04</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag type="success">正常</el-tag>
        </el-descriptions-item>
      </el-descriptions>
      
      <div class="action-buttons">
        <el-button type="primary" @click="handleEdit">编辑资料</el-button>
        <el-button @click="handleChangePassword">修改密码</el-button>
        <el-button type="danger" @click="handleLogout">退出登录</el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const authStore = useAuthStore()

const user = ref({
  username: 'user',
  email: 'user@example.com'
})

const handleEdit = () => {
  ElMessage.info('编辑资料功能待开发')
}

const handleChangePassword = () => {
  ElMessage.info('修改密码功能待开发')
}

const handleLogout = () => {
  ElMessageBox.confirm('确认退出登录吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    authStore.logout()
    ElMessage.success('已退出登录')
    router.push('/')
  })
}
</script>

<style scoped>
.user-center {
  max-width: 600px;
  margin: 0 auto;
  padding: 20px;
}

.user-header {
  text-align: center;
  padding: 40px 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 10px;
  color: white;
  margin-bottom: 20px;
}

.user-header h2 {
  margin: 20px 0 10px;
}

.user-header p {
  opacity: 0.9;
}

.user-info {
  border-radius: 10px;
}

.action-buttons {
  display: flex;
  gap: 10px;
  margin-top: 20px;
  justify-content: center;
}
</style>
