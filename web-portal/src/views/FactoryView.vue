<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { api } from '@/api'
import type { CmsAsset, CmsFactory } from '@/api/types'
import { t, tl } from '@/i18n'
import { applySeo } from '@/utils/seo'
import { generatedImage, imageOr } from '@/utils/image'
import { number } from '@/utils/format'

const factory = ref<CmsFactory | null>(null)
const assets = ref<CmsAsset[]>([])
const loading = ref(true)
const error = ref(false)

const intro = computed(() => tl(factory.value?.intro, factory.value?.introEn) || t('factory.desc'))
const qcSteps = computed(() =>
  (factory.value?.qcProcess || '')
    .split(/→|->|>/)
    .map((step) => step.trim())
    .filter(Boolean)
)
const certs = computed(() =>
  (factory.value?.certifications || '')
    .split(/[；;]/)
    .map((item) => item.trim())
    .filter(Boolean)
)
const gallery = computed(() => assets.value.filter((a) => a.assetType !== 'VIDEO').slice(0, 4))
const videoCover = computed(() =>
  imageOr(
    factory.value?.videoUrl,
    'factory workshop video cover, circular knitting machines and warm lighting, wide shot',
    'landscape_16_9'
  )
)
const workshopImage = computed(() =>
  imageOr(
    assets.value.find((a) => a.assetType === 'WORKSHOP')?.url,
    'modern circular sock knitting machines in a clean bright factory, wide angle',
    'landscape_4_3'
  )
)

