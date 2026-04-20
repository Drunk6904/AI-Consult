import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { ElMessage } from 'element-plus'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { requiresAuth: false, title: '登录' }
  },
  {
    path: '/',
    name: 'Layout',
    component: () => import('@/layouts/MainLayout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/Dashboard.vue'),
        meta: { requiresAuth: true, requiresAdmin: true, title: '数据洞察' }
      },
      {
        path: 'knowledge',
        name: 'Knowledge',
        component: () => import('@/views/Knowledge.vue'),
        meta: { requiresAuth: true, permission: 'knowledge:view', title: '知识库管理' }
      },
      {
        path: 'document-tasks',
        redirect: '/knowledge'
      },
      {
        path: 'users',
        name: 'Users',
        component: () => import('@/views/Users.vue'),
        meta: { requiresAuth: true, permission: 'user:view', title: '用户管理' }
      },
      {
        path: 'roles',
        name: 'Roles',
        component: () => import('@/views/Roles.vue'),
        meta: { requiresAuth: true, permission: 'role:view', title: '角色管理' }
      },
      {
        path: 'settings',
        name: 'Settings',
        component: () => import('@/views/Settings.vue'),
        meta: { requiresAuth: true, permission: 'settings:view', title: '系统配置' }
      },
      {
        path: 'customer-service',
        name: 'CustomerService',
        component: () => import('@/views/CustomerService.vue'),
        meta: { requiresAuth: true, permission: 'chat:manage', title: '人工客服' }
      },
      {
        path: 'orders',
        name: 'OrderManagement',
        component: () => import('@/views/OrderManagement.vue'),
        meta: { requiresAuth: true, requiresAdmin: true, title: '订单管理' }
      },
      {
        path: 'service-records',
        name: 'ServiceRecordManagement',
        component: () => import('@/views/ServiceRecordManagement.vue'),
        meta: { requiresAuth: true, requiresAdmin: true, title: '服务记录' }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/NotFound.vue')
  }
]

export const router = createRouter({
  history: createWebHistory(),
  routes
})

// 路由守卫 - 增强版
router.beforeEach(async (to, from, next) => {
  const authStore = useAuthStore()
  const token = localStorage.getItem('token')
  
  // 设置页面标题
  document.title = to.meta.title ? `${to.meta.title} - AI 客服管理` : 'AI 客服管理'
  
  // 1. 检查是否需要认证
  if (to.meta.requiresAuth && !token) {
    ElMessage.warning('请先登录')
    next('/login')
    return
  }
  
  // 2. 已登录用户访问登录页，重定向到首页
  if (to.path === '/login' && token) {
    next('/')
    return
  }
  
  // 3. 需要认证的路由，验证用户信息和权限
  if (to.meta.requiresAuth && token) {
    // 如果没有用户信息，先获取
    if (!authStore.user) {
      try {
        await authStore.fetchUserInfo()
      } catch (err) {
        // Token 无效，清除并跳转到登录页
        localStorage.removeItem('token')
        ElMessage.error('登录已过期，请重新登录')
        next('/login')
        return
      }
    }
    
    // 检查是否需要管理员权限
    if (to.meta.requiresAdmin && !authStore.isAdmin) {
      ElMessage.error('没有访问权限')
      next('/dashboard')
      return
    }
    
    // 检查是否有页面权限
    if (to.meta.permission && !authStore.hasPermission(to.meta.permission)) {
      ElMessage.error('没有访问权限')
      next('/dashboard')
      return
    }
  }
  
  next()
})
