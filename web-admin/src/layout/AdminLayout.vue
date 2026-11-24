<template>
  <div class="shell">
    <aside class="sidebar" :class="{ collapsed }">
      <div class="brand" @click="router.push(auth.isPlatform ? '/platform/dashboard' : '/tenant/dashboard')">
        <div class="brand-mark"><img :src="assetBase + 'brand-mark.png'" alt="孔雀鸟" /></div>
        <div v-if="!collapsed" class="brand-text">
          <strong>孔雀鸟 SaaS</strong>
          <span>袜业品牌数字化平台</span>
        </div>
      </div>
      <el-scrollbar class="menu-scroll">
        <el-menu
          :default-active="activeMenu"
          :collapse="collapsed"
          :collapse-transition="false"
          background-color="#0b1f24"
          text-color="#b9c5da"
          active-text-color="#ffffff"
          router
        >
          <template v-for="item in menus" :key="item.path || item.name">
            <el-sub-menu v-if="item.children && item.children.length" :index="item.path || item.name">
              <template #title>
                <el-icon><component :is="safeIcon(item.icon)" /></el-icon>
                <span>{{ item.name }}</span>
              </template>
              <el-menu-item v-for="child in item.children" :key="child.path" :index="child.path">
                <el-icon><component :is="safeIcon(child.icon)" /></el-icon>
                <span>{{ child.name }}</span>
              </el-menu-item>
            </el-sub-menu>
            <el-menu-item v-else :index="item.path">
              <el-icon><component :is="safeIcon(item.icon)" /></el-icon>
              <template #title>{{ item.name }}</template>
            </el-menu-item>
          </template>
        </el-menu>
      </el-scrollbar>
      <div v-if="!collapsed" class="sidebar-foot">
        <span class="dot" /> 服务正常
        <span class="version">v1.0.0</span>
      </div>
    </aside>

    <div class="main" :class="{ wide: collapsed }">
      <header class="topbar">
        <div class="top-left">
          <el-icon class="collapse-btn" @click="collapsed = !collapsed">
            <Expand v-if="collapsed" /><Fold v-else />
          </el-icon>
          <el-breadcrumb separator="/">
            <el-breadcrumb-item>{{ auth.isPlatform ? '平台运营端' : '租户后台' }}</el-breadcrumb-item>
            <el-breadcrumb-item>{{ route.meta.title }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="top-right">
          <el-tag v-if="auth.isPlatform" type="warning" effect="light">平台超管</el-tag>
          <el-tag v-else type="success" effect="light">{{ auth.tenantName || '租户' }}</el-tag>
          <el-popover placement="bottom-end" width="360" trigger="click">
            <template #reference>
              <el-badge :value="unreadCount" :hidden="unreadCount === 0" :max="9">
                <el-button circle text><el-icon><Bell /></el-icon></el-button>
              </el-badge>
            </template>
            <div class="notice-head">平台公告</div>
            <div v-if="announcements.length === 0" class="muted" style="padding: 12px 0">暂无公告</div>
            <div v-for="a in announcements" :key="a.id" class="notice-item" @click="readNotice(a)">
              <div class="notice-title">{{ a.title }}</div>
              <div class="notice-time">{{ a.publishAt || '' }}</div>
            </div>
          </el-popover>
          <el-dropdown trigger="click" @command="onCommand">
            <span class="user-chip">
              <span class="avatar">{{ auth.displayName.slice(0, 1) }}</span>
              <span class="user-name">{{ auth.displayName }}</span>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="refresh">刷新当前用户</el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <div class="tabs">
        <div v-for="tab in tabs" :key="tab.path" class="tab" :class="{ active: tab.path === route.fullPath }"
             @click="router.push(tab.path)">
          {{ tab.title }}
          <el-icon v-if="tabs.length > 1" class="tab-close" @click.stop="closeTab(tab.path)"><Close /></el-icon>
        </div>
      </div>

      <main class="content">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox, ElMessage } from 'element-plus'
import { useAuthStore } from '../stores/auth'
import { systemApi } from '../api'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const collapsed = ref(false)
const assetBase = import.meta.env.BASE_URL
const announcements = ref<any[]>([])
const unreadCount = computed(() => announcements.value.filter((a) => !a.read).length)
const tabs = ref<{ path: string; title: string }[]>([])

