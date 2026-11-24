<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { t } from '@/i18n'
import { applySeo } from '@/utils/seo'
import { generatedImage } from '@/utils/image'
import { loadSite, site } from '@/stores/site'
import InquiryForm from '@/components/InquiryForm.vue'

const image = generatedImage(
  'sock sample development table with yarn cones, colour swatches, sketches and knitted samples, warm workshop light, editorial photography',
  'landscape_16_9'
)

const capabilities = computed(() => [
  { title: t('oem.cap1Title'), desc: t('oem.cap1Desc') },
  { title: t('oem.cap2Title'), desc: t('oem.cap2Desc') },
  { title: t('oem.cap3Title'), desc: t('oem.cap3Desc') },
  { title: t('oem.cap4Title'), desc: t('oem.cap4Desc') },
  { title: t('oem.cap5Title'), desc: t('oem.cap5Desc') },
  { title: t('oem.cap6Title'), desc: t('oem.cap6Desc') }
])

const steps = computed(() => [
  { title: t('oem.step1Title'), desc: t('oem.step1Desc') },
  { title: t('oem.step2Title'), desc: t('oem.step2Desc') },
  { title: t('oem.step3Title'), desc: t('oem.step3Desc') },
  { title: t('oem.step4Title'), desc: t('oem.step4Desc') },
  { title: t('oem.step5Title'), desc: t('oem.step5Desc') }
])

