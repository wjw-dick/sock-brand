<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { loadSite, site } from '@/stores/site'
import { navItems as nav, loadNav } from '@/stores/nav'
import { locale, t, tl, toggleLocale } from '@/i18n'

const route = useRoute()
const mobileOpen = ref(false)
const scrolled = ref(false)

const isHome = computed(() => route.path === '/')
const transparent = computed(() => isHome.value && !scrolled.value && !mobileOpen.value)
const phone = computed(() => site.value?.servicePhone || '400-800-2026')

function isActive(path: string) {
  if (path === '/') return route.path === '/'
  return route.path === path || route.path.startsWith(`${path}/`)
}

function onScroll() {
  scrolled.value = window.scrollY > 48
}

watch(
  () => route.fullPath,
  () => {
    mobileOpen.value = false
  }
)

watch(mobileOpen, (open) => {
  document.body.style.overflow = open ? 'hidden' : ''
})

onMounted(async () => {
  onScroll()
  window.addEventListener('scroll', onScroll, { passive: true })
  loadNav()
  loadSite().catch(() => {
    // header works without site config
  })
})

onBeforeUnmount(() => {
  window.removeEventListener('scroll', onScroll)
  document.body.style.overflow = ''
})
</script>

<template>
  <header
    class="site-header"
    :class="{ 'is-transparent': transparent, 'is-scrolled': scrolled }"
  >
    <div class="header-inner">
      <RouterLink to="/" class="brand" aria-label="孔雀鸟袜业">
        <img class="brand-mark" src="/brand-mark.png" alt="" />
        <span class="brand-text">
          <span class="brand-cn">{{ t('common.brand') }}</span>
          <span class="brand-en">{{ t('common.brandEn') }} · SINCE 2014</span>
        </span>
      </RouterLink>

      <nav class="desktop-nav" aria-label="主导航">
        <RouterLink
          v-for="item in nav"
          :key="item.id"
          :to="item.path || '/'"
          class="nav-link"
          :class="{ active: isActive(item.path || '/') }"
        >
          {{ tl(item.name, item.nameEn) }}
        </RouterLink>
      </nav>

      <div class="header-actions">
        <button class="lang-toggle" type="button" @click="toggleLocale">
          {{ locale === 'zh' ? 'EN' : '中' }}
        </button>
        <RouterLink to="/contact" class="header-cta">{{ t('common.inquiry') }}</RouterLink>
        <button
          class="menu-toggle"
          type="button"
          :aria-expanded="mobileOpen"
          aria-label="Menu"
          @click="mobileOpen = !mobileOpen"
        >
          <span />
          <span />
        </button>
      </div>
    </div>

    <div v-if="mobileOpen" class="mobile-panel">
      <nav class="mobile-nav" aria-label="移动端导航">
        <RouterLink
          v-for="(item, index) in nav"
          :key="item.id"
          :to="item.path || '/'"
          class="mobile-link"
          :class="{ active: isActive(item.path || '/') }"
        >
          <span class="mobile-index">{{ String(index + 1).padStart(2, '0') }}</span>
          {{ tl(item.name, item.nameEn) }}
        </RouterLink>
        <RouterLink to="/size-guide" class="mobile-link">
          <span class="mobile-index">08</span>
          {{ t('nav.sizeGuide') }}
        </RouterLink>
      </nav>
      <div class="mobile-meta">
        <a :href="`tel:${phone}`">{{ phone }}</a>
        <span>{{ site?.serviceHours || '09:00–18:00' }}</span>
        <span class="mobile-lang">
          <button type="button" @click="toggleLocale">
            {{ locale === 'zh' ? 'English' : '中文' }}
          </button>
        </span>
      </div>
    </div>
  </header>
</template>

