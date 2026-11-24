<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { api } from '@/api'
import type { PdColor, ProductDetail } from '@/api/types'
import { t, tl } from '@/i18n'
import { applySeo, metaText } from '@/utils/seo'
import { imageOr } from '@/utils/image'
import { money, tierRange } from '@/utils/format'
import { loadSite, site } from '@/stores/site'

const route = useRoute()
const product = ref<ProductDetail | null>(null)
const loading = ref(true)
const error = ref(false)
const activeImage = ref('')
const selectedColorId = ref<number | null>(null)
const selectedSizeId = ref<number | null>(null)
const copied = ref(false)

const mallBase =
  (import.meta.env.VITE_H5_BASE as string) || `${location.protocol}//${location.hostname}:5185`
const productMallUrl = computed(() => `${mallBase}/#/product/${route.params.id}`)

const title = computed(() => tl(product.value?.name, product.value?.nameEn))
const description = computed(
  () =>
    tl(product.value?.description, product.value?.descriptionEn) || t('detail.descMissing')
)
const colors = computed<PdColor[]>(() => product.value?.colors || [])
const sizes = computed(() => product.value?.sizes || [])
const selectedColor = computed(
  () => colors.value.find((c) => c.id === selectedColorId.value) || null
)
const selectedColorName = computed(() =>
  selectedColor.value ? tl(selectedColor.value.colorName, selectedColor.value.colorNameEn) : ''
)
const selectedSku = computed(
  () =>
    product.value?.skus.find(
      (s) => s.colorId === selectedColorId.value && s.sizeId === selectedSizeId.value
    ) || null
)
const price = computed(() => {
  if (selectedSku.value) return selectedSku.value.retailPrice
  const prices = (product.value?.skus || []).map((s) => s.retailPrice).filter((p) => p > 0)
  return prices.length ? Math.min(...prices) : 0
})
const memberPrice = computed(() => selectedSku.value?.memberPrice || 0)

const availableSizeIds = computed(() => {
  const set = new Set<number>()
  ;(product.value?.skus || []).forEach((sku) => {
    if (sku.colorId === selectedColorId.value && sku.available > 0) set.add(sku.sizeId)
  })
  return set
})

const galleryImages = computed(() => {
  const images = product.value?.images || []
  const main = images.filter((i) => i.imageType !== 'COLOR')
  const urls = (main.length ? main : images).map((i) => i.url)
  return Array.from(new Set(urls))
})

const mainImage = computed(() =>
  imageOr(
    activeImage.value,
    `premium ${product.value?.material || 'cotton'} socks product photography, warm neutral tones, soft natural light`,
    'landscape_4_3'
  )
)

const safetyLabel = computed(() => {
  const code = (product.value?.safetyCategory || '').trim().toUpperCase()
  if (code === 'A') return t('detail.safetyA')
  if (code === 'B') return t('detail.safetyB')
  if (code === 'C') return t('detail.safetyC')
  return product.value?.safetyCategory || '—'
})

const complianceRows = computed(() => {
  const p = product.value
  if (!p) return []
  return [
    { label: t('detail.manufacturer'), value: p.manufacturer || '—' },
    { label: t('detail.address'), value: p.manufacturerAddr || '—' },
    { label: t('detail.spec'), value: p.spec || '—' },
    { label: t('detail.safety'), value: safetyLabel.value },
    { label: t('detail.standard'), value: p.execStandard || '—' },
    { label: t('detail.grade'), value: p.qualityGrade || '—' },
    { label: t('detail.care'), value: p.careMethod || '—' },
    { label: t('detail.origin'), value: p.origin || '—' },
    { label: t('detail.colorDiff'), value: p.colorDiffNotice || '—' }
  ]
})

const quickSpecs = computed(() => {
  const p = product.value
  if (!p) return []
  return [
    { label: t('detail.needles'), value: p.needleCount ? `${p.needleCount}N` : '—' },
    { label: t('detail.craft'), value: p.craft || '—' },
    { label: t('detail.material'), value: p.material || '—' },
    { label: t('detail.thickness'), value: p.thickness || '—' },
    { label: t('detail.season'), value: p.season || '—' },
    { label: t('detail.scene'), value: p.scene || '—' }
  ]
})

const wholesaleMoq = computed(() => site.value?.wholesaleMoq || '100')

