<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { api } from '@/api'
import type { CmsArticle, CmsAsset, CmsFactory, HomeData, ProductCard } from '@/api/types'
import { t, tl, typeLabel } from '@/i18n'
import { applySeo, metaText } from '@/utils/seo'
import { generatedImage, imageOr } from '@/utils/image'
import { date, number } from '@/utils/format'
import ProductCardView from '@/components/ProductCard.vue'
import SectionHead from '@/components/SectionHead.vue'

const home = ref<HomeData | null>(null)
const loading = ref(true)
const error = ref(false)

const factory = computed<CmsFactory | null>(() => home.value?.factory || null)
const products = computed<ProductCard[]>(() => home.value?.products || [])
const assets = computed<CmsAsset[]>(() => (home.value?.assets || []).slice(0, 5))
const articles = computed<CmsArticle[]>(() => (home.value?.articles || []).slice(0, 4))

const heroImage = computed(() =>
  imageOr(
    home.value?.banners?.[0]?.imageUrl,
    'premium sock brand hero image, warm neutral studio, folded merino wool socks on linen, soft shadows, cinematic wide composition',
    'landscape_16_9'
  )
)

const craftImage = computed(() =>
  imageOr(
    assets.value.find((a) => a.assetType === 'EQUIPMENT')?.url,
    'close up of circular sock knitting machine needles and yarn cones, industrial detail, warm light',
    'landscape_4_3'
  )
)

const wholesaleImage = generatedImage(
  'warehouse shelves stacked with neatly packaged socks in neutral kraft boxes, soft daylight, wholesale fulfillment, clean editorial photography',
  'landscape_4_3'
)
const oemImage = generatedImage(
  'sock development table with yarn cones, colour swatches, sketches and knitted samples, warm workshop light, editorial photography',
  'landscape_4_3'
)

const capacityValue = computed(() => {
  const text = factory.value?.monthlyCapacity || ''
  const match = text.match(/[\d.]+\s*万双/)
  return match ? match[0].replace(/\s+/g, ' ') : text
})

const needleValue = computed(() => {
  const text = factory.value?.needleTypes || ''
  const nums = text.match(/\d{3}/g)
  return nums && nums.length ? `${Array.from(new Set(nums)).join(' / ')} 针` : text
})

const moq = computed(() => home.value?.site?.wholesaleMoq || '100')

