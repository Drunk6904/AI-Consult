<template>
  <div class="settings">
    <h2>系统配置</h2>
    
    <el-card>
      <el-alert
        title="系统配置功能待开发"
        description="包含数据库配置、LLM 配置、嵌入模型配置、文档处理配置、RAG 配置等"
        type="info"
        show-icon
        style="margin-bottom: 20px"
      />
      
      <el-descriptions title="当前配置" :column="1" border>
        <el-descriptions-item label="数据库类型">PostgreSQL 18.3</el-descriptions-item>
        <el-descriptions-item label="数据库地址">localhost:5432</el-descriptions-item>
        <el-descriptions-item label="数据库名称">ai_consult</el-descriptions-item>
        <el-descriptions-item label="LLM 提供商">Ollama + OpenAI（混合）</el-descriptions-item>
        <el-descriptions-item label="嵌入模型">text2vec-chinese</el-descriptions-item>
        <el-descriptions-item label="向量维度">768</el-descriptions-item>
        <el-descriptions-item label="pgvector 版本">0.7.0</el-descriptions-item>
      </el-descriptions>
    </el-card>
  </div>
</template>

<script setup>
</script>

<style scoped>
.settings {
  padding: 20px;
}

.settings h2 {
  margin-bottom: 20px;
}
</style>
