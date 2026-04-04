<template>
  <div class="home">
    <h1>AI 智能客服</h1>
    <p>欢迎使用 AI 智能客服系统</p>
    <div class="button-group">
      <el-button type="primary" size="large" @click="$router.push('/chat')">
        <el-icon><ChatDotRound /></el-icon>
        开始对话
      </el-button>
      <el-button size="large" @click="$router.push('/login')">
        <el-icon><User /></el-icon>
        登录
      </el-button>
    </div>
  </div>
</template>

<script setup>
</script>

<style scoped>
.home {
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  min-height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
}

.home h1 {
  font-size: 48px;
  margin-bottom: 20px;
  text-shadow: 2px 2px 4px rgba(0, 0, 0, 0.2);
}

.home p {
  font-size: 20px;
  margin-bottom: 40px;
  opacity: 0.9;
}

.button-group {
  display: flex;
  gap: 20px;
}
</style>
