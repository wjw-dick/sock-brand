<script setup lang="ts">
import { useRouter } from 'vue-router'
import { money, pic } from '../utils/format'

const props = defineProps<{ product: any }>()
const router = useRouter()

function open() {
  if (!props.product?.id) {
    return
  }
  router.push(`/product/${props.product.id}`)
}

const fallback = pic('premium combed cotton socks folded on warm linen, soft daylight, minimal brand product photo')
</script>

<template>
  <button class="product-card" type="button" @click="open">
    <img class="thumb" :src="product.image || fallback" :alt="product.name" loading="lazy" />
    <div class="body">
      <p class="name">{{ product.name }}</p>
      <div class="meta">{{ product.material || product.craft || product.spuNo }}</div>
      <div class="price"><span class="unit">¥</span>{{ money(product.priceLow) }}<span class="unit" style="margin-left: 4px">起</span></div>
      <div v-if="product.colors?.length" style="display: flex; gap: 4px; margin-top: 7px">
        <span
          v-for="c in product.colors.slice(0, 4)"
          :key="c.name"
          class="swatch"
          :style="{ width: '14px', height: '14px', background: c.rgb || '#d8c9b8' }"
          :title="c.name"
        />
      </div>
    </div>
  </button>
</template>
