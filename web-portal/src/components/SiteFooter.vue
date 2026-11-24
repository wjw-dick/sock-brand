<script setup lang="ts">
import { computed } from 'vue'
import { loadSite, site } from '@/stores/site'
import { navItems, loadNav } from '@/stores/nav'
import { locale, t, tl, toggleLocale } from '@/i18n'

const year = new Date().getFullYear()
const phone = computed(() => site.value?.servicePhone || '400-800-2026')
const hours = computed(() => site.value?.serviceHours || '09:00–18:00')
const icp = computed(() => site.value?.icp || '浙ICP备2026000000号')

loadSite().catch(() => {
  // footer works without site config
})
loadNav()

const yearRange = computed(() => (year > 2014 ? `2014–${year}` : '2014'))
</script>

<template>
  <footer class="site-footer">
    <div class="container footer-top">
      <div class="footer-brand">
        <div class="footer-brand-row">
          <img class="footer-mark" src="/brand-mark-white.png" alt="" />
          <p class="footer-wordmark">{{ t('common.brand') }}</p>
        </div>
        <p class="footer-tagline">{{ t('common.brandEn') }} · {{ t('common.tagline') }}</p>
        <p class="footer-intro">{{ t('footer.intro') }}</p>
        <div class="footer-social">
          <span>{{ locale === 'zh' ? '微信小程序' : 'WeChat mini program' }}</span>
          <span>{{ locale === 'zh' ? 'App' : 'App' }}</span>
        </div>
      </div>

      <div class="footer-col">
        <p class="footer-heading">{{ t('footer.nav') }}</p>
        <RouterLink
          v-for="item in navItems"
          :key="item.id"
          :to="item.path || '/'"
          class="footer-link"
        >
          {{ tl(item.name, item.nameEn) }}
        </RouterLink>
        <RouterLink to="/size-guide" class="footer-link">{{ t('nav.sizeGuide') }}</RouterLink>
      </div>

      <div class="footer-col">
        <p class="footer-heading">{{ t('footer.contact') }}</p>
        <a class="footer-link footer-phone" :href="`tel:${phone}`">{{ phone }}</a>
        <p class="footer-muted">{{ t('contact.hours') }} · {{ hours }}</p>
        <p class="footer-muted">{{ t('contact.address') }}</p>
        <RouterLink to="/contact" class="footer-link footer-inquiry">
          {{ t('common.inquiry') }} →
        </RouterLink>
      </div>
    </div>

    <div class="container footer-bottom">
      <p class="footer-note">{{ t('footer.note') }}</p>
      <div class="footer-meta">
        <button class="footer-lang" type="button" @click="toggleLocale">
          {{ locale === 'zh' ? 'English' : '中文' }}
        </button>
        <a
          class="footer-icp"
          href="https://beian.miit.gov.cn/"
          target="_blank"
          rel="noopener noreferrer"
        >
          {{ icp }}
        </a>
        <span>© {{ yearRange }} {{ t('common.brand') }} · {{ t('footer.rights') }}</span>
      </div>
    </div>
  </footer>
</template>

<style scoped>
.site-footer {
  background: var(--ink);
  color: var(--ivory);
  padding: clamp(56px, 7vw, 96px) 0 28px;
  margin-top: 0;
}
.footer-top {
  display: grid;
  grid-template-columns: minmax(0, 1.6fr) minmax(0, 0.7fr) minmax(0, 1fr);
  gap: clamp(32px, 5vw, 88px);
  padding-bottom: clamp(40px, 5vw, 72px);
  border-bottom: 1px solid rgba(247, 243, 236, 0.15);
}
.footer-brand-row { display: flex; align-items: center; gap: 16px; }
.footer-mark { width: 64px; height: 64px; object-fit: contain; opacity: .95; }
.footer-wordmark {
  font-family: var(--font-serif);
  font-size: clamp(30px, 3.4vw, 46px);
  line-height: 1.1;
  letter-spacing: 0.04em;
}
.footer-tagline {
  margin-top: 10px;
  font-size: 9.5px;
  letter-spacing: 0.28em;
  opacity: 0.55;
}
.footer-intro {
  margin-top: 26px;
  max-width: 420px;
  font-size: 13px;
  line-height: 1.9;
  color: rgba(247, 243, 236, 0.62);
}
.footer-social {
  margin-top: 22px;
  display: flex;
  gap: 14px;
}
.footer-social span {
  font-size: 10px;
  letter-spacing: 0.14em;
  padding: 6px 12px;
  border: 1px solid rgba(247, 243, 236, 0.25);
  color: rgba(247, 243, 236, 0.72);
}
.footer-heading {
  font-size: 10px;
  letter-spacing: 0.24em;
  text-transform: uppercase;
  opacity: 0.45;
  margin-bottom: 20px;
}
.footer-link {
  display: block;
  font-size: 13px;
  letter-spacing: 0.06em;
  color: rgba(247, 243, 236, 0.82);
  padding: 6px 0;
  transition: color 0.25s ease;
}
.footer-link:hover {
  color: var(--ivory);
}
.footer-phone {
  font-family: var(--font-serif);
  font-size: 24px;
  letter-spacing: 0.02em;
  color: var(--ivory);
  padding-top: 0;
}
.footer-muted {
  font-size: 12px;
  line-height: 1.8;
  color: rgba(247, 243, 236, 0.5);
  margin-top: 6px;
}
.footer-inquiry {
  margin-top: 18px;
  font-size: 11px;
  letter-spacing: 0.16em;
  color: var(--caramel);
}
.footer-bottom {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 14px 28px;
  padding-top: 24px;
  font-size: 10.5px;
  letter-spacing: 0.06em;
  color: rgba(247, 243, 236, 0.42);
}
.footer-note {
  color: rgba(247, 243, 236, 0.55);
}
.footer-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 18px;
}
.footer-meta a {
  color: inherit;
}
.footer-lang {
  background: none;
  border: 0;
  padding: 0;
  color: rgba(247, 243, 236, 0.66);
  font-size: 10.5px;
  letter-spacing: 0.12em;
  cursor: pointer;
  text-decoration: underline;
  text-underline-offset: 4px;
}
@media (max-width: 860px) {
  .footer-top {
    grid-template-columns: 1fr;
    gap: 36px;
  }
  .footer-bottom {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