async function load() {
  loading.value = true
  error.value = false
  try {
    const data = await api.home()
    home.value = data
    applySeo({
      title: data.site?.seoTitle,
      description: data.site?.seoDescription,
      keywords: data.site?.seoKeywords
    })
  } catch {
    error.value = true
    applySeo()
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="home">
    <section class="hero">
      <div class="hero-media">
        <img :src="heroImage" alt="孔雀鸟袜业" loading="lazy" decoding="async" />
      </div>
      <div class="hero-scrim" aria-hidden="true" />
      <div class="hero-content container-wide">
        <p class="hero-eyebrow">{{ t('home.eyebrow') }}</p>
        <h1 class="hero-title">{{ t('home.heroTitle') }}</h1>
        <p class="hero-desc">{{ t('home.heroDesc') }}</p>
        <div class="hero-actions">
          <RouterLink to="/products" class="btn btn--light">{{ t('home.heroPrimary') }}</RouterLink>
          <RouterLink to="/factory" class="hero-text-link">
            {{ t('home.heroSecondary') }} <span aria-hidden="true">→</span>
          </RouterLink>
        </div>
      </div>
      <div class="hero-foot container-wide">
        <span>{{ t('common.tagline') }}</span>
        <span class="hero-foot-mid">
          {{ factory?.machineCount || 128 }} {{ t('factory.machineUnit') }} ·
          {{ factory?.areaSqm ? number(factory.areaSqm) : '12,000' }} ㎡
        </span>
        <span>ZHUJI · ZHEJIANG · CN</span>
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
      <section class="stats-bar">
        <div class="container stats-grid">
          <div v-reveal class="stat">
            <p class="stat-value">{{ factory?.areaSqm ? number(factory.areaSqm) : '12,000' }}</p>
            <p class="stat-label">{{ t('home.statArea') }} · ㎡</p>
          </div>
          <div v-reveal="{ delay: 80 }" class="stat">
            <p class="stat-value">{{ factory?.machineCount || 128 }}</p>
            <p class="stat-label">{{ t('home.statMachines') }} · {{ t('factory.machineUnit') }}</p>
          </div>
          <div v-reveal="{ delay: 160 }" class="stat">
            <p class="stat-value stat-value--sm">{{ capacityValue || '120 万双' }}</p>
            <p class="stat-label">{{ t('home.statCapacity') }}</p>
          </div>
          <div v-reveal="{ delay: 240 }" class="stat">
            <p class="stat-value stat-value--sm">{{ needleValue || '144 / 168 / 200 针' }}</p>
            <p class="stat-label">{{ t('home.statNeedles') }}</p>
          </div>
        </div>
      </section>

      <section class="section">
        <div class="container">
          <SectionHead
            v-reveal
            :eyebrow="t('home.featuredEyebrow')"
            :title="t('home.featuredTitle')"
            :desc="t('home.featuredDesc')"
            link-to="/products"
            :link-text="t('common.viewAll')"
          />
          <div v-if="loading" class="product-grid">
            <div v-for="i in 4" :key="i" class="product-skeleton">
              <div class="skeleton ratio-43" />
              <div class="skeleton skeleton-line" />
            </div>
          </div>
          <div v-else class="product-grid">
            <ProductCardView
              v-for="(product, index) in products"
              :key="product.id"
              v-reveal="{ delay: index * 70 }"
              :product="product"
            />
          </div>
        </div>
      </section>

      <section class="section section-paper">
        <div class="container craft-grid">
          <div v-reveal class="craft-copy">
            <p class="eyebrow">{{ t('home.craftEyebrow') }}</p>
            <h2 class="section-title">{{ t('home.craftTitle') }}</h2>
            <p class="lede">{{ t('home.craftDesc') }}</p>
            <div class="craft-list">
              <article class="craft-item">
                <span class="craft-index">01</span>
                <div>
                  <h3 class="craft-item-title">{{ t('home.craft1Title') }}</h3>
                  <p class="craft-item-desc">{{ t('home.craft1Desc') }}</p>
                </div>
              </article>
              <article class="craft-item">
                <span class="craft-index">02</span>
                <div>
                  <h3 class="craft-item-title">{{ t('home.craft2Title') }}</h3>
                  <p class="craft-item-desc">{{ t('home.craft2Desc') }}</p>
                </div>
              </article>
              <article class="craft-item">
                <span class="craft-index">03</span>
                <div>
                  <h3 class="craft-item-title">{{ t('home.craft3Title') }}</h3>
                  <p class="craft-item-desc">{{ t('home.craft3Desc') }}</p>
                </div>
              </article>
            </div>
            <RouterLink to="/factory" class="text-link craft-link">
              {{ t('common.learnMore') }} <span aria-hidden="true">→</span>
            </RouterLink>
          </div>
          <figure v-reveal="{ delay: 120 }" class="craft-media media ratio-34">
            <img :src="craftImage" alt="袜机针筒与纱线" loading="lazy" decoding="async" />
            <figcaption class="craft-caption">
              <span>200N</span>
              <span>{{ t('factory.machineUnit') }}</span>
            </figcaption>
          </figure>
        </div>
      </section>

      <section class="section workshop">
        <div class="container">
          <SectionHead
            v-reveal
            :eyebrow="t('home.workshopEyebrow')"
            :title="t('home.workshopTitle')"
            :desc="t('home.workshopDesc')"
            link-to="/factory"
            :link-text="t('common.viewAll')"
          />
          <div class="workshop-grid">
            <figure
              v-for="(asset, index) in assets"
              :key="asset.id"
              v-reveal="{ delay: index * 70 }"
              class="workshop-item media"
              :class="`workshop-item--${index + 1}`"
            >
              <img
                :src="imageOr(asset.url, 'modern sock factory workshop, knitting machines, editorial photography')"
                :alt="asset.title"
                loading="lazy"
                decoding="async"
              />
              <figcaption class="workshop-caption">{{ asset.title }}</figcaption>
            </figure>
          </div>
        </div>
      </section>

      <section class="section">
        <div class="container">
          <SectionHead
            v-reveal
            :eyebrow="t('home.newsEyebrow')"
            :title="t('home.newsTitle')"
            :desc="t('home.newsDesc')"
            link-to="/news"
            :link-text="t('common.viewAll')"
          />
          <div class="journal-list">
            <RouterLink
              v-for="(article, index) in articles"
              :key="article.id"
              v-reveal="{ delay: index * 60 }"
              :to="`/news/${article.id}`"
              class="journal-row"
            >
              <span class="journal-date">{{ date(article.publishAt) }}</span>
              <span class="journal-type">{{ typeLabel(article.articleType) }}</span>
              <span class="journal-title">{{ tl(article.title, article.titleEn) }}</span>
              <span class="journal-arrow" aria-hidden="true">→</span>
            </RouterLink>
            <p v-if="!articles.length" class="status-block">{{ t('news.noResults') }}</p>
          </div>
        </div>
      </section>

      <section class="dual-entry">
        <RouterLink to="/wholesale" class="dual-panel">
          <img
            :src="wholesaleImage"
            alt="批发与代发"
            loading="lazy"
            decoding="async"
          />
          <span class="dual-scrim" aria-hidden="true" />
          <span class="dual-content">
            <span class="dual-eyebrow">{{ t('home.wholesaleEyebrow') }}</span>
            <span class="dual-title">{{ t('home.wholesaleTitle') }}</span>
            <span class="dual-desc">{{ t('home.wholesaleDesc') }}</span>
            <span class="dual-meta">{{ t('common.moq') }} {{ moq }} {{ t('common.pairs') }}</span>
            <span class="dual-cta">{{ t('home.dualCta') }} →</span>
          </span>
        </RouterLink>

        <RouterLink to="/oem" class="dual-panel">
          <img :src="oemImage" alt="OEM 与 ODM 定制" loading="lazy" decoding="async" />
          <span class="dual-scrim" aria-hidden="true" />
          <span class="dual-content">
            <span class="dual-eyebrow">{{ t('home.oemEyebrow') }}</span>
            <span class="dual-title">{{ t('home.oemTitle') }}</span>
            <span class="dual-desc">{{ t('home.oemDesc') }}</span>
            <span class="dual-meta">144 / 168 / 200N · OEM · ODM</span>
            <span class="dual-cta">{{ t('home.dualCta') }} →</span>
          </span>
        </RouterLink>
      </section>

      <section class="closing">
        <div class="container closing-inner">
          <p v-reveal class="closing-quote">{{ t('footer.intro') }}</p>
          <RouterLink v-reveal="{ delay: 100 }" to="/contact" class="btn btn--solid">
            {{ t('common.inquiry') }}
          </RouterLink>
        </div>
      </section>
    </template>
  </div>
</template>

<style scoped>
.hero {
  position: relative;
  min-height: 100svh;
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
  padding: calc(var(--header-h) + 40px) 0 34px;
  color: var(--ivory);
  overflow: hidden;
  background: var(--ink);
}
.hero-media {
  position: absolute;
  inset: 0;
  z-index: 0;
}
.hero-media img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transform: scale(1.02);
}
.hero-scrim {
  position: absolute;
  inset: 0;
  z-index: 1;
  background: linear-gradient(
      180deg,
      rgba(18, 18, 18, 0.58) 0%,
      rgba(18, 18, 18, 0.14) 34%,
      rgba(18, 18, 18, 0.78) 100%
    ),
    linear-gradient(90deg, rgba(18, 18, 18, 0.55) 0%, rgba(18, 18, 18, 0) 66%);
}
.hero-content {
  position: relative;
  z-index: 2;
  padding-bottom: clamp(48px, 7vh, 90px);
}
.hero-eyebrow {
  font-size: 10.5px;
  letter-spacing: 0.32em;
  text-transform: uppercase;
  color: rgba(247, 243, 236, 0.78);
  display: inline-flex;
  align-items: center;
  gap: 12px;
}
.hero-eyebrow::before {
  content: '';
  width: 34px;
  height: 1px;
  background: rgba(247, 243, 236, 0.55);
}
.hero-title {
  margin-top: 22px;
  font-size: clamp(46px, 7.4vw, 108px);
  line-height: 1.02;
  letter-spacing: -0.02em;
  white-space: pre-line;
  max-width: 15em;
  text-shadow: 0 2px 40px rgba(0, 0, 0, 0.18);
}
.hero-desc {
  margin-top: 26px;
  max-width: 480px;
  font-size: clamp(13px, 1.2vw, 15px);
  line-height: 1.9;
  color: rgba(247, 243, 236, 0.78);
}
.hero-actions {
  margin-top: 38px;
  display: flex;
  align-items: center;
  gap: 28px;
  flex-wrap: wrap;
}
.hero-text-link {
  font-size: 11px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  border-bottom: 1px solid rgba(247, 243, 236, 0.5);
  padding-bottom: 3px;
  display: inline-flex;
  gap: 8px;
  align-items: center;
  transition: gap 0.25s ease, color 0.25s ease;
}
.hero-text-link:hover {
  gap: 13px;
  color: var(--oat);
}
.hero-foot {
  position: relative;
  z-index: 2;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 20px;
  padding-top: 22px;
  border-top: 1px solid rgba(247, 243, 236, 0.22);
  font-size: 9.5px;
  letter-spacing: 0.2em;
  text-transform: uppercase;
  color: rgba(247, 243, 236, 0.6);
}
.hero-foot-mid {
  text-align: center;
}

.stats-bar {
  border-bottom: 1px solid var(--line);
  background: var(--paper);
}
.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
}
.stat {
  padding: clamp(26px, 3.6vw, 46px) clamp(12px, 2vw, 32px);
  border-left: 1px solid var(--line);
}
.stat:first-child {
  border-left: 0;
  padding-left: 0;
}
.stat-value {
  font-family: var(--font-serif);
  font-size: clamp(30px, 3.4vw, 46px);
  line-height: 1;
  letter-spacing: -0.01em;
}
.stat-value--sm {
  font-size: clamp(21px, 2.3vw, 30px);
  padding-top: 6px;
}
.stat-label {
  margin-top: 12px;
  font-size: 10px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: var(--muted);
}

