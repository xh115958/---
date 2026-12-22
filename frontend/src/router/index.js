import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const SiteLayout = () => import('@/layouts/SiteLayout.vue')
const ConsoleLayout = () => import('@/layouts/ConsoleLayout.vue')

const routes = [
  {
    path: '/',
    component: SiteLayout,
    children: [
      { path: '', name: 'home', component: () => import('@/views/Home.vue'), meta: { title: '首页' } },
      { path: 'dishes', name: 'dishes', component: () => import('@/views/DishList.vue'), meta: { title: '找菜' } },
      {
        path: 'dish/:id',
        name: 'dish',
        component: () => import('@/views/DishDetail.vue'),
        meta: { title: '菜品详情' }
      },
      {
        path: 'me',
        name: 'me',
        component: () => import('@/views/Profile.vue'),
        meta: { title: '个人中心', requiresAuth: true }
      },
      {
        path: 'notifications',
        name: 'notifications',
        component: () => import('@/views/Notifications.vue'),
        meta: { title: '消息中心', requiresAuth: true }
      }
    ]
  },
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '登录' }
  },
  {
    path: '/merchant',
    component: ConsoleLayout,
    redirect: '/merchant/dashboard',
    meta: { requiresAuth: true, role: 'merchant' },
    children: [
      {
        path: 'dashboard',
        name: 'merchant-dashboard',
        component: () => import('@/views/merchant/Dashboard.vue'),
        meta: { title: '经营概览', console: 'merchant' }
      },
      {
        path: 'dishes',
        name: 'merchant-dishes',
        component: () => import('@/views/merchant/Dishes.vue'),
        meta: { title: '菜品管理', console: 'merchant' }
      },
      {
        path: 'reviews',
        name: 'merchant-reviews',
        component: () => import('@/views/merchant/Reviews.vue'),
        meta: { title: '评价与回复', console: 'merchant' }
      },
      {
        path: 'workorders',
        name: 'merchant-workorders',
        component: () => import('@/views/console/WorkOrders.vue'),
        meta: { title: '整改工单', console: 'merchant' }
      }
    ]
  },
  {
    path: '/manager',
    component: ConsoleLayout,
    redirect: '/manager/workorders',
    meta: { requiresAuth: true, role: 'manager' },
    children: [
      {
        path: 'workorders',
        name: 'manager-workorders',
        component: () => import('@/views/console/WorkOrders.vue'),
        meta: { title: '食堂整改工单', console: 'manager' }
      }
    ]
  },
  {
    path: '/admin',
    component: ConsoleLayout,
    redirect: '/admin/dashboard',
    meta: { requiresAuth: true, role: 'admin' },
    children: [
      {
        path: 'dashboard',
        name: 'admin-dashboard',
        component: () => import('@/views/admin/Dashboard.vue'),
        meta: { title: '数据看板', console: 'admin' }
      },
      {
        path: 'audit',
        name: 'admin-audit',
        component: () => import('@/views/admin/Audit.vue'),
        meta: { title: '评价审核', console: 'admin' }
      },
      {
        path: 'users',
        name: 'admin-users',
        component: () => import('@/views/admin/Users.vue'),
        meta: { title: '用户管理', console: 'admin' }
      },
      {
        path: 'workorders',
        name: 'admin-workorders',
        component: () => import('@/views/console/WorkOrders.vue'),
        meta: { title: '食安整改工单', console: 'admin' }
      },
      {
        path: 'recommend',
        name: 'admin-recommend',
        component: () => import('@/views/admin/Recommend.vue'),
        meta: { title: '推荐效果评估', console: 'admin' }
      },
      {
        path: 'rbac',
        name: 'admin-rbac',
        component: () => import('@/views/admin/Rbac.vue'),
        meta: { title: '角色权限管理', console: 'admin' }
      },
      {
        path: 'audit-logs',
        name: 'admin-audit-logs',
        component: () => import('@/views/admin/AuditLogs.vue'),
        meta: { title: '操作审计日志', console: 'admin' }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    component: () => import('@/views/NotFound.vue')
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior(to, from, savedPosition) {
    return savedPosition || { top: 0 }
  }
})

router.beforeEach((to) => {
  const user = useUserStore()
  document.title = to.meta.title ? `${to.meta.title} · 食光` : '食光 · 校园菜品评价与推荐'

  if (to.meta.requiresAuth && !user.isLogin) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (to.meta.role && user.isLogin && user.role !== to.meta.role) {
    return user.homePath
  }
  return true
})

export default router