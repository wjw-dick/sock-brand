<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { api } from '@/api'
import type { ProductDetail } from '@/api/types'
import { t, tl } from '@/i18n'
import { applySeo } from '@/utils/seo'
import { imageOr } from '@/utils/image'
import { money, tierRange } from '@/utils/format'
import { loadSite, site } from '@/stores/site'
import InquiryForm from '@/components/InquiryForm.vue'

const rows = ref<ProductDetail[]>([])
const loading = ref(true)
const error = ref(false)

const moq = computed(() => site.value?.wholesaleMoq || '100')
const lowestTier = computed(() => {
  const prices = rows.value.flatMap((row) => row.wholesalePrices.map((tier) => tier.price))
  return prices.length ? Math.min(...prices) : 0
})

const processSteps = computed(() => [
  { title: t('wholesale.step1Title'), desc: t('wholesale.step1Desc') },
  { title: t('wholesale.step2Title'), desc: t('wholesale.step2Desc') },
  { title: t('wholesale.step3Title'), desc: t('wholesale.step3Desc') },
  { title: t('wholesale.step4Title'), desc: t('wholesale.step4Desc') }
])

const benefits = computed(() => [
  t('wholesale.benefit1'),
  t('wholesale.benefit2'),
  t('wholesale.benefit3'),
  t('wholesale.benefit4')
])

function productImage(row: ProductDetail) {
  const main = row.images.find((i) => i.imageType === 'MAIN') || row.images[0]
  return imageOr(
    main?.url,
    `premium ${row.material || 'cotton'} socks product photography, neutral tones, soft light`,
    'square_hd'
  )
}

function minQty(row: ProductDetail) {
  const qtys = row.wholesalePrices.map((tier) => tier.minQty)
  return qtys.length ? Math.min(...qtys) : Number(moq.value) || 100
}

