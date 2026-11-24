<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { api } from '@/api'
import type { PdSize, SizeGuideData } from '@/api/types'
import { locale, t } from '@/i18n'
import { applySeo } from '@/utils/seo'
import { generatedImage } from '@/utils/image'

const data = ref<SizeGuideData | null>(null)
const loading = ref(true)
const error = ref(false)

const image = generatedImage(
  'measuring a foot with a soft tailor tape on warm linen, natural light, minimal editorial photography, warm neutral tones',
  'landscape_4_3'
)

const groups = computed(() => {
  const sizes = data.value?.sizes || []
  return [
    { key: 'ADULT', label: t('size.adult'), rows: sizes.filter((s) => s.sizeType === 'ADULT') },
    { key: 'BABY', label: t('size.baby'), rows: sizes.filter((s) => s.sizeType === 'BABY') },
    { key: 'CHILD', label: t('size.child'), rows: sizes.filter((s) => s.sizeType === 'CHILD') }
  ].filter((group) => group.rows.length)
})

const tips = computed(() => {
  if (locale.value === 'zh' && data.value?.tips?.length) return data.value.tips
  return [t('size.tip1'), t('size.tip2'), t('size.tip3')]
})

function ageRange(size: PdSize) {
  if (size.ageMinMonth === undefined && size.ageMaxMonth === undefined) return '—'
  return `${size.ageMinMonth ?? 0}–${size.ageMaxMonth ?? '—'} ${t('size.months')}`
}

async function load() {
  loading.value = true
  error.value = false
  try {
    data.value = await api.sizeGuide()
    applySeo({
      title: `${t('size.eyebrow')} - ${t('common.brand')}`,
      description: t('size.desc'),
      keywords: '袜子尺码,袜子尺码表,脚长测量,婴童袜尺码,袜子尺寸'
    })
  } catch {
    error.value = true
    applySeo({ title: `${t('size.eyebrow')} - ${t('common.brand')}` })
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
        <p class="eyebrow">{{ t('size.eyebrow') }}</p>
        <h1 class="display">{{ t('size.title') }}</h1>
        <p class="lede">{{ t('size.desc') }}</p>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <div v-if="error" class="status-block">
          <p>{{ t('common.error') }}</p>
          <button type="button" class="btn" style="margin-top: 18px" @click="load">
            {{ t('common.retry') }}
          </button>
        </div>

        <div v-else-if="loading" class="status-block">{{ t('common.loading') }}…</div>

        <div v-else class="size-groups">
          <div v-for="(group, index) in groups" :key="group.key" v-reveal="{ delay: index * 80 }" class="size-group">
            <div class="size-group-head">
              <h2 class="sub-title">{{ group.label }}</h2>
              <span class="size-count">{{ group.rows.length }} {{ t('size.colSize') }}</span>
            </div>
            <div class="table-scroll">
              <table class="data-table size-table">
                <thead>
                  <tr>
                    <th>{{ t('size.colSize') }}</th>
                    <th>{{ t('size.colFoot') }}</th>
                    <th>{{ t('size.colShoe') }}</th>
                    <th>{{ t('size.colAge') }}</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="size in group.rows" :key="size.id">
                    <td class="size-name">{{ size.sizeName }}</td>
                    <td>{{ size.footMin ?? '—' }} – {{ size.footMax ?? '—' }}</td>
                    <td>
                      <template v-if="size.shoeMin && size.shoeMax">
                        {{ size.shoeMin }} – {{ size.shoeMax }}
                      </template>
                      <template v-else>—</template>
                    </td>
                    <td>{{ ageRange(size) }}</td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>
          <p class="size-note">{{ t('footer.note') }}</p>
        </div>
      </div>
    </section>

    <section class="tips-section">
      <div class="container tips-grid">
        <div v-reveal class="tips-copy">
          <p class="eyebrow">{{ t('size.tipsTitle') }}</p>
          <h2 class="section-title">{{ t('size.tipsTitle') }}</h2>
          <ul class="tips-list">
            <li v-for="(tip, index) in tips" :key="index" class="tip-item">
              <span class="tip-index">{{ String(index + 1).padStart(2, '0') }}</span>
              <span>{{ tip }}</span>
            </li>
          </ul>
          <div class="tips-actions">
            <RouterLink to="/products" class="btn btn--solid">{{ t('nav.products') }}</RouterLink>
            <RouterLink to="/contact" class="text-link">
              {{ t('common.inquiry') }} <span aria-hidden="true">→</span>
            </RouterLink>
          </div>
        </div>
        <figure v-reveal="{ delay: 100 }" class="media ratio-43 tips-media">
          <img :src="image" alt="脚长测量" loading="lazy" decoding="async" />
        </figure>
      </div>
    </section>
  </div>
</template>

<style scoped>
.size-groups {
  display: flex;
  flex-direction: column;
  gap: 18px;
}
.size-group {
  border: 1px solid var(--line);
  background: var(--paper);
  padding: clamp(20px, 3vw, 32px) clamp(18px, 3vw, 34px);
}
.size-group-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 16px;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--line);
  margin-bottom: 6px;
}
.size-count {
  font-size: 9.5px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: var(--muted);
}
.size-table th,
.size-table td {
  padding: 13px 10px;
}
.size-name {
  font-family: var(--font-serif);
  font-size: 15px;
}
.size-note {
  margin-top: 10px;
  font-size: 10.5px;
  color: var(--muted);
}
.tips-section {
  background: var(--paper);
  padding: clamp(52px, 7vw, 92px) 0;
  border-top: 1px solid var(--line);
}
.tips-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 0.9fr);
  gap: clamp(32px, 6vw, 88px);
  align-items: center;
}
.tips-copy .section-title {
  margin-top: 16px;
}
.tips-list {
  margin-top: 30px;
  border-top: 1px solid var(--line);
}
.tip-item {
  display: flex;
  gap: 18px;
  padding: 18px 0;
  border-bottom: 1px solid var(--line);
  font-size: 12.5px;
  line-height: 1.85;
  color: var(--ink-soft);
}
.tip-index {
  font-size: 10px;
  letter-spacing: 0.16em;
  color: var(--caramel);
  padding-top: 3px;
}
.tips-actions {
  margin-top: 28px;
  display: flex;
  align-items: center;
  gap: 24px;
  flex-wrap: wrap;
}
.tips-media {
  min-height: 340px;
}
@media (max-width: 860px) {
  .tips-grid {
    grid-template-columns: 1fr;
  }
  .tips-media {
    order: -1;
    min-height: 0;
  }
  .size-table th:nth-child(4),
  .size-table td:nth-child(4) {
    display: none;
  }
}
</style>