.product-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: clamp(18px, 2.4vw, 34px);
}
.product-skeleton {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.skeleton-line {
  height: 18px;
  width: 70%;
}

.craft-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.05fr) minmax(0, 0.85fr);
  gap: clamp(36px, 6vw, 96px);
  align-items: center;
}
.craft-copy {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}
.craft-copy .section-title {
  margin-top: 18px;
}
.craft-copy .lede {
  margin-top: 22px;
}
.craft-list {
  width: 100%;
  margin-top: 40px;
  border-top: 1px solid var(--line);
}
.craft-item {
  display: flex;
  gap: 22px;
  padding: 22px 0;
  border-bottom: 1px solid var(--line);
}
.craft-index {
  font-size: 10px;
  letter-spacing: 0.18em;
  color: var(--caramel);
  padding-top: 5px;
}
.craft-item-title {
  font-size: 21px;
}
.craft-item-desc {
  margin-top: 7px;
  font-size: 12.5px;
  line-height: 1.8;
  color: var(--muted);
}
.craft-link {
  margin-top: 30px;
}
.craft-media {
  height: clamp(420px, 52vw, 620px);
}
.craft-caption {
  position: absolute;
  left: 0;
  bottom: 0;
  right: 0;
  display: flex;
  justify-content: space-between;
  padding: 14px 18px;
  background: rgba(28, 29, 31, 0.55);
  color: var(--ivory);
  font-size: 9.5px;
  letter-spacing: 0.2em;
}

