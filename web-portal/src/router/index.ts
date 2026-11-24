import { createRouter, createWebHashHistory } from 'vue-router'

const router = createRouter({
  history: createWebHashHistory(),
  routes: [
    { path: '/', name: 'home', component: () => import('@/views/HomeView.vue') },
    { path: '/factory', name: 'factory', component: () => import('@/views/FactoryView.vue') },
    { path: '/products', name: 'products', component: () => import('@/views/ProductsView.vue') },
    {
      path: '/products/:id',
      name: 'product-detail',
      component: () => import('@/views/ProductDetailView.vue')
    },
    { path: '/wholesale', name: 'wholesale', component: () => import('@/views/WholesaleView.vue') },
    { path: '/oem', name: 'oem', component: () => import('@/views/OemView.vue') },
    { path: '/news', name: 'news', component: () => import('@/views/NewsView.vue') },
    {
      path: '/news/:id',
      name: 'article',
      component: () => import('@/views/ArticleView.vue')
    },
    { path: '/contact', name: 'contact', component: () => import('@/views/ContactView.vue') },
    {
      path: '/size-guide',
      name: 'size-guide',
      component: () => import('@/views/SizeGuideView.vue')
    },
    { path: '/:pathMatch(.*)*', redirect: '/' }
  ],
  scrollBehavior(to, _from, savedPosition) {
    if (savedPosition) return savedPosition
    if (to.hash) return { el: to.hash, behavior: 'smooth' }
    return { top: 0 }
  }
})

export default router
