<script setup lang="ts">
import { useRoute } from 'vue-router'

const route = useRoute()

const items = [
  { path: '/', label: '首页', icon: 'home' },
  { path: '/activity', label: '活动', icon: 'spark' },
  { path: '/dist', label: '分销', icon: 'share' },
  { path: '/mine', label: '我的', icon: 'user' }
]

function isActive(path: string) {
  if (path === '/') {
    return route.path === '/'
  }
  return route.path.startsWith(path)
}
</script>

<template>
  <nav class="tabbar">
    <router-link v-for="item in items" :key="item.path" :to="item.path" :class="{ active: isActive(item.path) }">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-linecap="round" stroke-linejoin="round">
        <template v-if="item.icon === 'home'">
          <path d="M4 10.5 12 4l8 6.5" />
          <path d="M6 9.5V20h12V9.5" />
        </template>
        <template v-else-if="item.icon === 'spark'">
          <path d="M12 3l2.2 5.8L20 11l-5.8 2.2L12 19l-2.2-5.8L4 11l5.8-2.2z" />
        </template>
        <template v-else-if="item.icon === 'share'">
          <circle cx="6" cy="12" r="2.4" />
          <circle cx="18" cy="6.5" r="2.4" />
          <circle cx="18" cy="17.5" r="2.4" />
          <path d="M8.2 10.9 15.8 7.6M8.2 13.1l7.6 3.3" />
        </template>
        <template v-else>
          <circle cx="12" cy="8.5" r="3.6" />
          <path d="M5 20c0-3.4 3.1-5.5 7-5.5s7 2.1 7 5.5" />
        </template>
      </svg>
      <span>{{ item.label }}</span>
    </router-link>
  </nav>
</template>
