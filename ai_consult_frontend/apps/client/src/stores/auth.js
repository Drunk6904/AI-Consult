import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { authApi } from '../services/auth'

export const useAuthStore = defineStore('auth', () => {
  // State
  const token = ref(localStorage.getItem('token') || '')
  const user = ref(null)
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
  }

  const fetchUserInfo = async () => {
    if (!token.value) return
    
    try {
      const userInfo = await authApi.getCurrentUser()
      user.value = userInfo.data
    } catch (err) {
      console.error('Fetch user info error:', err)
      token.value = null
      localStorage.removeItem('token')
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
