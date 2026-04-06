<template>
  <div class="chat-view">
    <div class="chat-container">
      <ChatWidget :height="800" />
    </div>
  </div>
</template>

<script setup>
import ChatWidget from '@/components/ChatWidget.vue'
</script>

<style scoped>
.chat-view {
  width: 100%;
  height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  background: #f0f2f5;
}

.chat-container {
  width: 500px;
  height: 800px;
  border-radius: 8px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
  overflow: hidden;
}
</style>
