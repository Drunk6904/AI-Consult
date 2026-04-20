<template>
  <div class="user-center">
    <div class="user-header">
      <el-avatar :size="80" icon="User" />
      <h2>{{ authStore.user?.username || '用户' }}</h2>
      <p>{{ authStore.user?.email || '未设置邮箱' }}</p>
    </div>
    
    <el-card class="user-info">
      <template #header>
        <span>个人信息</span>
      </template>
      <el-descriptions :column="1" border>
        <el-descriptions-item label="用户名">{{ authStore.user?.username || '-' }}</el-descriptions-item>
        <el-descriptions-item label="邮箱">{{ authStore.user?.email || '-' }}</el-descriptions-item>
        <el-descriptions-item label="注册时间">{{ formatDate(authStore.user?.createdAt) }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag type="success">正常</el-tag>
        </el-descriptions-item>
      </el-descriptions>
      
      <div class="action-buttons">
		<el-button type="primary" size="large" @click="$router.push('/chat')">
			开始对话
		</el-button>
		<el-button size="large" @click="$router.push('/history')">
			<el-icon><Clock /></el-icon>
			历史记录
		</el-button>
		<el-button size="large" @click="$router.push('/my-orders')">
			我的订单
		</el-button>
		<el-button size="large" @click="$router.push('/my-service-records')">
			服务记录
		</el-button>
        <el-button @click="handleChangePassword">修改密码</el-button>
        <el-button type="danger" @click="handleLogout">退出登录</el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Clock } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const authStore = useAuthStore()

// 进入页面时获取最新用户信息
onMounted(async () => {
  console.log('[UserCenter] 页面加载，当前用户信息:', authStore.user)
  if (authStore.isAuthenticated && !authStore.user) {
    console.log('[UserCenter] 用户已登录但信息为空，重新获取用户信息')
    await authStore.fetchUserInfo()
  }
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

const formatDate = (date) => {
  if (!date) return '-'
  const d = new Date(date)
  return d.toLocaleDateString('zh-CN')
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
