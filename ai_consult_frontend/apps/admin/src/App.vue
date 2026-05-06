<template>
  <div id="admin-app">
    <router-view />
  </div>
</template>

<script setup>
// Admin App Root Component
</script>

<style>
#admin-app {
  width: 100%;
  height: 100%;
}

* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

body {
  font-family: 'Helvetica Neue', Helvetica, 'PingFang SC', 'Hiragino Sans GB',
    'Microsoft YaHei', '微软雅黑', Arial, sans-serif;
}
</style>