async function load() {
  loading.value = true
  error.value = false
  try {
    const [f, home] = await Promise.all([api.factory(), api.home()])
    factory.value = f
    assets.value = home.assets || []
    applySeo({
      title: `${t('factory.eyebrow')} - ${t('common.brand')}`,
      description: intro.value,
      keywords: '袜机工厂,袜子工厂,袜业代工,诸暨袜业,工厂实力,月产能'
    })
  } catch {
    error.value = true
    applySeo({ title: `${t('factory.eyebrow')} - ${t('common.brand')}` })
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="inner-page">
    <section class="page-hero page-hero--oat">
      <div class="container">
        <p class="eyebrow">{{ t('factory.eyebrow') }}</p>
        <h1 class="display">{{ t('factory.title') }}</h1>
        <p class="lede">{{ intro }}</p>
        <div class="hero-actions">
          <RouterLink to="/contact" class="btn btn--solid">{{ t('common.inquiry') }}</RouterLink>
          <RouterLink to="/products" class="text-link">
            {{ t('nav.products') }} <span aria-hidden="true">→</span>
          </RouterLink>
        </div>
      </div>
    </section>

    <div v-if="error" class="container">
      <div class="status-block">
        <p>{{ t('common.error') }}</p>
        <button type="button" class="btn" style="margin-top: 18px" @click="load">
          {{ t('common.retry') }}
        </button>
      </div>
    </div>

    <template v-else>
      <section class="facts">
        <div class="container facts-grid">
          <div v-reveal class="fact">
            <p class="fact-value">{{ number(factory?.areaSqm) }}</p>
            <p class="fact-label">{{ t('factory.areaSqm') }} · ㎡</p>
          </div>
          <div v-reveal="{ delay: 80 }" class="fact">
            <p class="fact-value">{{ factory?.machineCount || 128 }}</p>
            <p class="fact-label">{{ t('factory.machines') }} · {{ t('factory.machineUnit') }}</p>
          </div>
          <div v-reveal="{ delay: 160 }" class="fact">
            <p class="fact-value fact-value--sm">120 万双</p>
            <p class="fact-label">{{ t('factory.monthlyCapacity') }}</p>
          </div>
          <div v-reveal="{ delay: 240 }" class="fact">
            <p class="fact-value fact-value--sm">144 / 168 / 200</p>
            <p class="fact-label">{{ t('factory.needleTypes') }}</p>
          </div>
        </div>
      </section>

      <section class="section">
        <div class="container capacity-grid">
          <div v-reveal class="capacity-copy">
            <p class="eyebrow">{{ t('factory.capacityTitle') }}</p>
            <h2 class="section-title">{{ factory?.name || '孔雀鸟袜业智造工厂' }}</h2>
            <div class="spec-list">
              <div class="spec-row">
                <span class="spec-key">{{ t('factory.needleTypes') }}</span>
                <span class="spec-value">{{ factory?.needleTypes || '—' }}</span>
              </div>
              <div class="spec-row">
                <span class="spec-key">{{ t('factory.monthlyCapacity') }}</span>
                <span class="spec-value">{{ factory?.monthlyCapacity || '—' }}</span>
              </div>
              <div class="spec-row">
                <span class="spec-key">{{ t('factory.finishing') }}</span>
                <span class="spec-value">{{ factory?.finishing || '—' }}</span>
              </div>
              <div class="spec-row">
                <span class="spec-key">{{ t('factory.certTitle') }}</span>
                <span class="spec-value">{{ factory?.certifications || '—' }}</span>
              </div>
            </div>
          </div>
          <figure v-reveal="{ delay: 100 }" class="media ratio-43 capacity-media">
            <img :src="workshopImage" alt="袜机车间" loading="lazy" decoding="async" />
          </figure>
        </div>
      </section>

      <section class="section section-paper">
        <div class="container">
          <div v-reveal class="qc-head">
            <p class="eyebrow">{{ t('factory.eyebrow') }}</p>
            <h2 class="section-title">{{ t('factory.qcTitle') }}</h2>
          </div>
          <ol class="qc-grid">
            <li
              v-for="(step, index) in qcSteps"
              :key="step"
              v-reveal="{ delay: index * 60 }"
              class="qc-step"
            >
              <span class="qc-index">{{ String(index + 1).padStart(2, '0') }}</span>
              <span class="qc-name">{{ step }}</span>
            </li>
          </ol>
          <p v-if="!qcSteps.length" class="status-block">{{ t('common.empty') }}</p>
        </div>
      </section>

      <section class="section">
        <div class="container cert-grid">
          <div v-reveal class="cert-block">
            <p class="eyebrow">{{ t('factory.certTitle') }}</p>
            <ul class="cert-list">
              <li v-for="cert in certs" :key="cert" class="cert-item">
                <span class="cert-mark">✓</span>
                <span>{{ cert }}</span>
              </li>
              <li v-if="!certs.length" class="cert-item muted">{{ t('common.empty') }}</li>
            </ul>
            <p class="cert-note">{{ t('footer.note') }}</p>
          </div>
          <div v-reveal="{ delay: 100 }" class="case-block">
            <p class="eyebrow">{{ t('factory.casesTitle') }}</p>
            <p class="case-copy">{{ factory?.cases || t('common.empty') }}</p>
            <RouterLink to="/oem" class="text-link">
              {{ t('nav.oem') }} <span aria-hidden="true">→</span>
            </RouterLink>
          </div>
        </div>
      </section>

      <section class="section section-oat">
        <div class="container">
          <div class="section-head">
            <div class="section-head-copy">
              <p class="eyebrow">{{ t('factory.galleryTitle') }}</p>
              <h2 class="section-title">{{ t('home.workshopTitle') }}</h2>
            </div>
          </div>
          <div class="gallery">
            <figure
              v-for="(asset, index) in gallery"
              :key="asset.id"
              v-reveal="{ delay: index * 70 }"
              class="gallery-item media"
            >
              <img
                :src="imageOr(asset.url, 'sock factory workshop editorial photography, warm light')"
                :alt="asset.title"
                loading="lazy"
                decoding="async"
              />
              <figcaption class="gallery-caption">{{ asset.title }}</figcaption>
            </figure>
          </div>

          <div v-reveal class="video-block">
            <div class="media video-cover">
              <img :src="videoCover" :alt="t('factory.videoTitle')" loading="lazy" decoding="async" />
              <span class="video-scrim" aria-hidden="true" />
              <span class="video-play" aria-hidden="true">▶</span>
              <div class="video-meta">
                <span class="video-label">{{ t('factory.videoTitle') }}</span>
                <span class="video-sub">{{ factory?.name || '' }}</span>
              </div>
            </div>
          </div>
        </div>
      </section>

      <section class="cta-band">
        <div class="container cta-inner">
          <div>
            <p class="eyebrow">{{ t('nav.factory') }}</p>
            <h2 class="cta-title">{{ t('contact.visit') }}</h2>
          </div>
          <div class="cta-actions">
            <RouterLink to="/contact" class="btn btn--light">{{ t('common.contact') }}</RouterLink>
            <RouterLink to="/wholesale" class="text-link cta-link">
              {{ t('nav.wholesale') }} <span aria-hidden="true">→</span>
            </RouterLink>
          </div>
        </div>
      </section>
    </template>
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
.facts {
  border-bottom: 1px solid var(--line);
  background: var(--paper);
}
.facts-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
}
.fact {
  padding: clamp(24px, 3.4vw, 42px) clamp(12px, 2vw, 28px);
  border-left: 1px solid var(--line);
}
.fact:first-child {
  border-left: 0;
  padding-left: 0;
}
.fact-value {
  font-family: var(--font-serif);
  font-size: clamp(28px, 3.4vw, 44px);
  line-height: 1;
}
.fact-value--sm {
  font-size: clamp(20px, 2.2vw, 28px);
  padding-top: 6px;
}
.fact-label {
  margin-top: 12px;
  font-size: 10px;
  letter-spacing: 0.14em;
  text-transform: uppercase;
  color: var(--muted);
}
.capacity-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1.05fr);
  gap: clamp(36px, 6vw, 92px);
  align-items: start;
}
.capacity-copy .section-title {
  margin-top: 18px;
}
.spec-list {
  margin-top: 34px;
  border-top: 1px solid var(--line);
}
.spec-row {
  display: grid;
  grid-template-columns: 150px minmax(0, 1fr);
  gap: 20px;
  padding: 18px 0;
  border-bottom: 1px solid var(--line);
  font-size: 13px;
}
.spec-key {
  font-size: 10px;
  letter-spacing: 0.14em;
  text-transform: uppercase;
  color: var(--muted);
  padding-top: 2px;
}
.spec-value {
  line-height: 1.75;
}
.capacity-media {
  min-height: 380px;
  height: 100%;
}
.qc-head .section-title:empty {
  display: none;
}
.qc-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 1px;
  background: var(--line);
  border: 1px solid var(--line);
  margin-top: 36px;
}
.qc-step {
  background: var(--paper);
  padding: clamp(22px, 3vw, 34px);
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.qc-index {
  font-size: 10px;
  letter-spacing: 0.2em;
  color: var(--caramel);
}
.qc-name {
  font-family: var(--font-serif);
  font-size: clamp(18px, 1.8vw, 24px);
  line-height: 1.4;
}
.cert-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: clamp(28px, 5vw, 80px);
}
.cert-list {
  margin-top: 26px;
  border-top: 1px solid var(--line);
}
.cert-item {
  display: flex;
  gap: 12px;
  padding: 15px 0;
  border-bottom: 1px solid var(--line);
  font-size: 13px;
  line-height: 1.7;
}
.cert-mark {
  color: var(--caramel);
  font-size: 11px;
}
.cert-note {
  margin-top: 20px;
  font-size: 10.5px;
  color: var(--muted);
}
.case-block {
  background: var(--paper);
  border: 1px solid var(--line);
  padding: clamp(26px, 3.6vw, 44px);
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}
.case-copy {
  margin: 24px 0 30px;
  font-family: var(--font-serif);
  font-size: clamp(20px, 2.2vw, 28px);
  line-height: 1.55;
}
.gallery {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}
.gallery-item {
  aspect-ratio: 4 / 3;
}
.gallery-caption {
  position: absolute;
  left: 16px;
  bottom: 14px;
  font-size: 10px;
  letter-spacing: 0.14em;
  color: var(--ivory);
  text-shadow: 0 1px 8px rgba(0, 0, 0, 0.45);
}
.gallery-item::after {
  content: '';
  position: absolute;
  inset: auto 0 0 0;
  height: 40%;
  background: linear-gradient(180deg, transparent, rgba(20, 20, 20, 0.4));
}
.video-block {
  margin-top: 16px;
}
.video-cover {
  aspect-ratio: 16 / 8.5;
}
.video-scrim {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, rgba(20, 20, 20, 0.08), rgba(20, 20, 20, 0.55));
}
.video-play {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  width: 68px;
  height: 68px;
  border: 1px solid rgba(247, 243, 236, 0.6);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--ivory);
  font-size: 15px;
  padding-left: 3px;
  background: rgba(20, 20, 20, 0.18);
}
.video-meta {
  position: absolute;
  left: clamp(18px, 3vw, 34px);
  bottom: clamp(18px, 3vw, 30px);
  display: flex;
  flex-direction: column;
  gap: 6px;
  color: var(--ivory);
}
.video-label {
  font-family: var(--font-serif);
  font-size: clamp(19px, 2.2vw, 26px);
}
.video-sub {
  font-size: 9.5px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  opacity: 0.7;
}
.cta-band {
  background: var(--green);
  color: var(--ivory);
  padding: clamp(48px, 6vw, 82px) 0;
}
.cta-inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 32px;
  flex-wrap: wrap;
}
.cta-title {
  margin-top: 14px;
  font-size: clamp(24px, 3.2vw, 40px);
  line-height: 1.3;
  white-space: pre-line;
}
.cta-actions {
  display: flex;
  align-items: center;
  gap: 24px;
  flex-wrap: wrap;
}
.cta-link {
  color: var(--ivory);
}
@media (max-width: 900px) {
  .capacity-grid {
    grid-template-columns: 1fr;
  }
  .facts-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .fact {
    padding: 24px 16px;
  }
  .fact:nth-child(odd) {
    border-left: 0;
    padding-left: 0;
  }
  .fact:nth-child(n + 3) {
    border-top: 1px solid var(--line);
  }
  .qc-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .cert-grid {
    grid-template-columns: 1fr;
  }
}
@media (max-width: 640px) {
  .qc-grid {
    grid-template-columns: 1fr;
  }
  .gallery {
    grid-template-columns: 1fr;
  }
  .spec-row {
    grid-template-columns: 1fr;
    gap: 6px;
  }
  .video-cover {
    aspect-ratio: 4 / 3;
  }
}
</style>