function pickInitial() {
  const p = product.value
  if (!p) return
  const firstColor =
    p.colors.find((color) => p.skus.some((sku) => sku.colorId === color.id)) || p.colors[0]
  selectedColorId.value = firstColor?.id ?? null
  const available = p.skus.filter(
    (sku) => sku.colorId === selectedColorId.value && sku.available > 0
  )
  selectedSizeId.value = (available[0] || p.skus[0])?.sizeId ?? null
  activeImage.value =
    p.images.find((i) => i.imageType === 'MAIN')?.url ||
    p.images[0]?.url ||
    p.skus[0]?.imageUrl ||
    ''
}

function selectColor(id: number) {
  selectedColorId.value = id
  const p = product.value
  if (!p) return
  const available = p.skus.filter((sku) => sku.colorId === id && sku.available > 0)
  if (!available.some((sku) => sku.sizeId === selectedSizeId.value)) {
    selectedSizeId.value = available[0]?.sizeId ?? p.skus.find((sku) => sku.colorId === id)?.sizeId ?? null
  }
  const colorImage =
    p.images.find((i) => i.colorId === id && i.imageType === 'COLOR')?.url ||
    p.skus.find((sku) => sku.colorId === id)?.imageUrl
  if (colorImage) activeImage.value = colorImage
}

function selectSize(id: number) {
  if (!availableSizeIds.value.has(id)) return
  selectedSizeId.value = id
}

function openMall() {
  window.open(productMallUrl.value, '_blank', 'noopener')
}

async function copyProductLink() {
  try {
    await navigator.clipboard.writeText(productMallUrl.value)
    copied.value = true
    window.setTimeout(() => (copied.value = false), 2000)
  } catch {
    window.prompt('复制商品链接', productMallUrl.value)
  }
}

async function load() {
  loading.value = true
  error.value = false
  try {
    const data = await api.product(String(route.params.id))
    product.value = data
    pickInitial()
    applySeo({
      title: `${tl(data.name, data.nameEn)} - ${t('common.brand')}`,
      description: metaText(tl(data.description, data.descriptionEn)) || t('products.desc'),
      keywords: [data.name, data.material, data.craft, data.scene, '袜子']
        .filter(Boolean)
        .join(',')
    })
  } catch {
    error.value = true
    product.value = null
    applySeo({ title: `${t('nav.products')} - ${t('common.brand')}` })
  } finally {
    loading.value = false
  }
}

watch(
  () => route.params.id,
  () => load()
)

onMounted(() => {
  loadSite().catch(() => undefined)
  load()
})
</script>

