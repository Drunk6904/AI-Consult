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
              <el-button type="warning" @click="resetToDefaults" :loading="resetting">
                一键恢复默认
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
              <el-button type="warning" @click="resetClientConfig" :loading="clientResetting">
                一键恢复默认
              </el-button>
            </el-form-item>
          </el-form>
        </div>
      </el-tab-pane>
      
      <el-tab-pane label="LLM 配置" name="llm">
        <div class="config-section">
          <el-form :model="llmConfig" label-width="200px" size="large">
            <el-divider content-position="left">LLM 提供者</el-divider>
            
            <el-form-item label="LLM 提供者">
              <el-select v-model="llmConfig.llmProvider" placeholder="请选择 LLM 提供者">
                <el-option label="OpenAI 兼容 API" value="openai" />
                <el-option label="Ollama" value="ollama" />
              </el-select>
            </el-form-item>
          </el-form>
        </div>
      </el-tab-pane>
      
      <el-tab-pane label="系统维护" name="maintenance">
        <div class="config-section">
          <el-alert
            title="危险操作警告"
            type="warning"
            :closable="false"
            show-icon
            style="margin-bottom: 20px;"
          >
            <template #title>
              <div>
                <strong>⚠️ 以下操作具有危险性，请谨慎使用！</strong>
                <p style="margin: 8px 0 0 0; font-size: 13px;">
                  重置数据库将删除所有数据（用户、角色、权限、聊天记录、知识库等），并且不可恢复。
                </p>
              </div>
            </template>
          </el-alert>
          
          <el-card class="danger-card">
            <template #header>
              <div class="card-header">
                <span>🗄️ 数据库重置</span>
              </div>
            </template>
            
            <div class="danger-content">
              <p><strong>当前数据库状态：</strong></p>
              <ul>
                <li>用户数量：{{ dbStatus.userCount }} 人</li>
                <li>表结构：{{ dbStatus.tablesExist ? '已存在' : '不存在' }}</li>
              </ul>
              
              <el-button
                type="danger"
                size="large"
                @click="confirmResetDatabase"
                :loading="resettingDatabase"
              >
                🗑️ 重置数据库
              </el-button>
              
              <div class="form-tip" style="margin-top: 16px;">
                ⚠️ 此操作将删除所有数据并重新初始化，仅建议在测试环境使用
              </div>
            </div>
          </el-card>
        </div>
      </el-tab-pane>
            
            <el-divider content-position="left">Ollama配置</el-divider>
            
            <el-form-item label="LLM 并行数量">
              <el-input-number
                v-model="llmConfig.llmParallelCount"
                :min="1"
                :max="20"
                placeholder="1-20"
              />
              <span class="form-tip">控制LLM调用并行数量(1-20)，默认5</span>
            </el-form-item>

            <el-form-item label="Ollama Base URL">
              <el-input
                v-model="llmConfig.ollamaBaseUrl"
                placeholder="http://localhost:11434"
                clearable
              />
            </el-form-item>
            
            <el-form-item label="Ollama 模型">
              <el-input
                v-model="llmConfig.ollamaModel"
                placeholder="gemma4:e2b76"
                clearable
              />
            </el-form-item>
            
            <el-divider content-position="left">OpenAI兼容API配置</el-divider>
            
            <el-form-item label="API Key">
              <el-input
                v-model="llmConfig.openaiApiKey"
                type="password"
                show-password
                placeholder="请输入API Key"
                clearable
              />
            </el-form-item>
            
            <el-form-item label="Base URL">
              <el-input
                v-model="llmConfig.openaiBaseUrl"
                placeholder="https://api.openai.com/v1"
                clearable
              />
            </el-form-item>
            
            <el-form-item label="模型">
              <el-input
                v-model="llmConfig.openaiModel"
                placeholder="gpt-3.5-turbo"
                clearable
              />
            </el-form-item>
            
            <el-divider content-position="left">文本分块配置</el-divider>
            
            <el-form-item label="大纲分块大小">
              <el-input-number
                v-model="llmConfig.chunkerOutlineSize"
                :min="100"
                :max="10000"
                :step="100"
                placeholder="请输入大纲分块大小"
              />
              <div class="form-tip">推荐值：1000</div>
            </el-form-item>
            
            <el-form-item label="大纲分块重叠">
              <el-input-number
                v-model="llmConfig.chunkerOutlineOverlap"
                :min="0"
                :max="1000"
                :step="50"
                placeholder="请输入大纲分块重叠"
              />
              <div class="form-tip">推荐值：100</div>
            </el-form-item>
            
            <el-form-item label="内容分块大小">
              <el-input-number
                v-model="llmConfig.chunkerContentSize"
                :min="100"
                :max="10000"
                :step="100"
                placeholder="请输入内容分块大小"
              />
              <div class="form-tip">推荐值：500</div>
            </el-form-item>
            
            <el-form-item label="内容分块重叠">
              <el-input-number
                v-model="llmConfig.chunkerContentOverlap"
                :min="0"
                :max="1000"
                :step="50"
                placeholder="请输入内容分块重叠"
              />
              <div class="form-tip">推荐值：50</div>
            </el-form-item>
            
            <el-form-item>
              <el-button type="primary" @click="saveLLMConfig" :loading="saving">
                保存配置
              </el-button>
              <el-button @click="loadLLMConfig">
                重置
              </el-button>
              <el-button type="warning" @click="resetLLMConfig" :loading="llmResetting">
                一键恢复默认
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
import { documentProcessApi } from '../services/documentProcess'