<style scoped>
.site-header {
  position: fixed;
  inset: 0 0 auto 0;
  z-index: 60;
  background: rgba(247, 243, 236, 0.94);
  border-bottom: 1px solid transparent;
  backdrop-filter: blur(10px);
  transition: background 0.35s ease, border-color 0.35s ease, color 0.35s ease;
}
.site-header.is-scrolled {
  background: rgba(247, 243, 236, 0.97);
  border-bottom-color: var(--line);
}
.site-header.is-transparent {
  background: transparent;
  color: var(--ivory);
  backdrop-filter: none;
  border-bottom-color: transparent;
}
.header-inner {
  width: min(100% - 56px, 1360px);
  margin: 0 auto;
  height: 82px;
  display: flex;
  align-items: center;
  gap: 32px;
}
.brand {
  display: flex;
  align-items: center;
  gap: 11px;
  line-height: 1;
  color: inherit;
  flex-shrink: 0;
}
.brand-mark { width: 40px; height: 40px; object-fit: contain; flex: none; transition: filter .25s ease; }
.brand-text { display: flex; flex-direction: column; }
.site-header.is-transparent .brand-mark { filter: brightness(0) invert(1); }
.brand-cn {
  font-family: var(--font-serif);
  font-size: 22px;
  letter-spacing: 0.08em;
  font-weight: 600;
}
.brand-en {
  margin-top: 6px;
  font-size: 8.5px;
  letter-spacing: 0.3em;
  opacity: 0.62;
}
.desktop-nav {
  display: flex;
  align-items: center;
  gap: clamp(16px, 2.2vw, 34px);
  margin-left: auto;
}
.nav-link {
  position: relative;
  font-size: 12px;
  letter-spacing: 0.14em;
  color: inherit;
  padding: 8px 0;
  opacity: 0.75;
  transition: opacity 0.25s ease;
  white-space: nowrap;
}
.nav-link:hover,
.nav-link.active {
  opacity: 1;
}
.nav-link::after {
  content: '';
  position: absolute;
  left: 0;
  right: 100%;
  bottom: 2px;
  height: 1px;
  background: currentColor;
  transition: right 0.3s ease;
}
.nav-link:hover::after,
.nav-link.active::after {
  right: 0;
}
.header-actions {
  display: flex;
  align-items: center;
  gap: 18px;
  flex-shrink: 0;
}
.lang-toggle {
  background: none;
  border: 1px solid currentColor;
  color: inherit;
  font-size: 10.5px;
  letter-spacing: 0.16em;
  padding: 6px 9px;
  opacity: 0.72;
  cursor: pointer;
  transition: opacity 0.25s ease;
}
.lang-toggle:hover {
  opacity: 1;
}
.header-cta {
  display: inline-flex;
  align-items: center;
  padding: 10px 18px;
  border: 1px solid currentColor;
  color: inherit;
  font-size: 11px;
  letter-spacing: 0.16em;
  white-space: nowrap;
  transition: background 0.3s ease, color 0.3s ease;
}
.is-transparent .header-cta:hover {
  background: var(--ivory);
  color: var(--ink);
}
.site-header:not(.is-transparent) .header-cta:hover {
  background: var(--ink);
  color: var(--ivory);
}
.menu-toggle {
  display: none;
  flex-direction: column;
  gap: 6px;
  width: 34px;
  height: 34px;
  align-items: flex-end;
  justify-content: center;
  background: none;
  border: 0;
  cursor: pointer;
  color: inherit;
}
.menu-toggle span {
  width: 22px;
  height: 1px;
  background: currentColor;
}
.menu-toggle span:last-child {
  width: 15px;
}
.mobile-panel {
  position: fixed;
  top: 82px;
  left: 0;
  right: 0;
  bottom: 0;
  background: var(--ivory);
  color: var(--ink);
  padding: 24px 24px 40px;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 32px;
}
.mobile-nav {
  display: flex;
  flex-direction: column;
}
.mobile-link {
  display: flex;
  align-items: baseline;
  gap: 16px;
  padding: 18px 0;
  border-bottom: 1px solid var(--line);
  font-family: var(--font-serif);
  font-size: 26px;
  color: var(--ink);
}
.mobile-link.active {
  color: var(--caramel);
}
.mobile-index {
  font-family: var(--font-sans);
  font-size: 10px;
  letter-spacing: 0.2em;
  color: var(--muted);
}
.mobile-meta {
  display: flex;
  flex-direction: column;
  gap: 8px;
  font-size: 12px;
  letter-spacing: 0.08em;
  color: var(--muted);
}
.mobile-meta a {
  color: var(--ink);
  font-size: 18px;
  font-family: var(--font-serif);
  letter-spacing: 0.04em;
}
.mobile-lang button {
  background: none;
  border: 0;
  padding: 0;
  margin-top: 8px;
  color: var(--caramel);
  font-size: 12px;
  letter-spacing: 0.14em;
  cursor: pointer;
  text-decoration: underline;
  text-underline-offset: 4px;
}
@media (max-width: 1080px) {
  .desktop-nav {
    gap: 14px;
  }
  .nav-link {
    font-size: 11px;
    letter-spacing: 0.08em;
  }
  .header-cta {
    display: none;
  }
}
@media (max-width: 860px) {
  .header-inner {
    width: calc(100% - 40px);
    height: 68px;
    gap: 16px;
  }
  .desktop-nav {
    display: none;
  }
  .header-actions {
    margin-left: auto;
  }
  .menu-toggle {
    display: flex;
  }
  .mobile-panel {
    top: 68px;
  }
  .brand-cn {
    font-size: 19px;
  }
}
</style>
