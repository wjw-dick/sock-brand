import { createRouter, createWebHashHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../stores/auth'

const Layout = () => import('../layout/AdminLayout.vue')
const ORDER_VIEW_ROLES = ['TENANT_ADMIN', 'OPS', 'SERVICE', 'FINANCE', 'DIST_MGR', 'WAREHOUSE']

const routes = [
  { path: '/login', name: 'login', component: () => import('../views/Login.vue'), meta: { title: '登录' } },
  {
    path: '/platform',
    component: Layout,
    redirect: '/platform/dashboard',
    children: [
      { path: 'dashboard', component: () => import('../views/platform/Dashboard.vue'), meta: { title: '平台看板' } },
      { path: 'tenant', component: () => import('../views/platform/Tenant.vue'), meta: { title: '租户管理' } },
      { path: 'plan', component: () => import('../views/platform/Plan.vue'), meta: { title: '套餐与配额' } },
      { path: 'bill', component: () => import('../views/platform/Bill.vue'), meta: { title: '账单与计费' } },
      { path: 'announcement', component: () => import('../views/platform/Announcement.vue'), meta: { title: '平台公告' } },
      { path: 'audit', component: () => import('../views/platform/Audit.vue'), meta: { title: '平台审计' } },
      { path: 'user', component: () => import('../views/platform/User.vue'), meta: { title: '平台账号' } }
    ]
  },
  {
    path: '/tenant',
    component: Layout,
    redirect: '/tenant/dashboard',
    children: [
      { path: 'dashboard', component: () => import('../views/tenant/Dashboard.vue'), meta: { title: '工作台' } },
      { path: 'product', component: () => import('../views/tenant/product/List.vue'), meta: { title: '商品列表' } },
      { path: 'product/dict', component: () => import('../views/tenant/product/Dict.vue'), meta: { title: '商品字典' } },
      { path: 'product/edit/:id?', component: () => import('../views/tenant/product/Edit.vue'), meta: { title: '商品编辑', activeMenu: '/tenant/product' } },
      { path: 'inquiry', component: () => import('../views/tenant/Inquiry.vue'), meta: { title: 'OEM 询盘' } },
      { path: 'order', component: () => import('../views/tenant/Order.vue'), meta: { title: '订单管理', roles: ORDER_VIEW_ROLES } },
      { path: 'aftersale', component: () => import('../views/tenant/AfterSale.vue'), meta: { title: '售后处理', roles: ORDER_VIEW_ROLES } },
      { path: 'fulfill', component: () => import('../views/tenant/Fulfill.vue'), meta: { title: '发货作业', roles: ORDER_VIEW_ROLES } },
      { path: 'inventory', component: () => import('../views/tenant/Inventory.vue'), meta: { title: '仓库与库存' } },
      { path: 'inventory/check', component: () => import('../views/tenant/InventoryCheck.vue'), meta: { title: '盘点与报损' } },
      { path: 'pricing', component: () => import('../views/tenant/Pricing.vue'), meta: { title: '价格体系' } },
      { path: 'distribution', component: () => import('../views/tenant/Distribution.vue'), meta: { title: '分销渠道' } },
      { path: 'supply', component: () => import('../views/tenant/Supply.vue'), meta: { title: '供应商' } },
      { path: 'member', component: () => import('../views/tenant/Member.vue'), meta: { title: '会员列表' } },
      { path: 'coupon', component: () => import('../views/tenant/Coupon.vue'), meta: { title: '优惠券' } },
      { path: 'activity', component: () => import('../views/tenant/Activity.vue'), meta: { title: '营销活动' } },
      { path: 'cms', component: () => import('../views/tenant/Cms.vue'), meta: { title: '工厂实力' } },
      { path: 'article', component: () => import('../views/tenant/Article.vue'), meta: { title: '文章资讯' } },
      { path: 'mp/account', component: () => import('../views/tenant/mp/Account.vue'), meta: { title: '公众号账号' } },
      { path: 'mp/statistics', component: () => import('../views/tenant/mp/Statistics.vue'), meta: { title: '数据统计' } },
      { path: 'mp/tag', component: () => import('../views/tenant/mp/Tag.vue'), meta: { title: '标签管理' } },
      { path: 'mp/user', component: () => import('../views/tenant/mp/User.vue'), meta: { title: '粉丝管理' } },
      { path: 'mp/message', component: () => import('../views/tenant/mp/Message.vue'), meta: { title: '消息管理' } },
      { path: 'mp/message-template', component: () => import('../views/tenant/mp/Template.vue'), meta: { title: '模版消息' } },
      { path: 'mp/menu', component: () => import('../views/tenant/mp/Menu.vue'), meta: { title: '菜单管理' } },
      { path: 'mp/auto-reply', component: () => import('../views/tenant/mp/AutoReply.vue'), meta: { title: '自动回复' } },
      { path: 'mp/material', component: () => import('../views/tenant/mp/Material.vue'), meta: { title: '素材管理' } },
      { path: 'mp/draft', component: () => import('../views/tenant/mp/Draft.vue'), meta: { title: '图文草稿' } },
      { path: 'mp/free-publish', component: () => import('../views/tenant/mp/Publish.vue'), meta: { title: '发表记录' } },
      { path: 'report', component: () => import('../views/tenant/Report.vue'), meta: { title: '报表中心' } },
      { path: 'system/param', component: () => import('../views/tenant/system/Param.vue'), meta: { title: '全局参数' } },
      { path: 'system/menu', component: () => import('../views/tenant/system/Menu.vue'), meta: { title: '菜单可视化' } },
      { path: 'system/message', component: () => import('../views/tenant/system/Message.vue'), meta: { title: '消息配置' } },
      { path: 'system/sso', component: () => import('../views/tenant/system/Sso.vue'), meta: { title: 'SSO 配置' } },
      { path: 'system/storage', component: () => import('../views/tenant/system/Storage.vue'), meta: { title: '对象存储' } },
      { path: 'system/language', component: () => import('../views/tenant/system/Language.vue'), meta: { title: '多语言' } },
      { path: 'system/user', component: () => import('../views/tenant/system/User.vue'), meta: { title: '用户与角色' } },
      { path: 'system/audit', component: () => import('../views/tenant/system/Audit.vue'), meta: { title: '审计日志' } },
      { path: 'system/entry', component: () => import('../views/tenant/system/Entry.vue'), meta: { title: '多端入口' } }
    ]
  },
  { path: '/', redirect: '/login' },
  { path: '/:pathMatch(.*)*', redirect: '/login' }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  document.title = `${to.meta.title || '控制台'} · 孔雀鸟袜业 SaaS 平台`
  if (to.path === '/login') {
    if (auth.token && auth.user) {
      return auth.isPlatform ? '/platform/dashboard' : '/tenant/dashboard'
    }
    return true
  }
  if (!auth.token) {
    return '/login'
  }
  if (to.path.startsWith('/platform') && !auth.isPlatform) {
    return '/tenant/dashboard'
  }
  if (to.path.startsWith('/tenant') && auth.isPlatform) {
    return '/platform/dashboard'
  }
  const requiredRoles = to.meta.roles as string[] | undefined
  if (requiredRoles) {
    const roles: string[] = Array.isArray(auth.user?.roles) ? auth.user.roles : []
    if (!requiredRoles.some((role) => roles.includes(role))) {
      ElMessage.error('当前角色无订单查看权限')
      return '/tenant/dashboard'
    }
  }
  return true
})

export default router