.workshop {
  background: var(--oat);
}
.workshop-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  grid-auto-rows: clamp(150px, 17vw, 230px);
  gap: 14px;
}
.workshop-item {
  position: relative;
}
.workshop-item--1 {
  grid-column: span 2;
  grid-row: span 2;
}
.workshop-item--2 {
  grid-column: span 2;
}
.workshop-item--3 {
  grid-column: span 1;
}
.workshop-item--4 {
  grid-column: span 1;
}
.workshop-item--5 {
  display: none;
}
.workshop-caption {
  position: absolute;
  left: 14px;
  bottom: 12px;
  font-size: 9.5px;
  letter-spacing: 0.16em;
  color: var(--ivory);
  text-shadow: 0 1px 8px rgba(0, 0, 0, 0.4);
}
.workshop-item::after {
  content: '';
  position: absolute;
  inset: auto 0 0 0;
  height: 42%;
  background: linear-gradient(180deg, transparent, rgba(20, 20, 20, 0.42));
}

.journal-list {
  border-top: 1px solid var(--line);
}
.journal-row {
  display: grid;
  grid-template-columns: 120px 110px minmax(0, 1fr) 30px;
  align-items: center;
  gap: 24px;
  padding: 24px 0;
  border-bottom: 1px solid var(--line);
  transition: padding 0.3s ease, color 0.3s ease;
}
.journal-row:hover {
  color: var(--caramel);
  padding-left: 8px;
}
.journal-date {
  font-size: 10.5px;
  letter-spacing: 0.14em;
  color: var(--muted);
}
.journal-type {
  font-size: 9.5px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: var(--caramel);
}
.journal-title {
  font-family: var(--font-serif);
  font-size: clamp(19px, 2vw, 26px);
  line-height: 1.35;
}
.journal-arrow {
  justify-self: end;
  font-size: 15px;
}

