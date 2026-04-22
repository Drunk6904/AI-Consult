<template>
  <el-container class="layout-container">
    <el-aside 
      :width="isCollapsed ? '80px' : '240px'" 
      class="sidebar"
      :class="{ collapsed: isCollapsed }"
    >
      <div class="sidebar-header">
        <div class="logo-container">
          <div class="logo-icon">
            <svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
              <path d="M12 2L2 7L12 12L22 7L12 2Z" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
              <path d="M2 17L12 22L22 17" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
              <path d="M2 12L12 17L22 12" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
            </svg>
          </div>
          <transition name="fade">
            <span v-if="!isCollapsed" class="logo-text">AI 客服中心</span>
          </transition>
        </div>
        <button class="collapse-btn" @click="toggleCollapse">
          <el-icon :size="18">
            <component :is="isCollapsed ? 'Expand' : 'Fold'" />
          </el-icon>
        </button>
      </div>
      
      <nav class="sidebar-nav">
        <div class="nav-section">
          <transition name="fade">
            <span v-if="!isCollapsed" class="nav-section-title">主菜单</span>
          </transition>
          <ul class="nav-list">
            <li 
              v-for="item in mainMenuItems" 
              :key="item.path"
              class="nav-item"
              :class="{ active: isActive(item.path) }"
              @click="navigateTo(item.path)"
            >
              <div class="nav-item-content">
                <div class="nav-icon">
                  <component :is="item.icon" />
                </div>
                <transition name="fade">
                  <span v-if="!isCollapsed" class="nav-text">{{ item.title }}</span>
                </transition>
              </div>
              <transition name="fade">
                <span v-if="!isCollapsed && item.badge" class="nav-badge">{{ item.badge }}</span>
              </transition>
            </li>
          </ul>
        </div>
        
        <div class="nav-section">
          <transition name="fade">
            <span v-if="!isCollapsed" class="nav-section-title">系统管理</span>
          </transition>
          <ul class="nav-list">
            <li 
              v-for="item in systemMenuItems" 
              :key="item.path"
              class="nav-item"
              :class="{ active: isActive(item.path) }"
              @click="navigateTo(item.path)"
            >
              <div class="nav-item-content">
                <div class="nav-icon">
                  <component :is="item.icon" />
                </div>
                <transition name="fade">
                  <span v-if="!isCollapsed" class="nav-text">{{ item.title }}</span>
                </transition>
              </div>
            </li>
          </ul>
        </div>
      </nav>
      
      <div class="sidebar-footer">
        <div class="user-card" :class="{ collapsed: isCollapsed }">
          <el-avatar :size="isCollapsed ? 36 : 40" class="user-avatar">
            {{ username.charAt(0).toUpperCase() }}
          </el-avatar>
          <transition name="fade">
            <div v-if="!isCollapsed" class="user-info">
              <div class="user-name">{{ username }}</div>
              <div class="user-role">管理员</div>
            </div>
          </transition>
        </div>
      </div>
    </el-aside>
    
    <el-container class="main-container">
      <el-header class="header">
        <div class="header-left">
          <button class="mobile-menu-btn" @click="toggleMobileMenu">
            <el-icon :size="20"><Menu /></el-icon>
          </button>
          <div class="breadcrumb-container">
            <el-icon class="breadcrumb-icon"><HomeFilled /></el-icon>
            <span class="breadcrumb-text">{{ currentPage }}</span>
          </div>
        </div>
        
        <div class="header-center">
          <div class="search-box">
            <el-input
              v-model="searchQuery"
              placeholder="搜索功能..."
              prefix-icon="Search"
              clearable
              size="default"
            />
          </div>
        </div>
        
        <div class="header-right">
          <div class="header-actions">
            <el-tooltip content="刷新" placement="bottom">
              <button class="action-btn" @click="refreshPage">
                <el-icon :size="18"><Refresh /></el-icon>
              </button>
            </el-tooltip>
            
            <el-tooltip content="全屏" placement="bottom">
              <button class="action-btn" @click="toggleFullscreen">
                <el-icon :size="18"><FullScreen /></el-icon>
              </button>
            </el-tooltip>
            
            <el-badge :value="notificationCount" :hidden="notificationCount === 0" :max="99">
              <el-tooltip content="通知" placement="bottom">
                <button class="action-btn">
                  <el-icon :size="18"><Bell /></el-icon>
                </button>
              </el-tooltip>
            </el-badge>
          </div>
          
          <el-divider direction="vertical" class="header-divider" />
          
          <el-dropdown @command="handleCommand" trigger="click">
            <div class="user-dropdown-trigger">
              <el-avatar :size="36" class="header-avatar">
                {{ username.charAt(0).toUpperCase() }}
              </el-avatar>
              <el-icon class="dropdown-arrow"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu class="user-dropdown-menu">
                <div class="dropdown-header">
                  <div class="dropdown-user-name">{{ username }}</div>
                  <div class="dropdown-user-email">{{ userEmail }}</div>
                </div>
                <el-dropdown-item command="profile">
                  <el-icon><User /></el-icon>
                  个人中心
                </el-dropdown-item>
                <el-dropdown-item command="settings">
                  <el-icon><Setting /></el-icon>
                  账户设置
                </el-dropdown-item>
                <el-dropdown-item divided command="logout">
                  <el-icon><SwitchButton /></el-icon>
                  退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>
      
      <el-main class="main-content">
        <transition name="page-fade" mode="out-in">
          <router-view />
        </transition>
      </el-main>
      
      <div class="main-footer">
        <span>AI 智能客服系统 © 2024</span>
        <span class="footer-version">v1.0.0</span>
      </div>
    </el-container>
    
    <div 
      v-if="isMobileMenuOpen" 
      class="mobile-overlay"
      @click="closeMobileMenu"
    />
  </el-container>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessageBox, ElMessage } from 'element-plus'