function scrollToForm() {
  document.getElementById('oem-form')?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

onMounted(() => {
  loadSite().catch(() => undefined)
  applySeo({
    title: `${t('oem.eyebrow')} - ${t('common.brand')}`,
    description: t('oem.desc'),
    keywords: '袜子OEM,袜子ODM,袜子定制,袜子贴牌,袜子打样,定制袜子'
  })
})
</script>

<template>
  <div class="inner-page">
    <section class="page-hero page-hero--oat">
      <div class="container">
        <p class="eyebrow">{{ t('oem.eyebrow') }}</p>
        <h1 class="display">{{ t('oem.title') }}</h1>
        <p class="lede">{{ t('oem.desc') }}</p>
        <div class="hero-actions">
          <button type="button" class="btn btn--solid" @click="scrollToForm">
            {{ t('oem.formTitle') }}
          </button>
          <RouterLink to="/factory" class="text-link">
            {{ t('nav.factory') }} <span aria-hidden="true">→</span>
          </RouterLink>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <div class="section-head">
          <div class="section-head-copy">
            <p class="eyebrow">{{ t('oem.capTitle') }}</p>
            <h2 class="section-title">{{ t('oem.capTitle') }}</h2>
          </div>
        </div>
        <div class="cap-grid">
          <article
            v-for="(cap, index) in capabilities"
            :key="cap.title"
            v-reveal="{ delay: (index % 3) * 70 }"
            class="cap-item"
          >
            <span class="cap-index">{{ String(index + 1).padStart(2, '0') }}</span>
            <h3 class="cap-title">{{ cap.title }}</h3>
            <p class="cap-desc">{{ cap.desc }}</p>
          </article>
        </div>
      </div>
    </section>

    <section class="image-band">
      <div class="media image-band-media">
        <img :src="image" alt="打样台" loading="lazy" decoding="async" />
        <span class="image-band-scrim" aria-hidden="true" />
        <div class="image-band-copy">
          <p class="image-band-eyebrow">{{ t('oem.eyebrow') }}</p>
          <p class="image-band-title">{{ t('oem.desc') }}</p>
          <div class="image-band-stats">
            <span>144 / 168 / 200N</span>
            <span>7–10 DAYS SAMPLING</span>
            <span>{{ t('oem.cap6Title') }}</span>
          </div>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="container process-layout">
        <div v-reveal class="process-copy">
          <p class="eyebrow">{{ t('oem.sampleTitle') }}</p>
          <h2 class="section-title">{{ t('oem.sampleTitle') }}</h2>
          <p class="lede">{{ t('oem.formDesc') }}</p>
        </div>
        <ol class="process-list">
          <li
            v-for="(step, index) in steps"
            :key="step.title"
            v-reveal="{ delay: index * 60 }"
            class="process-item"
          >
            <span class="process-index">{{ String(index + 1).padStart(2, '0') }}</span>
            <div>
              <h3 class="process-title">{{ step.title }}</h3>
              <p class="process-desc">{{ step.desc }}</p>
            </div>
          </li>
        </ol>
      </div>
    </section>

    <section id="oem-form" class="section section-paper">
      <div class="container form-layout">
        <div v-reveal class="form-copy">
          <p class="eyebrow">{{ t('home.oemEyebrow') }}</p>
          <h2 class="section-title">{{ t('oem.formTitle') }}</h2>
          <p class="lede">{{ t('oem.formDesc') }}</p>
          <div class="form-meta">
            <p class="form-meta-label">{{ t('contact.phone') }}</p>
            <a :href="`tel:${site?.servicePhone || '400-800-2026'}`" class="form-phone">
              {{ site?.servicePhone || '400-800-2026' }}
            </a>
            <p class="form-hours">
              {{ t('contact.hours') }} · {{ site?.serviceHours || '09:00–18:00' }}
            </p>
          </div>
        </div>
        <div v-reveal="{ delay: 100 }">
          <InquiryForm type="OEM" />
        </div>
      </div>
    </section>
  </div>
</template>

<style scoped>
.hero-actions {
  margin-top: 32px;
  display: flex;
  align-items: center;
  gap: 26px;
  flex-wrap: wrap;
}
.cap-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 0 1px;
  background: var(--line);
  border-top: 1px solid var(--line);
  border-bottom: 1px solid var(--line);
}
.cap-item {
  background: var(--ivory);
  padding: clamp(24px, 3vw, 38px) clamp(20px, 2.6vw, 34px);
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 210px;
}
.cap-index {
  font-size: 10px;
  letter-spacing: 0.18em;
  color: var(--caramel);
}
.cap-title {
  font-size: clamp(21px, 2.2vw, 28px);
}
.cap-desc {
  font-size: 12.5px;
  line-height: 1.85;
  color: var(--muted);
}
.image-band-media {
  position: relative;
  height: clamp(360px, 44vw, 560px);
}
.image-band-scrim {
  position: absolute;
  inset: 0;
  background: linear-gradient(90deg, rgba(20, 20, 20, 0.6) 0%, rgba(20, 20, 20, 0.1) 70%),
    linear-gradient(180deg, transparent 55%, rgba(20, 20, 20, 0.55));
}
.image-band-copy {
  position: absolute;
  left: 0;
  bottom: 0;
  right: 0;
  padding: 0 clamp(24px, 6vw, 90px) clamp(28px, 4vw, 54px);
  color: var(--ivory);
  max-width: 900px;
}
.image-band-eyebrow {
  font-size: 9.5px;
  letter-spacing: 0.28em;
  text-transform: uppercase;
  opacity: 0.65;
}
.image-band-title {
  margin-top: 14px;
  font-family: var(--font-serif);
  font-size: clamp(24px, 3.2vw, 42px);
  line-height: 1.35;
}
.image-band-stats {
  margin-top: 22px;
  display: flex;
  flex-wrap: wrap;
  gap: 12px 34px;
  font-size: 9.5px;
  letter-spacing: 0.2em;
  text-transform: uppercase;
  color: rgba(247, 243, 236, 0.68);
}
.process-layout {
  display: grid;
  grid-template-columns: minmax(0, 0.8fr) minmax(0, 1.2fr);
  gap: clamp(32px, 5vw, 84px);
  align-items: start;
}
.process-copy {
  position: sticky;
  top: calc(var(--header-h) + 30px);
}
.process-copy .section-title {
  margin-top: 16px;
}
.process-copy .lede {
  margin-top: 20px;
}
.process-list {
  border-top: 1px solid var(--line);
}
.process-item {
  display: flex;
  gap: 24px;
  padding: 24px 0;
  border-bottom: 1px solid var(--line);
}
.process-index {
  font-size: 10px;
  letter-spacing: 0.18em;
  color: var(--caramel);
  padding-top: 5px;
}
.process-title {
  font-size: clamp(20px, 2vw, 25px);
}
.process-desc {
  margin-top: 7px;
  font-size: 12.5px;
  line-height: 1.85;
  color: var(--muted);
}
.form-layout {
  display: grid;
  grid-template-columns: minmax(0, 0.85fr) minmax(0, 1.15fr);
  gap: clamp(32px, 5vw, 80px);
  align-items: start;
}
.form-copy .section-title {
  margin-top: 16px;
}
.form-copy .lede {
  margin-top: 18px;
}
.form-meta {
  margin-top: 36px;
  padding-top: 24px;
  border-top: 1px solid var(--line);
}
.form-meta-label {
  font-size: 10px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: var(--muted);
}
.form-phone {
  display: inline-block;
  margin-top: 8px;
  font-family: var(--font-serif);
  font-size: 30px;
  color: var(--caramel);
}
.form-hours {
  margin-top: 10px;
  font-size: 11px;
  color: var(--muted);
  letter-spacing: 0.06em;
}
@media (max-width: 900px) {
  .cap-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .process-layout {
    grid-template-columns: 1fr;
  }
  .process-copy {
    position: static;
  }
  .form-layout {
    grid-template-columns: 1fr;
  }
}
@media (max-width: 560px) {
  .cap-grid {
    grid-template-columns: 1fr;
  }
  .cap-item {
    min-height: 0;
  }
}
</style>
