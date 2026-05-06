import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/',
    name: 'Home',
    component: () => import('@/views/Home.vue'),
    meta: { requiresAuth: false }
  },
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { requiresAuth: false }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/Register.vue'),
    meta: { requiresAuth: false }
  },
  {
    path: '/user',
    name: 'User',
    component: () => import('@/views/UserCenter.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/chat',
    name: 'Chat',
    component: () => import('@/views/Chat.vue'),
    meta: { requiresAuth: false }
  },
  {
    path: '/customer-service-chat',
    name: 'CustomerServiceChat',
    component: () => import('@/views/CustomerServiceChat.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/history',
    name: 'HistoryList',
    component: () => import('@/views/HistoryList.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/history/:id',
    name: 'HistoryDetail',
    component: () => import('@/views/HistoryDetail.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/my-orders',
    name: 'MyOrders',
    component: () => import('@/views/MyOrders.vue'),
    meta: { requiresAuth: true, title: '我的订单' }
  },
  {
    path: '/my-service-records',
    name: 'MyServiceRecords',
    component: () => import('@/views/MyServiceRecords.vue'),
    meta: { requiresAuth: true, title: '服务记录' }
  }
]

export const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')
  
  if (to.meta.requiresAuth && !token) {
    next('/login')
  } else if ((to.path === '/login' || to.path === '/register') && token) {
    next('/user')
  } else {
    next()
  }
})