const platformMenus = [
  { name: '平台看板', path: '/platform/dashboard', icon: 'DataBoard' },
  { name: '租户管理', path: '/platform/tenant', icon: 'OfficeBuilding' },
  { name: '套餐与配额', path: '/platform/plan', icon: 'Box' },
  { name: '账单与计费', path: '/platform/bill', icon: 'Wallet' },
  { name: '平台公告', path: '/platform/announcement', icon: 'Bell' },
  { name: '平台审计', path: '/platform/audit', icon: 'Document' },
  { name: '平台账号', path: '/platform/user', icon: 'User' }
]

const fallbackTenantMenus = [
  { name: '工作台', path: '/tenant/dashboard', icon: 'DataBoard' },
  {
    name: '商品中心', path: '', icon: 'Goods', children: [
      { name: '商品列表', path: '/tenant/product', icon: 'List' },
      { name: '商品字典', path: '/tenant/product/dict', icon: 'Collection' },
      { name: 'OEM 询盘', path: '/tenant/inquiry', icon: 'ChatDotSquare' }
    ]
  },
  {
    name: '交易中心', path: '', icon: 'ShoppingCart', children: [
      { name: '订单管理', path: '/tenant/order', icon: 'Tickets' },
      { name: '售后处理', path: '/tenant/aftersale', icon: 'RefreshLeft' },
      { name: '发货作业', path: '/tenant/fulfill', icon: 'Van' }
    ]
  },
  {
    name: '库存中心', path: '', icon: 'Box', children: [
      { name: '仓库与库存', path: '/tenant/inventory', icon: 'Grid' },
      { name: '盘点与报损', path: '/tenant/inventory/check', icon: 'Files' },
      { name: '价格体系', path: '/tenant/pricing', icon: 'PriceTag' }
    ]
  },
  {
    name: '渠道与供应', path: '', icon: 'Connection', children: [
      { name: '分销渠道', path: '/tenant/distribution', icon: 'Share' },
      { name: '供应商', path: '/tenant/supply', icon: 'OfficeBuilding' }
    ]
  },
  {
    name: '会员营销', path: '', icon: 'UserFilled', children: [
      { name: '会员列表', path: '/tenant/member', icon: 'User' },
      { name: '优惠券', path: '/tenant/coupon', icon: 'Discount' },
      { name: '营销活动', path: '/tenant/activity', icon: 'Present' }
    ]
  },
  {
    name: '内容运营', path: '', icon: 'Document', children: [
      { name: '工厂实力', path: '/tenant/cms', icon: 'Factory' },
      { name: '文章资讯', path: '/tenant/article', icon: 'Notebook' }
    ]
  },
  {
    name: '公众号', path: '', icon: 'ChatDotRound', children: [
      { name: '账号管理', path: '/tenant/mp/account', icon: 'Postcard' },
      { name: '数据统计', path: '/tenant/mp/statistics', icon: 'TrendCharts' },
      { name: '标签管理', path: '/tenant/mp/tag', icon: 'CollectionTag' },
      { name: '粉丝管理', path: '/tenant/mp/user', icon: 'User' },
      { name: '消息管理', path: '/tenant/mp/message', icon: 'Message' },
      { name: '模版消息', path: '/tenant/mp/message-template', icon: 'Memo' },
      { name: '菜单管理', path: '/tenant/mp/menu', icon: 'Menu' },
      { name: '自动回复', path: '/tenant/mp/auto-reply', icon: 'ChatLineRound' },
      { name: '素材管理', path: '/tenant/mp/material', icon: 'Picture' },
      { name: '图文草稿', path: '/tenant/mp/draft', icon: 'EditPen' },
      { name: '发表记录', path: '/tenant/mp/free-publish', icon: 'Promotion' }
    ]
  },
  { name: '报表中心', path: '/tenant/report', icon: 'Histogram' },
  {
    name: '系统设置', path: '', icon: 'Setting', children: [
      { name: '全局参数', path: '/tenant/system/param', icon: 'SetUp' },
      { name: '菜单可视化', path: '/tenant/system/menu', icon: 'Menu' },
      { name: '消息配置', path: '/tenant/system/message', icon: 'Bell' },
      { name: 'SSO 配置', path: '/tenant/system/sso', icon: 'Key' },
      { name: '对象存储', path: '/tenant/system/storage', icon: 'Coin' },
      { name: '多语言', path: '/tenant/system/language', icon: 'Globe' },
      { name: '用户与角色', path: '/tenant/system/user', icon: 'Avatar' },
      { name: '审计日志', path: '/tenant/system/audit', icon: 'Document' },
      { name: '多端入口', path: '/tenant/system/entry', icon: 'Iphone' }
    ]
  }
]

