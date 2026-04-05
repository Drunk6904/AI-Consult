<template>
  <div class="settings">
    <h2>系统配置</h2>
    
    <el-tabs v-model="activeTab" type="border-card">
      <el-tab-pane label="Dify平台配置" name="dify">
        <div class="config-section">
          <el-form :model="difyConfig" label-width="200px" size="large">
            <el-divider content-position="left">API基础配置</el-divider>
            
            <el-form-item label="Dify API URL">
              <el-input
                v-model="difyConfig['dify.api.url']"
                placeholder="https://api.dify.ai/v1"
                clearable
              />
            </el-form-item>
            
            <el-divider content-position="left">API Key配置</el-divider>
            
            <el-form-item label="Workflow API Key">
              <el-input
                v-model="difyConfig['dify.workflow.api-key']"
                type="password"
                show-password
                placeholder="请输入Workflow API Key"
                clearable
              />
            </el-form-item>
            
            <el-form-item label="Chatflow API Key">
              <el-input
                v-model="difyConfig['dify.chatflow.api-key']"
                type="password"
                show-password
                placeholder="请输入Chatflow API Key"
                clearable
              />
            </el-form-item>
            
            <el-form-item label="Dataset API Key">
              <el-input
                v-model="difyConfig['dify.dataset.api-key']"
                type="password"
                show-password
                placeholder="请输入Dataset API Key"
                clearable
              />
            </el-form-item>
            
            <el-divider content-position="left">知识库配置</el-divider>
            
            <el-form-item label="公开知识库ID">
              <el-input
                v-model="difyConfig['dify.knowledge-base.id']"
                placeholder="请输入公开知识库ID"
                clearable
              />
            </el-form-item>
            
            <el-form-item label="私有知识库ID">
              <el-input
                v-model="difyConfig['dify.knowledge-private-base.id']"
                placeholder="请输入私有知识库ID"
                clearable
              />
            </el-form-item>
            
            <el-divider content-position="left">Webhook配置</el-divider>
            
            <el-form-item label="Webhook URL">
              <el-input
                v-model="difyConfig['dify.webhook.url']"
                placeholder="https://your-domain.com/webhook"
                clearable
              />
            </el-form-item>
            
            <el-form-item>
              <el-button type="primary" @click="saveDifyConfig" :loading="saving">
                保存配置
              </el-button>
              <el-button @click="testDifyConnection" :loading="testing">
                测试连接
              </el-button>
              <el-button @click="loadConfig">
                重置
              </el-button>
            </el-form-item>
          </el-form>
        </div>
      </el-tab-pane>
      
      <el-tab-pane label="客户端配置" name="client">
        <div class="config-section">
          <el-form :model="clientConfig" label-width="200px" size="large">
            <el-divider content-position="left">聊天记录配置</el-divider>
            
            <el-form-item label="登录后用户历史记录">
              <el-switch
                v-model="loggedInHistoryEnabled"
                active-text="开启"
                inactive-text="关闭"
              />
            </el-form-item>
            
            <el-form-item label="未登录用户历史记录">
              <el-switch
                v-model="guestHistoryEnabled"
                active-text="开启"
                inactive-text="关闭"
              />
            </el-form-item>
            
            <el-form-item label="本地聊天记录保留条数">
              <el-input-number
                v-model="localHistoryLimit"
                :min="10"
                :max="100"
                :step="10"
                placeholder="请输入保留条数"
              />
              <div class="form-tip">范围：10-100条，推荐值：30</div>
            </el-form-item>
            
            <el-form-item>
              <el-button type="primary" @click="saveClientConfig" :loading="saving">
                保存配置
              </el-button>
              <el-button @click="loadConfig">
                重置
              </el-button>
            </el-form-item>
          </el-form>
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { systemConfigApi } from '../services/systemConfig'

const activeTab = ref('dify')
const saving = ref(false)
const testing = ref(false)

const difyConfig = reactive({})
const clientConfig = reactive({})

const loggedInHistoryEnabled = ref(true)
const guestHistoryEnabled = ref(false)
const localHistoryLimit = ref(30)

const loadConfig = async () => {
  try {
    const result = await systemConfigApi.getSystemConfig()
    if (result && result.code === 200 && result.data) {
      Object.assign(difyConfig, {})
      Object.assign(clientConfig, {})
      
      for (const [key, value] of Object.entries(result.data)) {
        if (key.startsWith('dify.')) {
          difyConfig[key] = value.value
        } else if (key.startsWith('client.')) {
          clientConfig[key] = value.value
        }
      }
      
      if (result.data['client.logged-in.history.enabled']) {
        loggedInHistoryEnabled.value = result.data['client.logged-in.history.enabled'].value === 'true'
      }
      if (result.data['client.guest.history.enabled']) {
        guestHistoryEnabled.value = result.data['client.guest.history.enabled'].value === 'true'
      }
      if (result.data['client.local.history.limit']) {
        localHistoryLimit.value = parseInt(result.data['client.local.history.limit'].value) || 30
      }
      
      ElMessage.success('配置加载成功')
    }
  } catch (error) {
    console.error('加载配置失败:', error)
    ElMessage.error('加载配置失败')
  }
}

const saveDifyConfig = async () => {
  saving.value = true
  try {
    const configs = {}
    for (const [key, value] of Object.entries(difyConfig)) {
      if (value !== undefined && value !== null) {
        configs[key] = String(value)
      }
    }
    
    const result = await systemConfigApi.updateSystemConfig(configs)
    if (result && result.code === 200) {
      ElMessage.success('Dify配置保存成功')
    }
  } catch (error) {
    console.error('保存配置失败:', error)
    ElMessage.error('保存配置失败')
  } finally {
    saving.value = false
  }
}

const saveClientConfig = async () => {
  saving.value = true
  try {
    const configs = {
      'client.logged-in.history.enabled': String(loggedInHistoryEnabled.value),
      'client.guest.history.enabled': String(guestHistoryEnabled.value),
      'client.local.history.limit': String(localHistoryLimit.value)
    }
    
    const result = await systemConfigApi.updateSystemConfig(configs)
    if (result && result.code === 200) {
      ElMessage.success('客户端配置保存成功')
    }
  } catch (error) {
    console.error('保存配置失败:', error)
    ElMessage.error('保存配置失败')
  } finally {
    saving.value = false
  }
}

const testDifyConnection = async () => {
  const apiUrl = difyConfig['dify.api.url']
  const apiKey = difyConfig['dify.workflow.api-key'] || difyConfig['dify.chatflow.api-key']
  
  if (!apiUrl || !apiKey) {
    ElMessage.warning('请先填写API URL和API Key')
    return
  }
  
  testing.value = true
  try {
    const result = await systemConfigApi.testDifyConnection(apiUrl, apiKey)
    if (result && result.code === 200) {
      ElMessage.success('Dify连接成功！')
    }
  } catch (error) {
    console.error('测试连接失败:', error)
    ElMessage.error('Dify连接失败：' + (error.response?.data?.message || error.message))
  } finally {
    testing.value = false
  }
}

onMounted(() => {
  loadConfig()
})
</script>

<style scoped>
.settings {
  padding: 20px;
}

.settings h2 {
  margin-bottom: 20px;
}

.config-section {
  max-width: 800px;
  padding: 20px;
}

.form-tip {
  font-size: 12px;
  color: #999;
  margin-top: 8px;
}
</style>
