import { defineStore } from 'pinia'
import { ref } from 'vue'
import { customerServiceApi } from '@/services/customerService'

export const useCustomerServiceStore = defineStore('customerService', () => {
  // State
  const pendingRequests = ref([])
  const userRecords = ref([])
  const loading = ref(false)
  const error = ref(null)
  
  // Actions
  const fetchPendingRequests = async () => {
    loading.value = true
    error.value = null
    try {
      const response = await customerServiceApi.getPendingRequests()
      pendingRequests.value = response.data || []
    } catch (err) {
      error.value = err.message
      console.error('获取待处理请求失败:', err)
    } finally {
      loading.value = false
    }
  }
  
  const grabRequest = async (recordId) => {
    loading.value = true
    error.value = null
    try {
      const response = await customerServiceApi.grabRequest(recordId)
      await fetchPendingRequests()
      return { success: true, data: response.data }
    } catch (err) {
      error.value = err.message
      return { success: false, error: err.message }
    } finally {
      loading.value = false
    }
  }
  
  const fetchUserRecords = async () => {
    loading.value = true
    error.value = null
    try {
      const response = await customerServiceApi.getUserRecords()
      userRecords.value = response.data || []
    } catch (err) {
      error.value = err.message
      console.error('获取用户记录失败:', err)
    } finally {
      loading.value = false
    }
  }
  
  return {
    // State
    pendingRequests,
    userRecords,
    loading,
    error,
    
    // Actions
    fetchPendingRequests,
    grabRequest,
    fetchUserRecords
  }
})
