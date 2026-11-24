<script setup lang="ts">
import { computed } from 'vue'
import type { ProductCard } from '@/api/types'
import { t, tl } from '@/i18n'
import { imageOr } from '@/utils/image'
import { money } from '@/utils/format'

const props = defineProps<{ product: ProductCard }>()

const title = computed(() => tl(props.product.name, props.product.nameEn))
const image = computed(() =>
  imageOr(
    props.product.image,
    `premium ${props.product.material || 'cotton'} socks product photography, neutral warm tones, soft natural light, minimal styling`,
    'landscape_4_3'
  )
)
const colors = computed(() => props.product.colors || [])
</script>

<template>
  <RouterLink :to="`/products/${product.id}`" class="product-card">
    <div class="media ratio-43 product-media">
      <img :src="image" :alt="title" loading="lazy" decoding="async" />
      <span v-if="product.needleCount" class="needle-tag">{{ product.needleCount }}N</span>
    </div>
    <div class="product-body">
      <div class="product-title-row">
        <h3 class="product-name">{{ title }}</h3>
        <span class="product-price">{{ t('common.priceFrom') }} ¥{{ money(product.priceLow) }}</span>
      </div>
      <p class="product-material">{{ product.material }}</p>
      <div class="product-foot">
        <div class="swatches">
          <span
            v-for="(color, index) in colors.slice(0, 6)"
            :key="`${color.name}-${index}`"
            class="swatch"
            :style="{ background: color.rgb || '#ddd' }"
            :title="color.name"
          />
        </div>
        <span class="product-no">{{ product.spuNo }}</span>
      </div>
    </div>
  </RouterLink>
</template>

<style scoped>
.product-card {
  display: flex;
  flex-direction: column;
  border-top: 1px solid var(--line);
  padding-top: 14px;
}
.product-media {
  margin-top: 8px;
}
.needle-tag {
  position: absolute;
  top: 10px;
  left: 10px;
  background: rgba(247, 243, 236, 0.9);
  color: var(--ink-soft);
  font-size: 9px;
  letter-spacing: 0.14em;
  padding: 4px 8px;
}
.product-body {
  padding-top: 16px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.product-title-row {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  gap: 14px;
}
.product-name {
  font-size: 19px;
  line-height: 1.35;
  letter-spacing: 0.01em;
}
.product-price {
  flex-shrink: 0;
  font-size: 10px;
  letter-spacing: 0.08em;
  color: var(--caramel);
}
.product-material {
  font-size: 11.5px;
  color: var(--muted);
  line-height: 1.7;
}
.product-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 4px;
}
.swatches {
  display: flex;
  gap: 5px;
}
.swatch {
  width: 11px;
  height: 11px;
  border-radius: 50%;
  border: 1px solid rgba(28, 29, 31, 0.12);
}
.product-no {
  font-size: 9px;
  letter-spacing: 0.12em;
  color: var(--muted);
}
</style>
