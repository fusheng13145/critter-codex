import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { ElMessage } from 'element-plus'
import { onUnauthorized } from '@/api/token'
import { useAuthStore } from '@/stores/auth'
import AppLayout from '@/layouts/AppLayout.vue'

/**
 * 路由表：A 的外壳与通用页面 + B 的 P02/P04/P06 页面 + C 的占位页。
 * 占位页不是"空壳"：它带着归属人与契约路径，C 接手时只换组件、不动路由与权限。
 */

declare module 'vue-router' {
  interface RouteMeta {
    title?: string
    /** 需要的菜单码，与后端 LoginUser.menus 对应 */
    menu?: string
    public?: boolean
    owner?: string
  }
}

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/LoginView.vue'),
    meta: { title: '登录 / 注册', public: true },
  },
  {
    path: '/p/:code',
    name: 'public-animal',
    component: () => import('@/views/archive/PublicAnimalView.vue'),
    meta: { title: '公开档案', public: true, owner: 'B' },
  },
  {
    path: '/',
    component: AppLayout,
    children: [
      {
        path: '',
        name: 'home',
        component: () => import('@/views/HomeView.vue'),
        meta: { title: '工作台', menu: 'home' },
      },
      {
        path: 'stats',
        name: 'stats',
        component: () => import('@/views/StatsView.vue'),
        meta: { title: '数据统计', menu: 'stats' },
      },
      {
        path: 'admin',
        name: 'admin',
        component: () => import('@/views/AdminView.vue'),
        meta: { title: '后台管理', menu: 'admin' },
      },
      {
        path: 'me',
        name: 'profile',
        component: () => import('@/views/ProfileView.vue'),
        meta: { title: '个人中心', menu: 'me' },
      },
      // ---- B 域页面：P02 档案中心 / P04 资金 / P06 上报与工单 ----
      {
        path: 'animals',
        name: 'animals',
        component: () => import('@/views/archive/AnimalsView.vue'),
        meta: { title: '生物档案', menu: 'archive', owner: 'B' },
      },
      {
        path: 'animals/:id',
        name: 'animal-detail',
        component: () => import('@/views/archive/AnimalDetailView.vue'),
        meta: { title: '档案详情', menu: 'archive', owner: 'B' },
      },
      {
        path: 'groups',
        name: 'groups',
        component: () => import('@/views/archive/GroupsView.vue'),
        meta: { title: '群体档案', menu: 'archive', owner: 'B' },
      },
      {
        path: 'media',
        name: 'media-queue',
        component: () => import('@/views/archive/MediaQueueView.vue'),
        meta: { title: '素材审核', menu: 'archive', owner: 'B', adminOnly: true },
      },
      {
        path: 'species',
        name: 'species',
        component: () => import('@/views/archive/SpeciesView.vue'),
        meta: { title: '物种名录', menu: 'archive', owner: 'B' },
      },
      {
        path: 'points',
        name: 'points',
        component: () => import('@/views/archive/PointManageView.vue'),
        meta: { title: '点位维护', menu: 'archive', owner: 'B', adminOnly: true },
      },
      {
        path: 'patrols',
        name: 'patrols',
        component: () => import('@/views/archive/PatrolView.vue'),
        meta: { title: '巡查记录', menu: 'archive', owner: 'B', adminOnly: true },
      },
      {
        path: 'adopt',
        name: 'adopt',
        component: () => import('@/views/AdoptView.vue'),
        meta: { title: '认养专区', menu: 'adopt', owner: 'C' },
      },
      {
        path: 'adopt/plans',
        name: 'plan-manage',
        component: () => import('@/views/adopt/PlanManageView.vue'),
        meta: { title: '认养方案配置', menu: 'adopt', owner: 'C', adminOnly: true },
      },
      {
        path: 'adopt/handovers',
        name: 'handovers',
        component: () => import('@/views/adopt/HandoverView.vue'),
        meta: { title: '领养回访', menu: 'adopt', owner: 'C', adminOnly: true },
      },
      {
        path: 'adopt/:no/benefits',
        name: 'adoption-benefits',
        component: () => import('@/views/adopt/AdoptionBenefitsView.vue'),
        meta: { title: '认养人专属页', menu: 'adopt', owner: 'C' },
      },
      {
        path: 'adoption-requests',
        name: 'adoption-requests',
        component: () => import('@/views/AdoptionRequestsView.vue'),
        meta: { title: '领养申请与回访', menu: 'adopt', owner: 'C' },
      },
      {
        path: 'adopt/:no',
        name: 'adoption-detail',
        component: () => import('@/views/AdoptionDetailView.vue'),
        meta: { title: '认养详情', menu: 'adopt', owner: 'C' },
      },
      {
        path: 'adopt/:no/certificate',
        name: 'adoption-certificate',
        component: () => import('@/views/AdoptionCertificateView.vue'),
        meta: { title: '电子认养证书', menu: 'adopt', owner: 'C' },
      },
      {
        path: 'report',
        name: 'report',
        component: () => import('@/views/rescue/ReportView.vue'),
        meta: { title: '救助上报', menu: 'report', owner: 'B' },
      },
      {
        path: 'report/mine',
        name: 'report-mine',
        component: () => import('@/views/rescue/MyReportsView.vue'),
        meta: { title: '我的上报', menu: 'report', owner: 'B' },
      },
      {
        path: 'orders',
        name: 'orders',
        component: () => import('@/views/rescue/OrdersView.vue'),
        meta: { title: '工单看板', menu: 'report', owner: 'B', adminOnly: true },
      },
      {
        // 后端菜单仍下发 /fund，旧入口统一跳到 /projects，避免维护两套路由
        path: 'fund',
        name: 'fund',
        redirect: { name: 'projects' },
      },
      {
        path: 'projects',
        name: 'projects',
        component: () => import('@/views/fund/ProjectsView.vue'),
        meta: { title: '募捐项目', menu: 'fund', owner: 'B' },
      },
      {
        path: 'donations',
        name: 'donations',
        component: () => import('@/views/fund/DonationReviewView.vue'),
        meta: { title: '捐赠核对', menu: 'fund', owner: 'B' },
      },
      {
        path: 'projects/:id',
        name: 'project-detail',
        component: () => import('@/views/fund/ProjectDetailView.vue'),
        meta: { title: '项目详情', menu: 'fund', owner: 'B' },
      },
      {
        path: 'projects/:id/settlement',
        name: 'project-settlement',
        component: () => import('@/views/fund/SettlementView.vue'),
        meta: { title: '结项公示', menu: 'fund', owner: 'B', public: true },
      },
      {
        path: 'ledger',
        name: 'ledger',
        component: () => import('@/views/fund/LedgerView.vue'),
        meta: { title: '资金台账', menu: 'fund', owner: 'B' },
      },
      {
        path: 'expenses',
        name: 'expenses',
        component: () => import('@/views/fund/ExpensesView.vue'),
        meta: { title: '支出复核', menu: 'fund', owner: 'B' },
      },
      {
        path: 'medical',
        name: 'medical',
        component: () => import('@/views/MedicalView.vue'),
        meta: { title: '医疗协作', menu: 'medical', owner: 'C' },
      },
      {
        path: 'medical/plans',
        name: 'care-plans',
        component: () => import('@/views/care/CarePlanView.vue'),
        meta: { title: '疫苗与用药计划', menu: 'medical', owner: 'C' },
      },
      {
        path: 'schedule',
        name: 'volunteer-schedule',
        component: () => import('@/views/volunteer/ShiftView.vue'),
        meta: { title: '志愿排班', menu: 'volunteer', owner: 'C' },
      },
      {
        path: 'tnr',
        name: 'tnr',
        component: () => import('@/views/tnr/TnrBoardView.vue'),
        meta: { title: 'TNR 全链路', menu: 'medical', owner: 'C' },
      },
      {
        path: 'tasks',
        name: 'tasks',
        component: () => import('@/views/volunteer/TaskBoardView.vue'),
        meta: { title: '志愿任务', menu: 'volunteer', owner: 'C' },
      },
      {
        path: 'messages',
        name: 'messages',
        component: () => import('@/views/MessageView.vue'),
        meta: { title: '消息中心', menu: 'content', owner: 'C' },
      },
      {
        path: 'notices',
        name: 'notices',
        component: () => import('@/views/NoticeListView.vue'),
        meta: { title: '校园公告', menu: 'notice', owner: 'C' },
      },
      {
        path: 'notices/:id',
        name: 'notice-detail',
        component: () => import('@/views/NoticeDetailView.vue'),
        meta: { title: '公告详情', menu: 'notice', owner: 'C' },
      },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    component: () => import('@/views/NotFoundView.vue'),
    meta: { title: '页面不存在', public: true },
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 }),
})

router.beforeEach(async (to) => {
  const auth = useAuthStore()

  if (to.meta.public) {
    if (to.name === 'login' && auth.isLoggedIn) {
      return { name: 'home' }
    }
    return true
  }

  if (!auth.bootstrapped) {
    const restored = await auth.restore()
    if (!restored) {
      return { name: 'login', query: { redirect: to.fullPath } }
    }
  }

  const menu = to.meta.menu
  if (menu && !auth.hasMenu(menu)) {
    ElMessage.warning('当前身份没有该菜单权限')
    return { name: 'home' }
  }
  if (to.meta.adminOnly && !auth.isAdmin) {
    ElMessage.warning('该页面仅管理员可访问')
    return { name: 'home' }
  }
  return true
})

router.afterEach((to) => {
  document.title = to.meta.title ? `${to.meta.title} · 青檐万灵册` : '青檐万灵册'
})

// 刷新令牌也失效时，统一回登录页并保留原路径（在这里注册，避免 store 与 router 循环依赖）
onUnauthorized(() => {
  const auth = useAuthStore()
  auth.clear()
  const current = router.currentRoute.value
  if (current.name !== 'login') {
    router.replace({ name: 'login', query: { redirect: current.fullPath } })
  }
})

export default router
