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
    // 检查是否有 ADMIN 或 SUPER_ADMIN 角色
    return roles.value.some(r => r.code === 'ADMIN' || r.code === 'SUPER_ADMIN')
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
      console.log('登录响应:', response)
      console.log('response.data:', response.data)

      // 后端返回的格式可能是 response.data 或者 response.data.data
      const responseData = response.data || response
      const loginToken = responseData.token || responseData.data?.token

      if (!loginToken) {
        throw new Error('登录响应中未找到 token')
      }

      token.value = loginToken
      localStorage.setItem('token', loginToken)

      // 获取用户信息
      await fetchUserInfo()

      return { success: true }
    } catch (err) {
      console.error('登录错误:', err)
      error.value = err.response?.data?.message || err.message || '登录失败'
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
      console.log('用户信息响应:', userInfo)
      console.log('userInfo.data:', userInfo?.data)

      // 后端直接返回数据，没有嵌套在 data 中
      const userData = userInfo || userInfo?.data
      user.value = userData
      roles.value = userData?.roles || []
      permissions.value = userData?.permissions || []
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
