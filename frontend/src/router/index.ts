import { createRouter, createWebHistory, RouteRecordRaw } from 'vue-router'

const routes: RouteRecordRaw[] = [
  {
    path: '/',
    name: 'home',
    component: () => import('@/views/Home.vue'),
    meta: { title: 'ホーム | Home' },
  },
  {
    path: '/detect',
    name: 'detect',
    component: () => import('@/views/Detect.vue'),
    meta: { title: '検出 | Detect' },
  },
  {
    path: '/history',
    name: 'history',
    component: () => import('@/views/History.vue'),
    meta: { title: '履歴 | History' },
  },
  {
    path: '/batch',
    name: 'batch',
    component: () => import('@/views/Batch.vue'),
    meta: { title: 'バッチ処理 | Batch' },
  },
  {
    path: '/camera',
    name: 'camera',
    component: () => import('@/views/Camera.vue'),
    meta: { title: 'リアルタイム検出 | Realtime' },
  },
  {
    path: '/share/:id',
    name: 'share',
    component: () => import('@/views/Share.vue'),
    meta: { title: '共有 | Share' },
  },
  {
    path: '/dashboard',
    name: 'dashboard',
    component: () => import('@/views/Dashboard.vue'),
    meta: { title: 'ダッシュボード | Dashboard' },
  },
  {
    path: '/about',
    name: 'about',
    component: () => import('@/views/About.vue'),
    meta: { title: 'About' },
  },
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/Login.vue'),
    meta: { title: 'Login' },
  },
  {
    path: '/register',
    name: 'register',
    component: () => import('@/views/Register.vue'),
    meta: { title: 'Register' },
  },
  {
    path: '/settings',
    name: 'settings',
    component: () => import('@/views/Settings.vue'),
    meta: { title: '設定' },
  },
  {
    path: '/faq',
    name: 'faq',
    component: () => import('@/views/Faq.vue'),
    meta: { title: 'FAQ' },
  },
  {
    path: '/terms',
    name: 'terms',
    component: () => import('@/views/Terms.vue'),
    meta: { title: '利用規約' },
  },
  {
    path: '/privacy',
    name: 'privacy',
    component: () => import('@/views/Privacy.vue'),
    meta: { title: 'プライバシー' },
  },
  {
    path: '/admin',
    name: 'admin',
    component: () => import('@/views/Admin.vue'),
    meta: { title: '管理画面' },
  },
  {
    path: '/metrics',
    name: 'metrics',
    component: () => import('@/views/Metrics.vue'),
    meta: { title: '性能メトリクス | Metrics', requiresAdmin: true },
  },
  {
    path: '/notices',
    name: 'notices',
    component: () => import('@/views/Notices.vue'),
    meta: { title: 'お知らせ' },
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.afterEach((to) => {
  const title = to.meta?.title as string | undefined
  document.title = title ? `${title} - イチゴ熟度検出` : 'イチゴ熟度検出'
})

export default router
