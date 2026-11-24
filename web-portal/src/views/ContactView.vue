<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { t } from '@/i18n'
import { applySeo } from '@/utils/seo'
import { generatedImage } from '@/utils/image'
import { loadSite, site } from '@/stores/site'
import InquiryForm from '@/components/InquiryForm.vue'

const route = useRoute()
const initialType = computed<'OEM' | 'WHOLESALE'>(() =>
  route.query.type === 'OEM' ? 'OEM' : 'WHOLESALE'
)
const factoryImage = generatedImage(
  'modern sock factory exterior with warm concrete and glass facade, soft overcast daylight, clean editorial architecture photography',
  'landscape_16_9'
)

onMounted(() => {
  loadSite().catch(() => undefined)
  applySeo({
    title: `${t('contact.eyebrow')} - ${t('common.brand')}`,
    description: t('contact.desc'),
    keywords: '孔雀鸟袜业联系方式,袜子工厂地址,袜子批发咨询,袜子OEM咨询'
  })
})
</script>

<template>
  <div class="inner-page">
    <section class="page-hero page-hero--oat">
      <div class="container">
        <p class="eyebrow">{{ t('contact.eyebrow') }}</p>
        <h1 class="display">{{ t('contact.title') }}</h1>
        <p class="lede">{{ t('contact.desc') }}</p>
      </div>
    </section>

    <section class="section">
      <div class="container contact-grid">
        <div v-reveal class="contact-info">
          <div class="info-block">
            <p class="info-label">{{ t('contact.phone') }}</p>
            <a :href="`tel:${site?.servicePhone || '400-800-2026'}`" class="info-phone">
              {{ site?.servicePhone || '400-800-2026' }}
            </a>
            <p class="info-sub">
              {{ t('contact.hours') }} · {{ site?.serviceHours || '09:00–18:00' }}
            </p>
          </div>

          <div class="info-block">
            <p class="info-label">{{ t('contact.factory') }}</p>
            <p class="info-value">{{ t('contact.address') }}</p>
            <p class="info-sub">{{ t('contact.visit') }}</p>
          </div>

          <div class="info-block info-note">
            <p class="info-label">{{ t('footer.note') }}</p>
            <p class="info-value info-value--sm">
              {{ t('contact.notice') }}
            </p>
          </div>

          <RouterLink to="/factory" class="text-link info-link">
            {{ t('nav.factory') }} <span aria-hidden="true">→</span>
          </RouterLink>
        </div>

        <div v-reveal="{ delay: 100 }" class="contact-form">
          <div class="contact-form-head">
            <p class="eyebrow">{{ t('contact.formTitle') }}</p>
            <h2 class="sub-title">{{ t('contact.formTitle') }}</h2>
            <p class="form-desc">{{ t('contact.formDesc') }}</p>
          </div>
          <InquiryForm :type="initialType" show-type />
        </div>
      </div>
    </section>

    <section class="contact-image">
      <div class="media contact-media">
        <img :src="factoryImage" alt="孔雀鸟袜业工厂" loading="lazy" decoding="async" />
        <span class="contact-scrim" aria-hidden="true" />
        <div class="contact-image-copy">
          <p class="contact-image-label">{{ t('contact.factory') }}</p>
          <p class="contact-image-address">{{ t('contact.address') }}</p>
          <p class="contact-image-hours">
            {{ site?.serviceHours || '09:00–18:00' }} · {{ site?.servicePhone || '400-800-2026' }}
          </p>
        </div>
      </div>
    </section>
  </div>
</template>

<style scoped>
.contact-grid {
  display: grid;
  grid-template-columns: minmax(0, 0.85fr) minmax(0, 1.15fr);
  gap: clamp(32px, 6vw, 90px);
  align-items: start;
}
.contact-info {
  border-top: 1px solid var(--line);
}
.info-block {
  padding: 24px 0;
  border-bottom: 1px solid var(--line);
}
.info-label {
  font-size: 10px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: var(--muted);
}
.info-phone {
  display: inline-block;
  margin-top: 10px;
  font-family: var(--font-serif);
  font-size: clamp(32px, 3.6vw, 46px);
  line-height: 1;
  letter-spacing: 0.01em;
}
.info-phone:hover {
  color: var(--caramel);
}
.info-sub {
  margin-top: 10px;
  font-size: 11.5px;
  line-height: 1.8;
  color: var(--muted);
}
.info-value {
  margin-top: 10px;
  font-family: var(--font-serif);
  font-size: clamp(19px, 2vw, 24px);
  line-height: 1.5;
}
.info-value--sm {
  font-family: var(--font-sans);
  font-size: 12px;
  color: var(--ink-soft);
  line-height: 1.9;
}
.info-note {
  background: var(--paper);
  padding: 20px 18px;
  margin-top: 18px;
  border: 1px solid var(--line);
}
.info-link {
  margin-top: 26px;
}
.contact-form-head .sub-title {
  margin-top: 14px;
}
.form-desc {
  margin: 12px 0 24px;
  font-size: 12.5px;
  line-height: 1.85;
  color: var(--muted);
}
.contact-image {
  margin-top: clamp(40px, 6vw, 80px);
}
.contact-media {
  height: clamp(320px, 40vw, 500px);
}
.contact-scrim {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, rgba(20, 20, 20, 0.05) 40%, rgba(20, 20, 20, 0.62) 100%);
}
.contact-image-copy {
  position: absolute;
  left: clamp(24px, 6vw, 90px);
  bottom: clamp(24px, 4vw, 46px);
  color: var(--ivory);
}
.contact-image-label {
  font-size: 9.5px;
  letter-spacing: 0.24em;
  text-transform: uppercase;
  opacity: 0.66;
}
.contact-image-address {
  margin-top: 10px;
  font-family: var(--font-serif);
  font-size: clamp(21px, 2.6vw, 32px);
}
.contact-image-hours {
  margin-top: 8px;
  font-size: 10px;
  letter-spacing: 0.16em;
  opacity: 0.72;
}
@media (max-width: 900px) {
  .contact-grid {
    grid-template-columns: 1fr;
  }
}
</style>