function scrollToForm() {
  document.getElementById('wholesale-form')?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

async function load() {
  loading.value = true
  error.value = false
  try {
    await loadSite().catch(() => undefined)
    const list = await api.products({ page: 1, size: 50 })
    const details = await Promise.all(
      list.list.map((item) => api.product(item.id).catch(() => null))
    )
    rows.value = details.filter(
      (item): item is ProductDetail => !!item && (item.wholesalePrices?.length || 0) > 0
    )
    applySeo({
      title: `${t('wholesale.eyebrow')} - ${t('common.brand')}`,
      description: t('wholesale.desc'),
      keywords: '袜子批发,袜子代理,一件代发,袜子档口,袜子起订量,袜子阶梯价'
    })
  } catch {
    error.value = true
    applySeo({ title: `${t('wholesale.eyebrow')} - ${t('common.brand')}` })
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
        <p class="eyebrow">{{ t('wholesale.eyebrow') }}</p>
        <h1 class="display">{{ t('wholesale.title') }}</h1>
        <p class="lede">{{ t('wholesale.desc') }}</p>
        <div class="hero-actions">
          <button type="button" class="btn btn--solid" @click="scrollToForm">
            {{ t('wholesale.formTitle') }}
          </button>
          <RouterLink to="/products" class="text-link">
            {{ t('nav.products') }} <span aria-hidden="true">→</span>
          </RouterLink>
        </div>
      </div>
    </section>

    <section class="moq-band">
      <div class="container moq-grid">
        <div v-reveal class="moq-main">
          <p class="moq-value">{{ moq }}</p>
          <p class="moq-unit">{{ t('common.pairs') }} · {{ t('wholesale.moqTitle') }}</p>
        </div>
        <div v-reveal="{ delay: 80 }" class="moq-copy">
          <p>{{ t('wholesale.moqDesc') }}</p>
          <p v-if="lowestTier" class="moq-price">
            ¥{{ money(lowestTier) }} / {{ t('common.pairs') }}
          </p>
        </div>
        <ul v-reveal="{ delay: 160 }" class="moq-benefits">
          <li v-for="benefit in benefits" :key="benefit">{{ benefit }}</li>
        </ul>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <div class="section-head">
          <div class="section-head-copy">
            <p class="eyebrow">{{ t('wholesale.tiersTitle') }}</p>
            <h2 class="section-title">{{ t('wholesale.tiersTitle') }}</h2>
            <p class="lede">{{ t('wholesale.tiersDesc') }}</p>
          </div>
        </div>

        <div v-if="loading" class="tier-grid">
          <div v-for="i in 4" :key="i" class="tier-card">
            <div class="skeleton tier-image" />
            <div class="tier-body">
              <div class="skeleton" style="height: 20px; width: 70%" />
            </div>
          </div>
        </div>

        <div v-else-if="error" class="status-block">
          <p>{{ t('common.error') }}</p>
          <button type="button" class="btn" style="margin-top: 18px" @click="load">
            {{ t('common.retry') }}
          </button>
        </div>

        <div v-else-if="rows.length" class="tier-grid">
          <article
            v-for="(row, index) in rows"
            :key="row.id"
            v-reveal="{ delay: index * 70 }"
            class="tier-card"
          >
            <RouterLink :to="`/products/${row.id}`" class="tier-image media">
              <img :src="productImage(row)" :alt="tl(row.name, row.nameEn)" loading="lazy" decoding="async" />
            </RouterLink>
            <div class="tier-body">
              <div class="tier-head">
                <RouterLink :to="`/products/${row.id}`" class="tier-name">
                  {{ tl(row.name, row.nameEn) }}
                </RouterLink>
                <span class="tier-moq">
                  {{ t('common.moq') }} {{ minQty(row) }} {{ t('common.pairs') }}
                </span>
              </div>
              <table class="tier-table">
                <thead>
                  <tr>
                    <th>{{ t('detail.qtyRange') }}</th>
                    <th>{{ t('detail.unitPrice') }}</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="tier in row.wholesalePrices" :key="tier.id">
                    <td>{{ tierRange(tier.minQty, tier.maxQty) }}</td>
                    <td>¥{{ money(tier.price) }}</td>
                  </tr>
                </tbody>
              </table>
            </div>
          </article>
        </div>

        <div v-else class="status-block">{{ t('common.empty') }}</div>
      </div>
    </section>

    <section class="section section-paper">
      <div class="container">
        <div class="section-head">
          <div class="section-head-copy">
            <p class="eyebrow">{{ t('wholesale.processTitle') }}</p>
            <h2 class="section-title">{{ t('wholesale.processTitle') }}</h2>
          </div>
        </div>
        <ol class="process-grid">
          <li
            v-for="(step, index) in processSteps"
            :key="step.title"
            v-reveal="{ delay: index * 70 }"
            class="process-step"
          >
            <span class="process-index">{{ String(index + 1).padStart(2, '0') }}</span>
            <h3 class="process-title">{{ step.title }}</h3>
            <p class="process-desc">{{ step.desc }}</p>
          </li>
        </ol>
      </div>
    </section>

    <section id="wholesale-form" class="section">
      <div class="container form-layout">
        <div v-reveal class="form-copy">
          <p class="eyebrow">{{ t('home.wholesaleEyebrow') }}</p>
          <h2 class="section-title">{{ t('wholesale.formTitle') }}</h2>
          <p class="lede">{{ t('wholesale.formDesc') }}</p>
          <ul class="form-points">
            <li v-for="benefit in benefits" :key="benefit">{{ benefit }}</li>
          </ul>
          <p class="form-contact">
            {{ t('contact.phone') }} ·
            <a :href="`tel:${site?.servicePhone || '400-800-2026'}`">
              {{ site?.servicePhone || '400-800-2026' }}
            </a>
          </p>
        </div>
        <div v-reveal="{ delay: 100 }">
          <InquiryForm type="WHOLESALE" />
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
.moq-band {
  background: var(--ink);
  color: var(--ivory);
  padding: clamp(36px, 5vw, 64px) 0;
}
.moq-grid {
  display: grid;
  grid-template-columns: minmax(0, 0.6fr) minmax(0, 1fr) minmax(0, 1.1fr);
  gap: clamp(24px, 4vw, 64px);
  align-items: center;
}
.moq-value {
  font-family: var(--font-serif);
  font-size: clamp(48px, 6vw, 78px);
  line-height: 0.95;
}
.moq-unit {
  margin-top: 10px;
  font-size: 10px;
  letter-spacing: 0.2em;
  text-transform: uppercase;
  color: rgba(247, 243, 236, 0.55);
}
.moq-copy p {
  font-size: 12.5px;
  line-height: 1.9;
  color: rgba(247, 243, 236, 0.72);
}
.moq-price {
  margin-top: 14px;
  font-family: var(--font-serif);
  font-size: 26px;
  color: var(--oat);
}
.moq-benefits {
  display: grid;
  gap: 10px;
  border-left: 1px solid rgba(247, 243, 236, 0.18);
  padding-left: clamp(20px, 3vw, 40px);
}
.moq-benefits li {
  font-size: 12px;
  line-height: 1.7;
  color: rgba(247, 243, 236, 0.75);
  position: relative;
  padding-left: 16px;
}
.moq-benefits li::before {
  content: '—';
  position: absolute;
  left: 0;
  opacity: 0.5;
}
.tier-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: clamp(18px, 2.6vw, 34px);
}
.tier-card {
  display: grid;
  grid-template-columns: 150px minmax(0, 1fr);
  gap: 22px;
  border: 1px solid var(--line);
  background: var(--paper);
  padding: 18px;
}
.tier-image {
  aspect-ratio: 1 / 1;
}
.tier-body {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-width: 0;
}
.tier-head {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.tier-name {
  font-family: var(--font-serif);
  font-size: 19px;
  line-height: 1.35;
}
.tier-name:hover {
  color: var(--caramel);
}
.tier-moq {
  font-size: 10px;
  letter-spacing: 0.12em;
  color: var(--muted);
}
.tier-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 11.5px;
}
.tier-table th,
.tier-table td {
  text-align: left;
  padding: 6px 0;
  border-bottom: 1px solid var(--line);
}
.tier-table th {
  font-size: 9px;
  font-weight: 500;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: var(--muted);
}
.tier-table td:last-child {
  text-align: right;
  color: var(--caramel);
}
.process-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 1px;
  background: var(--line);
  border: 1px solid var(--line);
}
.process-step {
  background: var(--paper);
  padding: clamp(22px, 2.6vw, 32px);
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.process-index {
  font-size: 10px;
  letter-spacing: 0.18em;
  color: var(--caramel);
}
.process-title {
  font-size: clamp(19px, 1.8vw, 24px);
}
.process-desc {
  font-size: 12px;
  line-height: 1.8;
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
.form-points {
  margin-top: 28px;
  border-top: 1px solid var(--line);
}
.form-points li {
  padding: 12px 0;
  border-bottom: 1px solid var(--line);
  font-size: 12.5px;
  line-height: 1.7;
}
.form-contact {
  margin-top: 26px;
  font-size: 11px;
  letter-spacing: 0.1em;
  color: var(--muted);
}
.form-contact a {
  color: var(--caramel);
  font-family: var(--font-serif);
  font-size: 18px;
  letter-spacing: 0.02em;
}
@media (max-width: 1000px) {
  .tier-grid {
    grid-template-columns: 1fr;
  }
  .process-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .moq-grid {
    grid-template-columns: 1fr;
  }
  .moq-benefits {
    border-left: 0;
    padding-left: 0;
    border-top: 1px solid rgba(247, 243, 236, 0.18);
    padding-top: 20px;
  }
  .form-layout {
    grid-template-columns: 1fr;
  }
}
@media (max-width: 560px) {
  .tier-card {
    grid-template-columns: 1fr;
  }
  .tier-image {
    aspect-ratio: 4 / 3;
  }
  .process-grid {
    grid-template-columns: 1fr;
  }
}
</style>