<template>
  <div class="inner-page">
    <div class="container detail-wrap">
      <nav class="breadcrumb">
        <RouterLink to="/">{{ t('common.brand') }}</RouterLink>
        <span class="sep">/</span>
        <RouterLink to="/products">{{ t('nav.products') }}</RouterLink>
        <span class="sep">/</span>
        <span>{{ title || t('common.loading') }}</span>
      </nav>

      <div v-if="loading" class="detail-skeleton">
        <div class="skeleton detail-skeleton-media" />
        <div class="detail-skeleton-info">
          <div class="skeleton" style="height: 30px; width: 60%" />
          <div class="skeleton" style="height: 16px; width: 40%" />
          <div class="skeleton" style="height: 90px; width: 100%" />
        </div>
      </div>

      <div v-else-if="error || !product" class="status-block">
        <p>{{ t('common.error') }}</p>
        <button type="button" class="btn" style="margin-top: 18px" @click="load">
          {{ t('common.retry') }}
        </button>
      </div>

      <template v-else>
        <article class="detail-grid">
          <div class="gallery">
            <div class="media ratio-43 detail-main">
              <img :src="mainImage" :alt="title" loading="lazy" decoding="async" />
            </div>
            <div v-if="galleryImages.length > 1" class="thumbs">
              <button
                v-for="(url, index) in galleryImages"
                :key="url"
                type="button"
                class="thumb"
                :class="{ active: activeImage === url }"
                @click="activeImage = url"
              >
                <img :src="url" :alt="`${title} ${index + 1}`" loading="lazy" decoding="async" />
              </button>
            </div>
          </div>

          <div class="detail-info">
            <p class="eyebrow">{{ product.brand || t('common.brand') }} · {{ product.spuNo }}</p>
            <h1 class="detail-title">{{ title }}</h1>
            <div class="price-row">
              <span class="price">¥{{ money(price) }}</span>
              <span v-if="memberPrice" class="member-price">
                {{ t('common.memberPrice') }} ¥{{ money(memberPrice) }}
              </span>
            </div>
            <p class="detail-desc">{{ description }}</p>

            <div class="selector">
              <div class="selector-head">
                <span class="selector-label">{{ t('detail.color') }}</span>
                <span class="selector-value">{{ selectedColorName }}</span>
              </div>
              <div class="color-row">
                <button
                  v-for="color in colors"
                  :key="color.id"
                  type="button"
                  class="color-dot"
                  :class="{ active: color.id === selectedColorId }"
                  :title="tl(color.colorName, color.colorNameEn)"
                  @click="selectColor(color.id)"
                >
                  <span :style="{ background: color.rgb || '#ddd' }" />
                </button>
              </div>

              <div class="selector-head size-head">
                <span class="selector-label">{{ t('detail.size') }}</span>
                <RouterLink to="/size-guide" class="size-guide-link">
                  {{ t('detail.sizeGuideLink') }} →
                </RouterLink>
              </div>
              <div class="size-row">
                <button
                  v-for="size in sizes"
                  :key="size.id"
                  type="button"
                  class="size-chip"
                  :class="{ active: size.id === selectedSizeId }"
                  :disabled="!availableSizeIds.has(size.id)"
                  @click="selectSize(size.id)"
                >
                  {{ size.sizeName }}
                </button>
              </div>
              <p v-if="!availableSizeIds.size" class="stock-note out">
                {{ t('detail.colorUnavailable') }}
              </p>
              <p v-else-if="selectedSku" class="stock-note">
                {{ t('detail.stock') }} · {{ selectedSku.available }}
                <span class="stock-code">{{ selectedSku.skuCode }}</span>
              </p>
            </div>

            <div class="cta-row">
              <button type="button" class="btn btn--solid" @click="openMall">
                {{ t('detail.ctaMall') }}
              </button>
              <button type="button" class="btn" @click="copyProductLink">
                {{ copied ? t('detail.copied') : t('detail.copyLink') }}
              </button>
              <RouterLink to="/contact?type=WHOLESALE" class="text-link cta-inquiry">
                {{ t('detail.ctaInquiry') }} <span aria-hidden="true">→</span>
              </RouterLink>
            </div>

            <p class="channel-note" style="margin-top: 10px">{{ t('detail.miniNote') }}</p>

            <dl class="quick-specs">
              <div v-for="spec in quickSpecs" :key="spec.label" class="quick-spec">
                <dt>{{ spec.label }}</dt>
                <dd>{{ spec.value }}</dd>
              </div>
            </dl>
          </div>
        </article>

        <section class="detail-section">
          <div class="detail-section-grid">
            <div v-reveal class="fiber-block">
              <p class="eyebrow">{{ t('detail.fiberTitle') }}</p>
              <h2 class="sub-title">{{ t('detail.fiberTitle') }}</h2>
              <ul class="fiber-list">
                <li v-for="fiber in product.fibers" :key="fiber.id" class="fiber-item">
                  <div class="fiber-head">
                    <span>{{ fiber.fiberName }}</span>
                    <span>{{ Number(fiber.percent) }}%</span>
                  </div>
                  <div class="fiber-track">
                    <span
                      class="fiber-bar"
                      :style="{ width: `${Math.min(Number(fiber.percent), 100)}%` }"
                    />
                  </div>
                </li>
                <li v-if="!product.fibers.length" class="muted">
                  {{ t('footer.note') }}
                </li>
              </ul>
            </div>

            <div v-reveal="{ delay: 100 }" class="compliance-block">
              <p class="eyebrow">{{ t('detail.complianceTitle') }}</p>
              <h2 class="sub-title">{{ t('detail.complianceTitle') }}</h2>
              <dl class="compliance-list">
                <div v-for="row in complianceRows" :key="row.label" class="compliance-row">
                  <dt>{{ row.label }}</dt>
                  <dd>{{ row.value }}</dd>
                </div>
              </dl>
            </div>
          </div>
        </section>

        <section class="detail-section">
          <div class="detail-section-grid">
            <div v-reveal class="tier-block">
              <p class="eyebrow">{{ t('detail.wholesaleTitle') }}</p>
              <h2 class="sub-title">{{ t('detail.wholesaleTitle') }}</h2>
              <div class="table-scroll">
                <table class="data-table">
                  <thead>
                    <tr>
                      <th>{{ t('detail.qtyRange') }} ({{ t('common.pairs') }})</th>
                      <th>{{ t('detail.unitPrice') }}</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr v-for="tier in product.wholesalePrices" :key="tier.id">
                      <td>{{ tierRange(tier.minQty, tier.maxQty) }}</td>
                      <td>¥{{ money(tier.price) }}</td>
                    </tr>
                    <tr v-if="!product.wholesalePrices.length">
                      <td colspan="2" class="muted">{{ t('common.empty') }}</td>
                    </tr>
                  </tbody>
                </table>
              </div>
              <p class="tier-note">
                {{ t('common.moq') }} · {{ wholesaleMoq }} {{ t('common.pairs') }} ·
                {{ t('wholesale.tiersDesc') }}
              </p>
              <RouterLink to="/contact?type=WHOLESALE" class="text-link tier-link">
                {{ t('common.inquiry') }} <span aria-hidden="true">→</span>
              </RouterLink>
            </div>

            <div v-reveal="{ delay: 100 }" class="size-block">
              <p class="eyebrow">{{ t('nav.sizeGuide') }}</p>
              <h2 class="sub-title">{{ t('size.title') }}</h2>
              <div class="table-scroll">
                <table class="data-table">
                  <thead>
                    <tr>
                      <th>{{ t('size.colSize') }}</th>
                      <th>{{ t('size.colFoot') }}</th>
                      <th>{{ t('size.colShoe') }}</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr v-for="size in product.sizeGuide" :key="size.id">
                      <td>{{ size.sizeName }}</td>
                      <td>{{ size.footMin ?? '—' }} – {{ size.footMax ?? '—' }}</td>
                      <td>
                        <template v-if="size.shoeMin && size.shoeMax">
                          {{ size.shoeMin }} – {{ size.shoeMax }}
                        </template>
                        <template v-else>—</template>
                      </td>
                    </tr>
                  </tbody>
                </table>
              </div>
              <RouterLink to="/size-guide" class="text-link tier-link">
                {{ t('detail.sizeGuideLink') }} <span aria-hidden="true">→</span>
              </RouterLink>
            </div>
          </div>
        </section>

        <section class="detail-section review-section">
          <div class="section-head">
            <div class="section-head-copy">
              <p class="eyebrow">{{ t('detail.reviewsTitle') }}</p>
              <h2 class="section-title">{{ t('detail.reviewsTitle') }}</h2>
            </div>
          </div>
          <ul v-if="product.reviews.length" class="review-list">
            <li v-for="review in product.reviews" :key="review.id" class="review-item">
              <div class="review-head">
                <span class="review-stars">{{ '★'.repeat(review.rating || 0) }}</span>
                <span class="review-date">{{ review.createdAt?.slice(0, 10) }}</span>
              </div>
              <p class="review-content">{{ review.content }}</p>
              <p v-if="review.reply" class="review-reply">{{ review.reply }}</p>
            </li>
          </ul>
          <p v-else class="muted">{{ t('detail.noReviews') }}</p>
        </section>

        <section class="detail-cta">
          <div>
            <p class="eyebrow">{{ t('home.wholesaleEyebrow') }}</p>
            <h2 class="detail-cta-title">{{ t('detail.ctaTitle') }}</h2>
            <p class="detail-cta-desc">{{ t('detail.ctaDesc') }}</p>
          </div>
          <div class="detail-cta-actions">
            <RouterLink to="/contact?type=WHOLESALE" class="btn btn--light">
              {{ t('detail.ctaInquiry') }}
            </RouterLink>
            <RouterLink to="/products" class="text-link detail-cta-link">
              {{ t('nav.products') }} <span aria-hidden="true">→</span>
            </RouterLink>
          </div>
        </section>
      </template>
    </div>
  </div>
