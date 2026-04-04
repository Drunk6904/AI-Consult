import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { authApi } from '@/services/auth'

export const useAuthStore = defineStore('auth', () => {
  // State
  const token = ref(localStorage.getItem('token') || '')
  const user = ref(null)
  const roles = ref([])
  const permissions = ref([])
  const loading = ref(false)
  const error = ref(null)

  // Getters
  const isAuthenticated = computed(() => !!token.value)
  const isAdmin = computed(() => {
    return roles.value.some(r => r.code === 'ADMIN')
  })
  
  const hasPermission = computed(() => (permissionCode) => {
    if (isAdmin.value) return true
    return permissions.value.some(p => p.code === permissionCode)
  })

  // Actions
  const login = async (credentials) => {
    loading.value = true
    error.value = null
    
    try {
      const response = await authApi.login(credentials)
      token.value = response.data.token
      localStorage.setItem('token', response.data.token)
      
      // 获取用户信息
      await fetchUserInfo()
      
      return { success: true }
    } catch (err) {
      error.value = err.response?.data?.message || '登录失败'
      return { success: false, error: error.value }
    } finally {
      loading.value = false
    }
  }

  const logout = async () => {
    try {
      await authApi.logout()
    } catch (err) {
      console.error('Logout error:', err)
    } finally {
      token.value = null
      user.value = null
      roles.value = []
      permissions.value = []
      localStorage.removeItem('token')
    }
  }

  const fetchUserInfo = async () => {
    if (!token.value) return
    
    try {
      const userInfo = await authApi.getCurrentUser()
      user.value = userInfo.data
      roles.value = userInfo.data.roles || []
      permissions.value = userInfo.data.permissions || []
    } catch (err) {
      console.error('Fetch user info error:', err)
      // Token 无效，清除本地存储
      token.value = null
      localStorage.removeItem('token')
    }
  }

  const refreshToken = async () => {
    try {
      const response = await authApi.refreshToken()
      token.value = response.data.token
      localStorage.setItem('token', response.data.token)
      return true
    } catch (err) {
      console.error('Refresh token error:', err)
      await logout()
      return false
    }
  }

  return {
    // State
    token,
    user,
    roles,
    permissions,
    loading,
    error,
    
    // Getters
    isAuthenticated,
    isAdmin,
    hasPermission,
    
    // Actions
    login,
    logout,
    fetchUserInfo,
    refreshToken
  }
})
