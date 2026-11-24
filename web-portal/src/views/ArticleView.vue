<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { api } from '@/api'
import type { CmsArticle } from '@/api/types'
import { t, tl, typeLabel } from '@/i18n'
import { applySeo, metaText } from '@/utils/seo'
import { imageOr } from '@/utils/image'
import { date } from '@/utils/format'

const route = useRoute()
const article = ref<CmsArticle | null>(null)
const related = ref<CmsArticle[]>([])
const loading = ref(true)
const error = ref(false)

const title = computed(() => tl(article.value?.title, article.value?.titleEn))
const content = computed(() => tl(article.value?.content, article.value?.contentEn))
const coverImage = computed(() =>
  imageOr(
    article.value?.cover,
    'editorial photograph for a sock brand journal, warm neutral tones, natural light, minimal composition',
    'landscape_16_9'
  )
)

function cover(item: CmsArticle) {
  return imageOr(
    item.cover,
    'editorial photograph for a sock brand journal, warm neutral tones, natural light, minimal composition',
    'landscape_4_3'
  )
}

async function load() {
  loading.value = true
  error.value = false
  try {
    const data = await api.article(String(route.params.id))
    article.value = data
    applySeo({
      title: data.seoTitle || `${tl(data.title, data.titleEn)} - ${t('common.brand')}`,
      description:
        data.seoDescription || metaText(tl(data.summary, data.summaryEn) || data.content),
      keywords: data.seoKeywords || '袜业资讯,袜子工艺,袜子选购'
    })
    try {
      const list = await api.articles({ page: 1, size: 4 })
      related.value = (list.list || []).filter((item) => item.id !== data.id).slice(0, 3)
    } catch {
      related.value = []
    }
  } catch {
    error.value = true
    article.value = null
    applySeo({ title: `${t('news.eyebrow')} - ${t('common.brand')}` })
  } finally {
    loading.value = false
  }
}

watch(
  () => route.params.id,
  () => load()
)

onMounted(load)
</script>

<template>
  <div class="inner-page">
    <div class="container article-wrap">
      <nav class="breadcrumb">
        <RouterLink to="/">{{ t('common.brand') }}</RouterLink>
        <span class="sep">/</span>
        <RouterLink to="/news">{{ t('news.eyebrow') }}</RouterLink>
        <span class="sep">/</span>
        <span>{{ title || t('common.loading') }}</span>
      </nav>

      <div v-if="loading" class="article-skeleton">
        <div class="skeleton" style="height: 20px; width: 30%" />
        <div class="skeleton" style="height: 64px; width: 90%" />
        <div class="skeleton" style="height: 420px; width: 100%" />
      </div>

      <div v-else-if="error || !article" class="status-block">
        <p>{{ t('common.error') }}</p>
        <RouterLink to="/news" class="btn" style="margin-top: 18px">
          {{ t('news.back') }}
        </RouterLink>
      </div>

      <template v-else>
        <header class="article-head">
          <div class="article-meta">
            <span class="article-type">{{ typeLabel(article.articleType) }}</span>
            <span>{{ date(article.publishAt) }}</span>
            <span v-if="article.author">{{ t('news.author') }} {{ article.author }}</span>
          </div>
          <h1 class="article-title">{{ title }}</h1>
          <p v-if="article.summary || article.summaryEn" class="article-summary">
            {{ tl(article.summary, article.summaryEn) }}
          </p>
        </header>

        <figure class="media article-cover">
          <img :src="coverImage" :alt="title" loading="lazy" decoding="async" />
        </figure>

        <article class="prose article-content" v-html="content" />

        <div class="article-foot">
          <RouterLink to="/news" class="text-link">
            <span aria-hidden="true">←</span> {{ t('news.back') }}
          </RouterLink>
        </div>

        <section v-if="related.length" class="related">
          <div class="section-head">
            <div class="section-head-copy">
              <p class="eyebrow">{{ t('news.related') }}</p>
              <h2 class="section-title">{{ t('news.related') }}</h2>
            </div>
          </div>
          <div class="related-grid">
            <RouterLink
              v-for="item in related"
              :key="item.id"
              :to="`/news/${item.id}`"
              class="related-card"
            >
              <div class="media related-media">
                <img :src="cover(item)" :alt="tl(item.title, item.titleEn)" loading="lazy" decoding="async" />
              </div>
              <div class="related-copy">
                <span class="related-type">{{ typeLabel(item.articleType) }}</span>
                <h3 class="related-title">{{ tl(item.title, item.titleEn) }}</h3>
                <span class="related-date">{{ date(item.publishAt) }}</span>
              </div>
            </RouterLink>
          </div>
        </section>
      </template>
    </div>
  </div>
</template>

<style scoped>
.article-wrap {
  padding-top: 28px;
  padding-bottom: clamp(56px, 8vw, 110px);
}
.article-head {
  max-width: 860px;
  margin: 26px auto 0;
  text-align: center;
}
.article-meta {
  display: flex;
  justify-content: center;
  flex-wrap: wrap;
  gap: 10px 20px;
  font-size: 9.5px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: var(--muted);
}
.article-type {
  color: var(--caramel);
}
.article-title {
  margin-top: 22px;
  font-size: clamp(32px, 4.6vw, 58px);
  line-height: 1.16;
  letter-spacing: -0.015em;
}
.article-summary {
  margin-top: 20px;
  font-size: 14px;
  line-height: 1.9;
  color: var(--muted);
}
.article-cover {
  margin: clamp(32px, 4.4vw, 56px) auto 0;
  aspect-ratio: 16 / 9;
  max-width: 1080px;
}
.article-content {
  max-width: 760px;
  margin: clamp(36px, 5vw, 64px) auto 0;
  font-size: 15.5px;
  line-height: 2;
}
.article-foot {
  max-width: 760px;
  margin: 40px auto 0;
  padding-top: 22px;
  border-top: 1px solid var(--line);
}
.related {
  margin-top: clamp(56px, 7vw, 100px);
  padding-top: clamp(34px, 4vw, 52px);
  border-top: 1px solid var(--line);
}
.related-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: clamp(20px, 3vw, 38px);
}
.related-card {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.related-media {
  aspect-ratio: 4 / 3;
}
.related-copy {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.related-type {
  font-size: 9.5px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: var(--caramel);
}
.related-title {
  font-size: clamp(18px, 1.8vw, 22px);
  line-height: 1.35;
}
.related-card:hover .related-title {
  color: var(--caramel);
}
.related-date {
  font-size: 10px;
  letter-spacing: 0.12em;
  color: var(--muted);
}
.article-skeleton {
  display: flex;
  flex-direction: column;
  gap: 22px;
  padding-top: 30px;
}
@media (max-width: 760px) {
  .related-grid {
    grid-template-columns: 1fr;
  }
  .article-cover {
    aspect-ratio: 4 / 3;
  }
}
</style>
