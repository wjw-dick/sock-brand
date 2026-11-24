import { createRouter, createWebHashHistory } from 'vue-router'

const router = createRouter({
  history: createWebHashHistory(),
  routes: [
    { path: '/', name: 'home', component: () => import('../views/Home.vue') },
    { path: '/activity', name: 'activity', component: () => import('../views/Activity.vue') },
    { path: '/activity/:id', name: 'activityDetail', component: () => import('../views/ActivityDetail.vue') },
    { path: '/product/:id?', name: 'product', component: () => import('../views/Product.vue') },
    { path: '/dist', name: 'distribution', component: () => import('../views/Distribution.vue') },
    { path: '/pay-result', name: 'payResult', component: () => import('../views/PayResult.vue') },
    { path: '/mine', name: 'mine', component: () => import('../views/Mine.vue') },
    { path: '/login', name: 'login', component: () => import('../views/Login.vue') },
    { path: '/:pathMatch(.*)*', redirect: '/' }
  ],
  scrollBehavior() {
    return { top: 0 }
  }
})

router.afterEach((to) => {
  const invite = (to.query.inviteCode || to.query.invite) as string | undefined
  if (invite) {
    localStorage.setItem('sock_h5_invite', String(invite))
  }
})

export default router
