import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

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
      // TODO: 调用登录 API
      // const response = await authApi.login(credentials)
      // token.value = response.data.token
      // localStorage.setItem('token', response.data.token)
      // await fetchUserInfo()
      
      // 模拟登录
      token.value = 'mock_token'
      localStorage.setItem('token', token.value)
      user.value = { id: 1, username: 'user', email: 'user@example.com' }
      
      return { success: true }
    } catch (err) {
      error.value = err.response?.data?.message || '登录失败'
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
      // TODO: 调用 API 获取用户信息
      // const userInfo = await authApi.getCurrentUser()
      // user.value = userInfo.data
      
      // 模拟用户信息
      user.value = { id: 1, username: 'user', email: 'user@example.com' }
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
