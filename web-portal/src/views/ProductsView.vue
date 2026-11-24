<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { api } from '@/api'
import type { PortalCategory, ProductCard } from '@/api/types'
import { t, tl } from '@/i18n'
import { applySeo } from '@/utils/seo'
import ProductCardView from '@/components/ProductCard.vue'

const products = ref<ProductCard[]>([])
const total = ref(0)
const page = ref(1)
const size = 12
const loading = ref(true)
const error = ref(false)
const categories = ref<PortalCategory[]>([])

const filters = reactive({
  categoryId: '' as string | number,
  material: '',
  scene: '',
  keyword: ''
})
const keywordInput = ref('')

const materialOptions = computed(() => [
  { value: '精梳棉', label: tl('精梳棉', 'Combed cotton') },
  { value: '美利奴羊毛', label: tl('美利奴羊毛', 'Merino wool') },
  { value: '羊毛', label: tl('羊毛', 'Wool') },
  { value: '竹纤维', label: tl('竹纤维', 'Bamboo') },
  { value: '莫代尔', label: tl('莫代尔', 'Modal') },
  { value: '锦纶', label: tl('锦纶', 'Nylon') },
  { value: '氨纶', label: tl('氨纶', 'Elastane') }
])

const sceneOptions = computed(() => [
  { value: '日常', label: tl('日常', 'Everyday') },
  { value: '运动', label: tl('运动', 'Sports') },
  { value: '商务', label: tl('商务', 'Business') },
  { value: '保暖通勤', label: tl('保暖通勤', 'Warm commute') },
  { value: '婴童', label: tl('婴童', 'Kids') },
  { value: '礼盒', label: tl('礼盒', 'Gift') }
])

const flatCategories = computed(() => {
  const list: PortalCategory[] = []
  const walk = (items: PortalCategory[]) => {
    items.forEach((item) => {
      list.push(item)
      if (item.children?.length) walk(item.children)
    })
  }
  walk(categories.value)
  return list
})

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / size)))

