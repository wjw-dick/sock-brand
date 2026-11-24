<script setup lang="ts">
import { t } from '@/i18n'

withDefaults(
  defineProps<{
    eyebrow?: string
    title?: string
    desc?: string
    linkTo?: string
    linkText?: string
  }>(),
  {
    eyebrow: '',
    title: '',
    desc: '',
    linkTo: '',
    linkText: ''
  }
)
</script>

<template>
  <div class="section-head">
    <div class="section-head-copy">
      <p v-if="eyebrow" class="eyebrow">{{ eyebrow }}</p>
      <h2 v-if="title" class="section-title">{{ title }}</h2>
      <p v-if="desc" class="lede">{{ desc }}</p>
    </div>
    <RouterLink v-if="linkTo" :to="linkTo" class="text-link">
      {{ linkText || t('common.viewAll') }}
      <span aria-hidden="true">→</span>
    </RouterLink>
  </div>
</template>