const ROLE_ROOT_MENUS: Record<string, string[]> = {
  OPS: ['工作台', '商品中心', '交易中心', '会员营销', '内容运营', '公众号', '报表中心'],
  PRODUCT: ['工作台', '商品中心', '库存中心', '报表中心'],
  WAREHOUSE: ['工作台', '交易中心', '库存中心', '报表中心'],
  FINANCE: ['工作台', '交易中心', '渠道与供应', '报表中心'],
  SERVICE: ['工作台', '交易中心', '会员营销', '报表中心'],
  DIST_MGR: ['工作台', '商品中心', '渠道与供应', '会员营销', '报表中心'],
  CHANNEL: ['工作台', '商品中心', '渠道与供应', '报表中心'],
  SUPPLIER: ['工作台', '渠道与供应', '报表中心'],
  PICKER: ['工作台', '交易中心'],
  PACKER: ['工作台', '交易中心']
}

const visibleFallbackMenus = computed(() => {
  const roles: string[] = Array.isArray(auth.user?.roles) ? auth.user.roles : []
  if (roles.includes('TENANT_ADMIN')) return fallbackTenantMenus
  const allowed = new Set<string>()
  roles.forEach((role) => (ROLE_ROOT_MENUS[role] || []).forEach((name) => allowed.add(name)))
  if (!allowed.size) allowed.add('工作台')
  return fallbackTenantMenus.filter((menu) => allowed.has(menu.name))
})

const menus = computed(() => {
  if (auth.isPlatform) return platformMenus
  const serverMenus = auth.user?.menus
  if (Array.isArray(serverMenus) && serverMenus.length) {
    return serverMenus.map((m: any) => ({
      name: m.name,
      path: m.path || '',
      icon: m.icon || (m.children?.length ? 'Folder' : 'Menu'),
      children: (m.children || []).map((c: any) => ({ name: c.name, path: c.path, icon: c.icon || 'Menu' }))
    }))
  }
  return visibleFallbackMenus.value
})

const activeMenu = computed(() => (route.meta.activeMenu as string) || route.path)

function safeIcon(name?: string) {
  if (!name) return 'Menu'
  const valid = ['DataBoard', 'OfficeBuilding', 'Box', 'Wallet', 'Bell', 'Document', 'User', 'Goods', 'List',
    'Collection', 'ChatDotSquare', 'ShoppingCart', 'Tickets', 'RefreshLeft', 'Van', 'Grid', 'Files', 'PriceTag',
    'Connection', 'Share', 'UserFilled', 'Discount', 'Present', 'Factory', 'Notebook', 'ChatDotRound', 'Postcard',
    'TrendCharts', 'CollectionTag', 'Message', 'Memo', 'Menu', 'ChatLineRound', 'Picture', 'EditPen', 'Promotion',
    'Histogram', 'Setting', 'SetUp', 'Key', 'Globe', 'Avatar', 'Iphone', 'Folder']
  return valid.includes(name) ? name : 'Menu'
}

function syncTab() {
  const path = route.fullPath
  const title = (route.meta.title as string) || '页面'
  if (!tabs.value.find((t) => t.path === path)) {
    tabs.value.push({ path, title })
  }
}

watch(() => route.fullPath, syncTab, { immediate: true })

function closeTab(path: string) {
  const index = tabs.value.findIndex((t) => t.path === path)
  if (index < 0) return
  tabs.value.splice(index, 1)
  if (path === route.fullPath) {
    const next = tabs.value[index - 1] || tabs.value[0]
    if (next) router.push(next.path)
  }
}

async function readNotice(a: any) {
  if (!a.read) {
    await systemApi.readAnnouncement(a.id)
    a.read = true
  }
  ElMessageBox.alert(a.content || '（无内容）', a.title, { confirmButtonText: '知道了' })
}

async function onCommand(cmd: string) {
  if (cmd === 'logout') {
    auth.logout()
    router.push('/login')
  } else if (cmd === 'refresh') {
    await auth.refresh()
    ElMessage.success('已刷新')
  }
}

