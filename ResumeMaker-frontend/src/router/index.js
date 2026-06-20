import { createRouter, createWebHistory } from 'vue-router'
import store from '@/store'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/LoginView.vue')
  },
  {
    path: '/register',
    name: 'register',
    component: () => import('@/views/RegisterView.vue')
  },
  {
    path: '/',
    component: () => import('@/views/layout/LayoutView.vue'),
    children: [
      {
        path: '',
        name: 'home',
        component: () => import('@/views/HomeView.vue')
      },
      {
        path: 'templates',
        name: 'templates',
        component: () => import('@/views/TemplateView.vue')
      },
      {
        path: 'editor/:id',
        name: 'editor',
        component: () => import('@/views/editor/EditorView.vue')
      },
      {
        path: 'parse',
        name: 'parse',
        component: () => import('@/views/ParseView.vue')
      }
    ]
  },
  {
    path: '/admin',
    component: () => import('@/views/admin/AdminLayout.vue'),
    children: [
      { path: '', redirect: '/admin/templates' },
      { path: 'templates', name: 'adminTemplates', component: () => import('@/views/admin/TemplateManage.vue') },
      { path: 'users', name: 'adminUsers', component: () => import('@/views/admin/UserManage.vue') },
      { path: 'parse-tasks', name: 'adminParseTasks', component: () => import('@/views/admin/ParseTaskManage.vue') }
    ]
  }
]

const router = createRouter({
  history: createWebHistory('/'),
  routes
})

router.beforeEach((to, from, next) => {
  const token = store.state.user.token
  if (to.path !== '/login' && to.path !== '/register' && !token) {
    next('/login')
  } else {
    next()
  }
})

export default router