</template>

<style scoped>
.detail-wrap {
  padding-top: 28px;
  padding-bottom: clamp(56px, 7vw, 100px);
}
.detail-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.12fr) minmax(0, 0.88fr);
  gap: clamp(28px, 5vw, 76px);
  align-items: start;
}
.gallery {
  position: sticky;
  top: calc(var(--header-h) + 24px);
}
.detail-main {
  background: var(--oat);
}
.thumbs {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
  margin-top: 12px;
}
.thumb {
  padding: 0;
  border: 0;
  background: var(--oat);
  opacity: 0.62;
  transition: opacity 0.25s ease;
  aspect-ratio: 4 / 3;
  overflow: hidden;
}
.thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.thumb.active,
.thumb:hover {
  opacity: 1;
}
.detail-info {
  padding-top: 6px;
}
.detail-title {
  margin-top: 16px;
  font-size: clamp(30px, 3.8vw, 48px);
  line-height: 1.18;
}
.price-row {
  margin-top: 20px;
  display: flex;
  align-items: baseline;
  gap: 18px;
  flex-wrap: wrap;
}
.price {
  font-family: var(--font-serif);
  font-size: 32px;
  letter-spacing: 0.01em;
}
.member-price {
  font-size: 10.5px;
  letter-spacing: 0.12em;
  color: var(--caramel);
}
.detail-desc {
  margin-top: 18px;
  font-size: 13px;
  line-height: 1.9;
  color: var(--muted);
}
.selector {
  margin-top: 30px;
  padding-top: 24px;
  border-top: 1px solid var(--line);
}
.selector-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 16px;
}
.selector-label {
  font-size: 10px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: var(--muted);
}
.selector-value {
  font-size: 12px;
  color: var(--ink-soft);
}
.color-row {
  display: flex;
  gap: 10px;
  margin-top: 14px;
  flex-wrap: wrap;
}
.color-dot {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  border: 1px solid var(--line);
  background: transparent;
  padding: 3px;
}
.color-dot span {
  display: block;
  width: 100%;
  height: 100%;
  border-radius: 50%;
}
.color-dot.active {
  border-color: var(--ink);
}
.size-head {
  margin-top: 26px;
}
.size-guide-link {
  font-size: 10.5px;
  color: var(--caramel);
  text-decoration: underline;
  text-underline-offset: 4px;
}
.size-row {
  display: flex;
  gap: 8px;
  margin-top: 14px;
  flex-wrap: wrap;
}
.size-chip {
  border: 1px solid var(--line);
  background: transparent;
  padding: 9px 14px;
  font-size: 11.5px;
  letter-spacing: 0.04em;
  transition: background 0.2s ease, color 0.2s ease, border-color 0.2s ease;
}
.size-chip:hover:not(:disabled) {
  border-color: var(--ink-soft);
}
.size-chip.active {
  background: var(--ink);
  border-color: var(--ink);
  color: var(--ivory);
}
.size-chip:disabled {
  opacity: 0.35;
  cursor: not-allowed;
  text-decoration: line-through;
}
.stock-note {
  margin-top: 14px;
  font-size: 11px;
  letter-spacing: 0.06em;
  color: var(--green);
}
.stock-note.out {
  color: var(--muted);
}
.stock-code {
  margin-left: 10px;
  color: var(--muted);
  letter-spacing: 0.1em;
}
.cta-row {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
  margin-top: 30px;
}
.cta-inquiry {
  margin-left: 4px;
}
.channel-panel {
  margin-top: 18px;
  border: 1px solid var(--line);
  background: var(--paper);
  padding: 20px 22px;
  display: flex;
  justify-content: space-between;
  gap: 20px;
  flex-wrap: wrap;
}
.channel-title {
  font-family: var(--font-serif);
  font-size: 19px;
}
.channel-desc {
  margin-top: 6px;
  font-size: 12px;
  line-height: 1.8;
  color: var(--ink-soft);
}
.channel-note {
  margin-top: 8px;
  font-size: 10.5px;
  color: var(--muted);
}
.channel-actions {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 10px;
}
.channel-phone {
  font-family: var(--font-serif);
  font-size: 19px;
  color: var(--caramel);
}
.channel-close {
  border: 0;
  background: none;
  padding: 0;
  font-size: 10.5px;
  color: var(--muted);
  text-decoration: underline;
  text-underline-offset: 4px;
}
.quick-specs {
  margin-top: 30px;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 24px;
  border-top: 1px solid var(--line);
}
.quick-spec {
  display: flex;
  justify-content: space-between;
  gap: 14px;
  padding: 12px 0;
  border-bottom: 1px solid var(--line);
  font-size: 11.5px;
}
.quick-spec dt {
  color: var(--muted);
  letter-spacing: 0.06em;
  flex-shrink: 0;
}
.quick-spec dd {
  margin: 0;
  text-align: right;
  line-height: 1.6;
}
.detail-section {
  margin-top: clamp(56px, 7vw, 96px);
  padding-top: clamp(34px, 4vw, 52px);
  border-top: 1px solid var(--line);
}
.detail-section-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: clamp(28px, 5vw, 80px);
  align-items: start;
}
.detail-section .sub-title {
  margin: 14px 0 26px;
}
.fiber-list {
  border-top: 1px solid var(--line);
}
.fiber-item {
  padding: 14px 0;
  border-bottom: 1px solid var(--line);
}
.fiber-head {
  display: flex;
  justify-content: space-between;
  font-size: 12.5px;
  margin-bottom: 8px;
}
.fiber-track {
  height: 2px;
  background: var(--oat);
}
.fiber-bar {
  display: block;
  height: 100%;
  background: var(--caramel);
}
.compliance-list {
  border-top: 1px solid var(--line);
}
.compliance-row {
  display: grid;
  grid-template-columns: 104px minmax(0, 1fr);
  gap: 18px;
  padding: 12px 0;
  border-bottom: 1px solid var(--line);
  font-size: 12px;
  line-height: 1.75;
}
.compliance-row dt {
  color: var(--muted);
  letter-spacing: 0.08em;
  font-size: 10.5px;
  text-transform: uppercase;
  padding-top: 2px;
}
.compliance-row dd {
  margin: 0;
}
.tier-note {
  margin-top: 16px;
  font-size: 10.5px;
  line-height: 1.8;
  color: var(--muted);
}
.tier-link {
  margin-top: 18px;
}
.review-list {
  border-top: 1px solid var(--line);
}
.review-item {
  padding: 20px 0;
  border-bottom: 1px solid var(--line);
  max-width: 780px;
}
.review-head {
  display: flex;
  align-items: center;
  gap: 14px;
}
.review-stars {
  color: var(--caramel);
  letter-spacing: 3px;
  font-size: 12px;
}
.review-date {
  font-size: 10px;
  color: var(--muted);
  letter-spacing: 0.1em;
}
.review-content {
  margin-top: 8px;
  font-size: 13px;
  line-height: 1.9;
}
.review-reply {
  margin-top: 10px;
  padding: 10px 14px;
  background: var(--paper);
  border-left: 1px solid var(--caramel);
  font-size: 11.5px;
  color: var(--muted);
}
.detail-cta {
  margin-top: clamp(56px, 7vw, 96px);
  background: var(--green);
  color: var(--ivory);
  padding: clamp(32px, 4.6vw, 64px);
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 32px;
  flex-wrap: wrap;
}
.detail-cta-title {
  margin-top: 14px;
  font-size: clamp(24px, 3.2vw, 40px);
  line-height: 1.25;
  max-width: 780px;
}
.detail-cta-desc {
  margin-top: 14px;
  max-width: 620px;
  font-size: 12px;
  line-height: 1.9;
  color: rgba(247, 243, 236, 0.7);
}
.detail-cta-actions {
  display: flex;
  align-items: center;
  gap: 22px;
  flex-wrap: wrap;
}
.detail-cta-link {
  color: var(--ivory);
}
.detail-skeleton {
  display: grid;
  grid-template-columns: 1.1fr 0.9fr;
  gap: 48px;
  padding-top: 20px;
}
.detail-skeleton-media {
  aspect-ratio: 4 / 3;
}
.detail-skeleton-info {
  display: flex;
  flex-direction: column;
  gap: 18px;
  padding-top: 20px;
}
@media (max-width: 980px) {
  .detail-grid {
    grid-template-columns: 1fr;
  }
  .gallery {
    position: static;
  }
  .detail-section-grid {
    grid-template-columns: 1fr;
  }
}
@media (max-width: 640px) {
  .thumbs {
    grid-template-columns: repeat(4, minmax(0, 1fr));
  }
  .quick-specs {
    grid-template-columns: 1fr;
  }
  .compliance-row {
    grid-template-columns: 1fr;
    gap: 4px;
  }
  .detail-skeleton {
    grid-template-columns: 1fr;
  }
  .detail-cta {
    padding: 28px 22px;
  }
}
</style>
