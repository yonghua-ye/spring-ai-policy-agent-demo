import { createRouter, createWebHistory } from 'vue-router'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', name: 'chat', component: () => import('../views/ChatView.vue'), meta: { title: '政策问答' } },
    { path: '/admin', name: 'admin', component: () => import('../views/AdminView.vue'), meta: { title: '管理后台' } },
  ],
})

router.beforeEach((to) => {
  document.title = (to.meta.title as string) || '政策智能问答'
})

export default router