onMounted(async () => {
  try {
    await auth.refresh()
  } catch {
    // 令牌失效时由请求拦截器统一跳转登录
  }
  if (!auth.isPlatform) {
    try {
      announcements.value = await systemApi.announcements() as any[]
    } catch {
      announcements.value = []
    }
  }
})
</script>

<style scoped>
.shell { display: flex; min-height: 100vh; }
.sidebar {
  width: 240px; background: var(--sidebar); color: #fff; display: flex; flex-direction: column;
  position: fixed; inset: 0 auto 0 0; z-index: 30; transition: width .18s ease;
}
.sidebar.collapsed { width: 64px; }
.brand { height: 64px; display: flex; align-items: center; gap: 10px; padding: 0 16px; cursor: pointer; border-bottom: 1px solid rgba(255,255,255,.07); overflow: hidden; }
.brand-mark { width: 36px; height: 36px; border-radius: 10px; background: #fff; padding: 3px; display: grid; place-items: center; flex: none; overflow: hidden; }
.brand-mark img { width: 100%; height: 100%; object-fit: contain; }
.brand-text { display: flex; flex-direction: column; white-space: nowrap; }
.brand-text strong { font-size: 15px; letter-spacing: .2px; }
.brand-text span { font-size: 10px; color: #7f8ea8; margin-top: 2px; }
.menu-scroll { flex: 1; }
:deep(.el-menu) { border: none; }
:deep(.el-menu-item), :deep(.el-sub-menu__title) { height: 44px; line-height: 44px; margin: 2px 8px; border-radius: 6px; }
:deep(.el-menu-item.is-active) { background: linear-gradient(90deg, #0f6b73, #14919b) !important; box-shadow: 0 4px 14px rgba(15,107,115,.30); }
:deep(.el-menu-item:hover), :deep(.el-sub-menu__title:hover) { background: rgba(255,255,255,.06) !important; }
.sidebar-foot { padding: 12px 18px; font-size: 11px; color: #6f7f99; display: flex; align-items: center; gap: 6px; border-top: 1px solid rgba(255,255,255,.07); }
.dot { width: 7px; height: 7px; border-radius: 50%; background: #34d399; }
.version { margin-left: auto; }
.main { flex: 1; margin-left: 240px; min-width: 0; display: flex; flex-direction: column; transition: margin-left .18s ease; }
.main.wide { margin-left: 64px; }
.topbar { height: 60px; background: #fff; border-bottom: 1px solid var(--line); display: flex; align-items: center; justify-content: space-between; padding: 0 20px; position: sticky; top: 0; z-index: 20; }
.top-left, .top-right { display: flex; align-items: center; gap: 14px; }
.collapse-btn { cursor: pointer; font-size: 18px; color: var(--ink-2); }
.user-chip { display: flex; align-items: center; gap: 8px; cursor: pointer; color: var(--ink); }
.avatar { width: 30px; height: 30px; border-radius: 50%; display: grid; place-items: center; background: var(--brand-soft); color: var(--brand); font-weight: 700; font-size: 13px; }
.user-name { font-size: 13px; }
.tabs { height: 38px; background: #fff; border-bottom: 1px solid var(--line); display: flex; align-items: center; gap: 4px; padding: 0 14px; overflow-x: auto; position: sticky; top: 60px; z-index: 19; }
.tab { display: flex; align-items: center; gap: 6px; padding: 4px 10px; font-size: 12px; color: var(--ink-2); border-radius: 4px; cursor: pointer; white-space: nowrap; }
.tab:hover { background: #f2f5fa; }
.tab.active { background: var(--brand-soft); color: var(--brand); font-weight: 600; }
.tab-close { font-size: 11px; opacity: .5; }
.tab-close:hover { opacity: 1; }
.content { flex: 1; min-width: 0; }
.notice-head { font-weight: 700; margin-bottom: 8px; }
.notice-item { padding: 8px 0; border-top: 1px solid var(--line); cursor: pointer; }
.notice-title { font-size: 13px; line-height: 1.5; }
.notice-time { color: var(--muted); font-size: 11px; margin-top: 3px; }
.fade-enter-active, .fade-leave-active { transition: opacity .12s ease; }
.fade-enter-from, .fade-leave-to { opacity: 0; }
@media (max-width: 900px) {
  .sidebar { width: 64px; }
  .sidebar .brand-text, .sidebar-foot { display: none; }
  .main { margin-left: 64px; }
  .main.wide { margin-left: 64px; }
  .user-name { display: none; }
}
</style>
