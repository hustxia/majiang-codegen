import { createRouter, createWebHistory } from 'vue-router'

// 落地页：登录后进入代码生成
const HOME_PATH = '/gen/table'

export const constantRoutes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/index.vue'),
    meta: { title: '登录' },
    hidden: true
  },
  {
    path: '/403',
    name: 'Forbidden',
    component: () => import('@/views/error-page/403.vue'),
    meta: { title: '403' },
    hidden: true
  },
  {
    path: '/404',
    name: 'NotFound',
    component: () => import('@/views/error-page/404.vue'),
    meta: { title: '404' },
    hidden: true
  },
  // 根路径直接跳代码生成首页（业务路由全部由 /auth/routers 动态注册）
  { path: '/', redirect: HOME_PATH, hidden: true }
  // 注：全量兜底 404 不在此注册。登录后动态路由由 permission.js 的 generateRoutes
  // 在「业务路由之后」追加唯一的 catch-all（见 store/modules/permission.js），
  // 保证它最后注册、且由守卫区分 404 / 403，避免双 catch-all 因注册顺序导致的脆弱假设。
]

export { HOME_PATH }

const createAppRouter = () => createRouter({
  history: createWebHistory(),
  scrollBehavior: () => ({ y: 0 }),
  routes: constantRoutes
})

const router = createAppRouter()

// 重置路由（登出时使用）
// vue-router 4 不再暴露 matcher，改为逐个移除动态注册的命名路由；
// 匿名目录路由只负责 redirect，残留不影响再登录后的菜单注册。
export function resetRouter() {
  const constantPaths = new Set(constantRoutes.map(r => r.path))
  router.getRoutes().forEach(route => {
    if (!constantPaths.has(route.path) && route.name && router.hasRoute(route.name)) {
      router.removeRoute(route.name)
    }
  })
}

export default router