const activeTab = ref('dify')
const saving = ref(false)
const testing = ref(false)
const resetting = ref(false)
const clientResetting = ref(false)
const llmResetting = ref(false)
const resettingDatabase = ref(false)
const showResetDialog = ref(false)

const dbStatus = ref({
  tablesExist: false,
  userCount: 0,
  message: ''
})

const difyConfig = reactive({})
const clientConfig = reactive({})
const llmConfig = reactive({
  llmProvider: '',
  llmParallelCount: 5,
  ollamaBaseUrl: '',
  ollamaModel: '',
  openaiApiKey: '',
  openaiBaseUrl: '',
  openaiModel: '',
  chunkerOutlineSize: 1000,
  chunkerOutlineOverlap: 100,
  chunkerContentSize: 500,
  chunkerContentOverlap: 50
})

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

const resetToDefaults = async () => {
  resetting.value = true
  try {
    const result = await systemConfigApi.resetToDefaults()
    if (result && result.code === 200) {
      ElMessage.success('配置已恢复到默认值')
      await loadConfig()
    }
  } catch (error) {
    console.error('恢复默认配置失败:', error)
    ElMessage.error('恢复默认配置失败：' + (error.response?.data?.message || error.message))
  } finally {
    resetting.value = false
  }
}

const resetClientConfig = async () => {
  clientResetting.value = true
  try {
    const result = await systemConfigApi.resetClientConfigToDefaults()
    if (result && result.code === 200) {
      ElMessage.success('客户端配置已恢复到默认值')
      await loadConfig()
    }
  } catch (error) {
    console.error('恢复客户端配置失败:', error)
    ElMessage.error('恢复客户端配置失败：' + (error.response?.data?.message || error.message))
  } finally {
    clientResetting.value = false
  }
}

const loadLLMConfig = async () => {
  try {
    const result = await documentProcessApi.getLLMConfig()
    if (result && result.code === 200 && result.data) {
      Object.assign(llmConfig, result.data)
      ElMessage.success('LLM配置加载成功')
    }
  } catch (error) {
    console.error('加载LLM配置失败:', error)
    ElMessage.error('加载LLM配置失败')
  }
}

const saveLLMConfig = async () => {
  saving.value = true
  try {
    const result = await documentProcessApi.updateLLMConfig(llmConfig)
    if (result && result.code === 200) {
      ElMessage.success('LLM配置保存成功')
    } else {
      ElMessage.error('保存失败: ' + (result?.message || '未知错误'))
    }
  } catch (error) {
    console.error('保存LLM配置失败:', error)
    ElMessage.error('保存LLM配置失败: ' + (error.message || '未知错误'))
  } finally {
    saving.value = false
  }
}

const resetLLMConfig = async () => {
  llmResetting.value = true
  try {
    const result = await documentProcessApi.resetLLMConfigToDefaults()
    if (result && result.code === 200) {
      ElMessage.success('LLM 配置已恢复到默认值')
      await loadLLMConfig()
    }
  } catch (error) {
    console.error('恢复 LLM 配置失败:', error)
    ElMessage.error('恢复 LLM 配置失败')
  } finally {
    llmResetting.value = false
  }
}

/**
 * 加载数据库状态
 */
const loadDatabaseStatus = async () => {
  try {
    const result = await systemConfigApi.getDatabaseStatus()
    if (result && result.code === 200 && result.data) {
      dbStatus.value = result.data
    }
  } catch (error) {
    console.error('加载数据库状态失败:', error)
  }
}

/**
 * 重置数据库（危险操作）
 */
const resetDatabase = async () => {
  resettingDatabase.value = true
  try {
    // 调用后端 API，传入确认令牌
    const result = await systemConfigApi.resetDatabase({
      operator: 'admin', // 实际操作人可以从用户信息中获取
      confirmToken: 'CONFIRM_RESET'
    })
    
    if (result && result.code === 200) {
      ElMessage.success('数据库重置成功！请使用默认账户登录：admin / admin')
      showResetDialog.value = false
      await loadDatabaseStatus()
    }
  } catch (error) {
    console.error('数据库重置失败:', error)
    ElMessage.error('数据库重置失败：' + (error.response?.data?.message || error.message))
  } finally {
    resettingDatabase.value = false
  }
}

/**
 * 确认重置数据库
 */
const confirmResetDatabase = () => {
  // 显示确认对话框
  ElMessageBox.confirm(
    '此操作将删除所有数据并重新初始化数据库，确定要继续吗？\n\n警告：此操作不可恢复！',
    '⚠️ 危险操作确认',
    {
      confirmButtonText: '确定重置',
      cancelButtonText: '取消',
      type: 'error',
      distinguishCancelAndClose: true,
      callback: async (action) => {
        if (action === 'confirm') {
          await resetDatabase()
        }
      }
    }
  )
}

onMounted(() => {
  loadConfig()
  loadLLMConfig()
  loadDatabaseStatus()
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
