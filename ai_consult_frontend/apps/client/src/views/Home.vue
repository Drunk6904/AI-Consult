<template>
  <div class="home">
    <h1>AI 智能客服</h1>
    <p>欢迎使用 AI 智能客服系统</p>
    <el-button type="primary" @click="$router.push('/chat')">开始对话</el-button>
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
}

.home p {
  font-size: 20px;
  margin-bottom: 30px;
}
</style>