async function loadProducts() {
  loading.value = true
  error.value = false
  try {
    const data = await api.products({
      page: page.value,
      size,
      categoryId: filters.categoryId,
      material: filters.material,
      scene: filters.scene,
      keyword: filters.keyword
    })
    products.value = data.list || []
    total.value = data.total || 0
  } catch {
    error.value = true
    products.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

async function loadMeta() {
  try {
    const home = await api.home()
    categories.value = home.categories || []
  } catch {
    categories.value = []
  }
}

function selectCategory(id: string | number) {
  filters.categoryId = id
  page.value = 1
  loadProducts()
}

function applySelect() {
  page.value = 1
  loadProducts()
}

function search() {
  filters.keyword = keywordInput.value.trim()
  page.value = 1
  loadProducts()
}

function reset() {
  filters.categoryId = ''
  filters.material = ''
  filters.scene = ''
  filters.keyword = ''
  keywordInput.value = ''
  page.value = 1
  loadProducts()
}

function go(next: number) {
  page.value = next
  loadProducts()
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

onMounted(() => {
  applySeo({
    title: `${t('products.eyebrow')} - ${t('common.brand')}`,
    description: t('products.desc'),
    keywords: '袜子产品,船袜,中筒袜,运动袜,羊毛袜,儿童袜,商务袜,袜子批发'
  })
  loadMeta()
  loadProducts()
})
</script>

<template>
  <div class="inner-page">
    <section class="page-hero page-hero--oat">
      <div class="container products-hero">
        <div>
          <p class="eyebrow">{{ t('products.eyebrow') }}</p>
          <h1 class="display">{{ t('products.title') }}</h1>
          <p class="lede">{{ t('products.desc') }}</p>
        </div>
        <p class="hero-count">
          <span class="hero-count-num">{{ total }}</span>
          <span>{{ t('products.results') }}</span>
        </p>
      </div>
    </section>

    <section class="filters">
      <div class="container filters-inner">
        <div class="filter-block">
          <span class="filter-label">{{ t('common.category') }}</span>
          <div class="chip-row">
            <button
              type="button"
              class="chip"
              :class="{ active: filters.categoryId === '' }"
              @click="selectCategory('')"
            >
              {{ t('common.all') }}
            </button>
            <button
              v-for="category in flatCategories"
              :key="category.id"
              type="button"
              class="chip"
              :class="{ active: String(filters.categoryId) === String(category.id) }"
              @click="selectCategory(category.id)"
            >
              {{ tl(category.name, category.nameEn) }}
            </button>
          </div>
        </div>

        <div class="filter-controls">
          <label class="inline-field">
            <span>{{ t('common.material') }}</span>
            <select v-model="filters.material" @change="applySelect">
              <option value="">{{ t('common.all') }}</option>
              <option v-for="option in materialOptions" :key="option.value" :value="option.value">
                {{ option.label }}
              </option>
            </select>
          </label>

          <label class="inline-field">
            <span>{{ t('common.scene') }}</span>
            <select v-model="filters.scene" @change="applySelect">
              <option value="">{{ t('common.all') }}</option>
              <option v-for="option in sceneOptions" :key="option.value" :value="option.value">
                {{ option.label }}
              </option>
            </select>
          </label>

          <form class="search-field" @submit.prevent="search">
            <input
              v-model="keywordInput"
              type="search"
              :placeholder="t('products.searchPlaceholder')"
              :aria-label="t('products.search')"
            />
            <button type="submit">{{ t('products.search') }}</button>
          </form>

          <button type="button" class="reset-link" @click="reset">
            {{ t('products.reset') }}
          </button>
        </div>
      </div>
    </section>

    <section class="section-tight products-body">
      <div class="container">
        <div v-if="error" class="status-block">
          <p>{{ t('common.error') }}</p>
          <button type="button" class="btn" style="margin-top: 18px" @click="loadProducts">
            {{ t('common.retry') }}
          </button>
        </div>

        <div v-else-if="loading" class="product-grid">
          <div v-for="i in 8" :key="i" class="product-skeleton">
            <div class="skeleton ratio-43" />
            <div class="skeleton skeleton-line" />
          </div>
        </div>

        <div v-else-if="products.length" class="product-grid">
          <ProductCardView
            v-for="(product, index) in products"
            :key="product.id"
            v-reveal="{ delay: (index % 4) * 60 }"
            :product="product"
          />
        </div>

        <div v-else class="status-block">
          <p>{{ t('products.noResults') }}</p>
          <button type="button" class="btn" style="margin-top: 18px" @click="reset">
            {{ t('products.reset') }}
          </button>
        </div>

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
.products-hero {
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
  padding: 24px 0;
}
.filters-inner {
  display: flex;
  flex-direction: column;
  gap: 18px;
}
.filter-block {
  display: flex;
  align-items: baseline;
  gap: 18px;
  flex-wrap: wrap;
}
.filter-label {
  font-size: 10px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: var(--muted);
  min-width: 42px;
}
.filter-controls {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
  padding-top: 4px;
  border-top: 1px solid var(--line);
}
.inline-field {
  display: flex;
  align-items: center;
  gap: 8px;
  padding-top: 14px;
}
.inline-field span {
  font-size: 10px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: var(--muted);
  white-space: nowrap;
}
.inline-field select {
  border: 1px solid var(--line);
  background: var(--ivory);
  padding: 8px 28px 8px 12px;
  font-size: 12px;
}
.search-field {
  display: flex;
  align-items: center;
  margin-left: auto;
  padding-top: 14px;
}
.search-field input {
  border: 1px solid var(--line);
  border-right: 0;
  background: var(--ivory);
  padding: 9px 12px;
  font-size: 12px;
  min-width: 210px;
}
.search-field button {
  border: 1px solid var(--ink);
  background: var(--ink);
  color: var(--ivory);
  padding: 9px 16px;
  font-size: 10px;
  letter-spacing: 0.12em;
}
.reset-link {
  margin-left: 4px;
  padding-top: 14px;
  border: 0;
  background: none;
  font-size: 10.5px;
  letter-spacing: 0.1em;
  color: var(--muted);
  text-decoration: underline;
  text-underline-offset: 4px;
}
.reset-link:hover {
  color: var(--ink);
}
.products-body {
  padding-top: clamp(40px, 5vw, 64px);
}
.product-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: clamp(20px, 2.6vw, 38px) clamp(18px, 2.4vw, 34px);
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
@media (max-width: 1080px) {
  .product-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}
@media (max-width: 860px) {
  .products-hero {
    flex-direction: column;
    align-items: flex-start;
  }
  .hero-count {
    align-items: flex-start;
  }
  .product-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .search-field {
    width: 100%;
    margin-left: 0;
  }
  .search-field input {
    flex: 1;
    min-width: 0;
  }
}
@media (max-width: 520px) {
  .product-grid {
    grid-template-columns: 1fr;
  }
}
</style>