import { 
  DataAnalysis, Document, ShoppingCart, Tickets, Service, 
  User, Setting, Menu, Refresh, FullScreen, Bell, 
  ArrowDown, HomeFilled, SwitchButton, Expand, Fold
} from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()

const isCollapsed = ref(false)
const isMobileMenuOpen = ref(false)
const searchQuery = ref('')
const notificationCount = ref(0)
const isFullscreen = ref(false)

const mainMenuItems = [
  { path: '/dashboard', title: '数据洞察', icon: DataAnalysis },
  { path: '/knowledge', title: '知识库管理', icon: Document },
  { path: '/orders', title: '订单管理', icon: ShoppingCart },
  { path: '/service-records', title: '服务记录', icon: Tickets },
  { path: '/customer-service', title: '人工客服', icon: Service, badge: '' },
]

const systemMenuItems = [
  { path: '/users', title: '用户管理', icon: User },
  { path: '/roles', title: '角色管理', icon: Setting },
  { path: '/settings', title: '系统配置', icon: Setting },
]

const activeMenu = computed(() => route.path)
const currentPage = computed(() => route.meta.title || '首页')
const username = computed(() => authStore.user?.username || '管理员')
const userEmail = computed(() => authStore.user?.email || 'admin@example.com')

const isActive = (path) => route.path === path

const navigateTo = (path) => {
  router.push(path)
  closeMobileMenu()
}

const toggleCollapse = () => {
  isCollapsed.value = !isCollapsed.value
}

const toggleMobileMenu = () => {
  isMobileMenuOpen.value = !isMobileMenuOpen.value
}

const closeMobileMenu = () => {
  isMobileMenuOpen.value = false
}

const refreshPage = () => {
  window.location.reload()
}

const toggleFullscreen = () => {
  if (!document.fullscreenElement) {
    document.documentElement.requestFullscreen()
    isFullscreen.value = true
  } else {
    document.exitFullscreen()
    isFullscreen.value = false
  }
}

const handleCommand = (command) => {
  if (command === 'logout') {
    ElMessageBox.confirm('确认退出登录吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }).then(async () => {
      await authStore.logout()
      router.push('/login')
    })
  } else if (command === 'profile') {
    router.push('/profile')
  } else if (command === 'settings') {
    router.push('/settings')
  }
}

const handleResize = () => {
  if (window.innerWidth < 768) {
    isCollapsed.value = true
  }
}

onMounted(() => {
  handleResize()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
})
</script>

<style scoped>
@import url('https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&family=Plus+Jakarta+Sans:wght@500;600;700&display=swap');

.layout-container {
  height: 100vh;
  overflow: hidden;
  background: #f8fafc;
}

.sidebar {
  background: linear-gradient(180deg, #1e1b4b 0%, #312e81 100%);
  display: flex;
  flex-direction: column;
  transition: width 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  position: relative;
  z-index: 100;
  overflow: hidden;
}

.sidebar.collapsed {
  width: 80px;
}

.sidebar-header {
  height: 64px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 16px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
}

.logo-container {
  display: flex;
  align-items: center;
  gap: 12px;
  overflow: hidden;
}

.logo-icon {
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%);
  border-radius: 10px;
  color: white;
  flex-shrink: 0;
}

.logo-icon svg {
  width: 20px;
  height: 20px;
}

.logo-text {
  font-family: 'Plus Jakarta Sans', sans-serif;
  font-size: 18px;
  font-weight: 700;
  color: white;
  white-space: nowrap;
}

.collapse-btn {
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, 0.1);
  border: none;
  border-radius: 8px;
  color: #c7d2fe;
  cursor: pointer;
  transition: all 0.2s ease;
}

.collapse-btn:hover {
  background: rgba(255, 255, 255, 0.2);
  color: white;
}

.sidebar-nav {
  flex: 1;
  padding: 16px 12px;
  overflow-y: auto;
  overflow-x: hidden;
}

.nav-section {
  margin-bottom: 24px;
}

.nav-section-title {
  font-size: 11px;
  font-weight: 600;
  color: #a5b4fc;
  text-transform: uppercase;
  letter-spacing: 0.5px;
  padding: 0 12px;
  margin-bottom: 8px;
  display: block;
}

.nav-list {
  list-style: none;
  padding: 0;
  margin: 0;
}