.dual-entry {
  display: grid;
  grid-template-columns: 1fr 1fr;
  min-height: clamp(420px, 46vw, 560px);
}
.dual-panel {
  position: relative;
  display: flex;
  align-items: flex-end;
  padding: clamp(28px, 4vw, 56px);
  color: var(--ivory);
  overflow: hidden;
}
.dual-panel img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 1s cubic-bezier(0.2, 0.7, 0.2, 1);
}
.dual-panel:hover img {
  transform: scale(1.04);
}
.dual-scrim {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, rgba(20, 20, 20, 0.12) 20%, rgba(20, 20, 20, 0.72) 100%);
}
.dual-content {
  position: relative;
  z-index: 2;
  display: flex;
  flex-direction: column;
  gap: 12px;
  max-width: 420px;
}
.dual-eyebrow {
  font-size: 9.5px;
  letter-spacing: 0.26em;
  text-transform: uppercase;
  color: rgba(247, 243, 236, 0.7);
}
.dual-title {
  font-family: var(--font-serif);
  font-size: clamp(28px, 3.4vw, 44px);
  line-height: 1.15;
}
.dual-desc {
  font-size: 12.5px;
  line-height: 1.85;
  color: rgba(247, 243, 236, 0.74);
}
.dual-meta {
  font-size: 10px;
  letter-spacing: 0.16em;
  color: rgba(247, 243, 236, 0.58);
}
.dual-cta {
  margin-top: 8px;
  font-size: 10.5px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  border-bottom: 1px solid rgba(247, 243, 236, 0.5);
  align-self: flex-start;
  padding-bottom: 3px;
}

.closing {
  padding: clamp(64px, 8vw, 110px) 0;
  background: var(--paper);
  border-top: 1px solid var(--line);
}
.closing-inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 40px;
  flex-wrap: wrap;
}
.closing-quote {
  max-width: 760px;
  font-family: var(--font-serif);
  font-size: clamp(24px, 3.2vw, 40px);
  line-height: 1.4;
  letter-spacing: -0.005em;
}

@media (max-width: 1080px) {
  .product-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .workshop-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    grid-auto-rows: 200px;
  }
  .workshop-item--1 {
    grid-column: span 2;
    grid-row: span 1;
  }
  .workshop-item--2,
  .workshop-item--3,
  .workshop-item--4 {
    grid-column: span 1;
  }
  .workshop-item--4 {
    display: none;
  }
}

@media (max-width: 860px) {
  .hero {
    min-height: 92svh;
  }
  .hero-foot {
    display: none;
  }
  .hero-title {
    max-width: 100%;
  }
  .stats-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .stat {
    padding: 24px 18px;
  }
  .stat:nth-child(odd) {
    border-left: 0;
    padding-left: 0;
  }
  .stat:nth-child(n + 3) {
    border-top: 1px solid var(--line);
  }
  .craft-grid {
    grid-template-columns: 1fr;
  }
  .craft-media {
    height: 420px;
    order: -1;
  }
  .journal-row {
    grid-template-columns: 1fr 26px;
    grid-template-areas:
      'date arrow'
      'type arrow'
      'title arrow';
    gap: 4px 12px;
    padding: 20px 0;
  }
  .journal-date {
    grid-area: date;
  }
  .journal-type {
    grid-area: type;
  }
  .journal-title {
    grid-area: title;
    margin-top: 4px;
  }
  .journal-arrow {
    grid-area: arrow;
  }
  .dual-entry {
    grid-template-columns: 1fr;
    min-height: 0;
  }
  .dual-panel {
    min-height: 380px;
  }
  .closing-inner {
    flex-direction: column;
    align-items: flex-start;
  }
}

@media (max-width: 520px) {
  .product-grid {
    grid-template-columns: 1fr;
  }
  .workshop-grid {
    grid-template-columns: 1fr;
    grid-auto-rows: 220px;
  }
  .workshop-item--1,
  .workshop-item--2,
  .workshop-item--3 {
    grid-column: span 1;
  }
  .workshop-item--3 {
    display: none;
  }
}
</style>
