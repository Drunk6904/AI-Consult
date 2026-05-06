import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { authApi } from '../services/auth'

// 从 localStorage 获取存储的用户信息
const getStoredUser = () => {
  try {
    const storedUser = localStorage.getItem('user')
    return storedUser ? JSON.parse(storedUser) : null
  } catch (e) {
    console.error('解析存储的用户信息失败:', e)
    return null
  }
}

export const useAuthStore = defineStore('auth', () => {
  // State
  const token = ref(localStorage.getItem('token') || '')
  const user = ref(getStoredUser())
  const loading = ref(false)
  const error = ref(null)

  // Getters
  const isAuthenticated = computed(() => !!token.value)

  // Actions
  const login = async (credentials) => {
    loading.value = true
    error.value = null
    
    try {
      const response = await authApi.login(credentials)
      console.log('[Auth Store] 登录响应:', response)
      
      if (response.success) {
        token.value = response.token
        localStorage.setItem('token', token.value)
        user.value = response.user
        // 将用户信息持久化到 localStorage
        localStorage.setItem('user', JSON.stringify(response.user))
        console.log('[Auth Store] 用户信息已存储到 localStorage:', response.user)
        return { success: true }
      } else {
        return { success: false, error: '登录失败' }
      }
    } catch (err) {
      console.error('[Auth Store] 登录错误:', err)
      error.value = err.response?.data?.error || '登录失败'
      return { success: false, error: error.value }
    } finally {
      loading.value = false
    }
  }

  const register = async (userData) => {
    loading.value = true
    error.value = null
    
    try {
      const response = await authApi.register(userData)
      console.log('[Auth Store] 注册响应:', response)
      return { success: true, data: response }
    } catch (err) {
      console.error('[Auth Store] 注册错误:', err)
      error.value = err.response?.data?.error || '注册失败'
      return { success: false, error: error.value, message: error.value }
    } finally {
      loading.value = false
    }
  }

  const guestLogin = async () => {
    loading.value = true
    error.value = null
    
    try {
      token.value = ''
      user.value = null
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      console.log('[Auth Store] 游客登录成功')
      return { success: true }
    } catch (err) {
      console.error('[Auth Store] 游客登录错误:', err)
      error.value = '游客登录失败'
      return { success: false, error: error.value, message: error.value }
    } finally {
      loading.value = false
    }
  }

  const logout = async () => {
    // 清理聊天记录 (动态导入避免循环依赖)
    try {
      const { useChatStore } = await import('./chat')
      const chatStore = useChatStore()
      chatStore.resetStore()
    } catch (err) {
      console.error('[Auth Store] 清理聊天记录失败:', err)
    }
    
    token.value = null
    user.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('user')
    console.log('[Auth Store] 用户已退出登录，localStorage 已清除')
  }

  const fetchUserInfo = async () => {
    if (!token.value) {
      console.log('[Auth Store] 没有 token，跳过获取用户信息')
      return
    }
    
    loading.value = true
    console.log('[Auth Store] 开始获取用户信息...')
    
    try {
      const userInfo = await authApi.getCurrentUser()
      console.log('[Auth Store] 获取用户信息成功:', userInfo)
      // 后端直接返回用户数据，不是 { data: user } 格式
      const userData = userInfo.data || userInfo
      user.value = userData
      // 更新 localStorage 中的用户信息
      localStorage.setItem('user', JSON.stringify(userData))
    } catch (err) {
      console.error('[Auth Store] 获取用户信息失败:', err)
      // 如果是 401 错误，说明 token 过期或无效
      if (err.response?.status === 401) {
        console.log('[Auth Store] Token 无效，清除登录状态')
        token.value = null
        user.value = null
        localStorage.removeItem('token')
        localStorage.removeItem('user')
      }
    } finally {
      loading.value = false
    }
  }
  
  // 初始化时，如果有 token 但没有用户信息，自动获取用户信息
  const initAuth = async () => {
    if (token.value && !user.value) {
      console.log('[Auth Store] 初始化：有 token 但没有用户信息，自动获取')
      await fetchUserInfo()
    }
  }

  return {
    token,
    user,
    loading,
    error,
    isAuthenticated,
    login,
    register,
    guestLogin,
    logout,
    fetchUserInfo,
    initAuth
  }
})