.nav-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 12px;
  height: 44px;
  border-radius: 10px;
  cursor: pointer;
  transition: all 0.2s ease;
  margin-bottom: 4px;
}

.nav-item:hover {
  background: rgba(255, 255, 255, 0.1);
}

.nav-item.active {
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%);
  box-shadow: 0 4px 12px rgba(99, 102, 241, 0.4);
}

.nav-item-content {
  display: flex;
  align-items: center;
  gap: 12px;
  overflow: hidden;
}

.nav-icon {
  width: 20px;
  height: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #c7d2fe;
  flex-shrink: 0;
}

.nav-item.active .nav-icon {
  color: white;
}

.nav-text {
  font-size: 14px;
  font-weight: 500;
  color: #c7d2fe;
  white-space: nowrap;
}

.nav-item.active .nav-text {
  color: white;
}

.nav-badge {
  background: #ef4444;
  color: white;
  font-size: 11px;
  font-weight: 600;
  padding: 2px 8px;
  border-radius: 10px;
  min-width: 20px;
  text-align: center;
}

.sidebar-footer {
  padding: 16px;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
}

.user-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  background: rgba(255, 255, 255, 0.1);
  border-radius: 12px;
  transition: all 0.2s ease;
}

.user-card.collapsed {
  padding: 8px;
  justify-content: center;
}

.user-avatar {
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%);
  color: white;
  font-weight: 600;
  flex-shrink: 0;
}

.user-info {
  overflow: hidden;
}

.user-name {
  font-size: 14px;
  font-weight: 600;
  color: white;
  white-space: nowrap;
}

.user-role {
  font-size: 12px;
  color: #a5b4fc;
}

.main-container {
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.header {
  height: 64px;
  background: white;
  border-bottom: 1px solid #e2e8f0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);
}

.header-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.mobile-menu-btn {
  display: none;
  width: 40px;
  height: 40px;
  align-items: center;
  justify-content: center;
  background: #f1f5f9;
  border: none;
  border-radius: 10px;
  cursor: pointer;
  color: #64748b;
}

.breadcrumb-container {
  display: flex;
  align-items: center;
  gap: 8px;
}

.breadcrumb-icon {
  color: #6366f1;
}

.breadcrumb-text {
  font-size: 15px;
  font-weight: 600;
  color: #1e293b;
}

.header-center {
  flex: 1;
  max-width: 400px;
  margin: 0 24px;
}

.search-box :deep(.el-input__wrapper) {
  background: #f1f5f9;
  border: none;
  border-radius: 10px;
  box-shadow: none;
}

.search-box :deep(.el-input__wrapper:hover),
.search-box :deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 2px rgba(99, 102, 241, 0.2);
}

.header-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 4px;
}

.action-btn {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: transparent;
  border: none;
  border-radius: 10px;
  cursor: pointer;
  color: #64748b;
  transition: all 0.2s ease;
}

.action-btn:hover {
  background: #f1f5f9;
  color: #6366f1;
}

.header-divider {
  height: 24px;
  margin: 0 8px;
}

.user-dropdown-trigger {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 4px;
  border-radius: 12px;
  transition: all 0.2s ease;
}

.user-dropdown-trigger:hover {
  background: #f1f5f9;
}

.header-avatar {
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%);
  color: white;
  font-weight: 600;
}

.dropdown-arrow {
  color: #94a3b8;
  transition: transform 0.2s ease;
}

.user-dropdown-trigger:hover .dropdown-arrow {
  transform: rotate(180deg);
}

.dropdown-header {
  padding: 12px 16px;
  border-bottom: 1px solid #e2e8f0;
}

.dropdown-user-name {
  font-weight: 600;
  color: #1e293b;
}

.dropdown-user-email {
  font-size: 12px;
  color: #64748b;
}

.main-content {
  flex: 1;
  padding: 24px;
  overflow-y: auto;
  background: #f8fafc;
}

.main-footer {
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  font-size: 12px;
  color: #94a3b8;
  background: white;
  border-top: 1px solid #e2e8f0;
}

.footer-version {
  background: #f1f5f9;
  padding: 2px 8px;
  border-radius: 4px;
}

.mobile-overlay {
  display: none;
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  z-index: 99;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

.page-fade-enter-active,
.page-fade-leave-active {
  transition: all 0.3s ease;
}

.page-fade-enter-from {
  opacity: 0;
  transform: translateY(10px);
}

.page-fade-leave-to {
  opacity: 0;
  transform: translateY(-10px);
}

@media (max-width: 1024px) {
  .header-center {
    display: none;
  }
}

@media (max-width: 768px) {
  .sidebar {
    position: fixed;
    left: -240px;
    top: 0;
    bottom: 0;
    width: 240px;
    z-index: 1000;
    transition: left 0.3s ease;
  }
  
  .sidebar.collapsed {
    left: -80px;
    width: 240px;
  }
  
  .mobile-menu-btn {
    display: flex;
  }
  
  .mobile-overlay {
    display: block;
  }
  
  .header {
    padding: 0 16px;
  }
  
  .main-content {
    padding: 16px;
  }
}
</style>
