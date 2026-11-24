<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { api } from '@/api'
import type { CmsArticle } from '@/api/types'
import { t, tl, typeLabel } from '@/i18n'
import { applySeo, metaText } from '@/utils/seo'
import { imageOr } from '@/utils/image'
import { date } from '@/utils/format'

const articles = ref<CmsArticle[]>([])
const total = ref(0)
const page = ref(1)
const size = 9
const loading = ref(true)
const error = ref(false)
const activeType = ref('')

const types = computed(() => [
  { value: '', label: t('news.typeAll') },
  { value: 'STORY', label: t('news.typeSTORY') },
  { value: 'CRAFT', label: t('news.typeCRAFT') },
  { value: 'GUIDE', label: t('news.typeGUIDE') },
  { value: 'SIZE_GUIDE', label: t('news.typeSIZE_GUIDE') },
  { value: 'NEWS', label: t('news.typeNEWS') }
])

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / size)))

function cover(article: CmsArticle) {
  return imageOr(
    article.cover,
    'editorial photograph for a sock brand journal, warm neutral tones, natural light, minimal composition',
    'landscape_4_3'
  )
}

function summary(article: CmsArticle) {
  return metaText(tl(article.summary, article.summaryEn), 110)
}

async function load() {
  loading.value = true
  error.value = false
  try {
    const data = await api.articles({
      page: page.value,
      size,
      articleType: activeType.value
    })
    articles.value = data.list || []
    total.value = data.total || 0
  } catch {
    error.value = true
    articles.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function selectType(type: string) {
  if (activeType.value === type) return
  activeType.value = type
  page.value = 1
  load()
}

function go(next: number) {
  page.value = next
  load()
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

onMounted(() => {
  applySeo({
    title: `${t('news.eyebrow')} - ${t('common.brand')}`,
    description: t('news.desc'),
    keywords: '袜业资讯,袜子工艺,袜子选购,品牌故事,袜业案例'
  })
  load()
})
</script>

<template>
  <div class="inner-page">
    <section class="page-hero page-hero--oat">
      <div class="container news-hero">
        <div>
          <p class="eyebrow">{{ t('news.eyebrow') }}</p>
          <h1 class="display">{{ t('news.title') }}</h1>
          <p class="lede">{{ t('news.desc') }}</p>
        </div>
        <p class="hero-count">
          <span class="hero-count-num">{{ total }}</span>
          <span>{{ t('news.eyebrow') }}</span>
        </p>
      </div>
    </section>

    <section class="filters">
      <div class="container chip-row">
        <button
          v-for="type in types"
          :key="type.value"
          type="button"
          class="chip"
          :class="{ active: activeType === type.value }"
          @click="selectType(type.value)"
        >
          {{ type.label }}
        </button>
      </div>
    </section>

    <section class="section-tight news-body">
      <div class="container">
        <div v-if="loading" class="news-grid">
          <div v-for="i in 3" :key="i" class="news-skeleton">
            <div class="skeleton ratio-43" />
            <div class="skeleton skeleton-line" />
          </div>
        </div>

        <div v-else-if="error" class="status-block">
          <p>{{ t('common.error') }}</p>
          <button type="button" class="btn" style="margin-top: 18px" @click="load">
            {{ t('common.retry') }}
          </button>
        </div>

        <div v-else-if="articles.length" class="news-grid">
          <RouterLink
            v-for="(article, index) in articles"
            :key="article.id"
            v-reveal="{ delay: (index % 3) * 70 }"
            :to="`/news/${article.id}`"
            class="news-card"
            :class="{ 'news-card--lead': index === 0 && page === 1 }"
          >
            <div class="media news-media">
              <img :src="cover(article)" :alt="tl(article.title, article.titleEn)" loading="lazy" decoding="async" />
            </div>
            <div class="news-body-copy">
              <div class="news-meta">
                <span class="news-type">{{ typeLabel(article.articleType) }}</span>
                <span class="news-date">{{ date(article.publishAt) }}</span>
              </div>
              <h2 class="news-title">{{ tl(article.title, article.titleEn) }}</h2>
              <p class="news-summary">{{ summary(article) }}</p>
              <span class="news-more">{{ t('news.readMore') }} →</span>
            </div>
          </RouterLink>
        </div>

        <div v-else class="status-block">{{ t('news.noResults') }}</div>

        <div v-if="totalPages > 1" class="pager">
          <button type="button" :disabled="page <= 1" @click="go(page - 1)">
            {{ t('common.prev') }}
          </button>
          <span>{{ page }} / {{ totalPages }}</span>
          <button type="button" :disabled="page >= totalPages" @click="go(page + 1)">
            {{ t('common.next') }}
          </button>
        </div>
      </div>
    </section>
  </div>
</template>

<style scoped>
.news-hero {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 32px;
}
.hero-count {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 6px;
  font-size: 10px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: var(--muted);
  flex-shrink: 0;
}
.hero-count-num {
  font-family: var(--font-serif);
  font-size: 52px;
  line-height: 1;
  color: var(--ink);
}
.filters {
  border-bottom: 1px solid var(--line);
  background: var(--paper);
  padding: 20px 0;
}
.news-body {
  padding-top: clamp(40px, 5vw, 64px);
}
.news-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: clamp(26px, 3.4vw, 48px) clamp(20px, 2.6vw, 36px);
}
.news-card {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.news-card--lead {
  grid-column: span 2;
  grid-row: span 2;
}
.news-media {
  aspect-ratio: 4 / 3;
}
.news-card--lead .news-media {
  aspect-ratio: 16 / 9;
}
.news-body-copy {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 10px;
}
.news-meta {
  display: flex;
  align-items: center;
  gap: 14px;
  font-size: 9.5px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
}
.news-type {
  color: var(--caramel);
}
.news-date {
  color: var(--muted);
}
.news-title {
  font-size: clamp(21px, 2.2vw, 28px);
  line-height: 1.3;
  transition: color 0.25s ease;
}
.news-card--lead .news-title {
  font-size: clamp(26px, 3.2vw, 40px);
}
.news-card:hover .news-title {
  color: var(--caramel);
}
.news-summary {
  font-size: 12.5px;
  line-height: 1.85;
  color: var(--muted);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.news-card--lead .news-summary {
  -webkit-line-clamp: 3;
  font-size: 13.5px;
}
.news-more {
  margin-top: 4px;
  font-size: 10px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: var(--ink-soft);
  border-bottom: 1px solid var(--line);
  padding-bottom: 3px;
}
.news-skeleton {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.skeleton-line {
  height: 18px;
  width: 70%;
}
@media (max-width: 980px) {
  .news-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .news-card--lead {
    grid-column: span 2;
    grid-row: auto;
  }
}
@media (max-width: 640px) {
  .news-hero {
    flex-direction: column;
    align-items: flex-start;
  }
  .hero-count {
    align-items: flex-start;
  }
  .news-grid {
    grid-template-columns: 1fr;
  }
  .news-card--lead {
    grid-column: span 1;
  }
  .news-card--lead .news-media {
    aspect-ratio: 4 / 3;
  }
}
</style>
