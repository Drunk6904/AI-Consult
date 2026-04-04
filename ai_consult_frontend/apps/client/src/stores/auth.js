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

  const logout = () => {
    token.value = null
    user.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('user')
    console.log('[Auth Store] 用户已退出登录，localStorage 已清除')
  }

  const fetchUserInfo = async () => {
    if (!token.value) return
    
    try {
      const userInfo = await authApi.getCurrentUser()
      user.value = userInfo.data
      // 更新 localStorage 中的用户信息
      localStorage.setItem('user', JSON.stringify(userInfo.data))
    } catch (err) {
      console.error('Fetch user info error:', err)
      token.value = null
      user.value = null
      localStorage.removeItem('token')
      localStorage.removeItem('user')
    }
  }

  return {
    token,
    user,
    loading,
    error,
    isAuthenticated,
    login,
    logout,
    fetchUserInfo
  }
})
