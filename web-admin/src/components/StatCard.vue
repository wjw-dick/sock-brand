<template>
  <div class="card stat-card">
    <div class="stat-top">
      <span class="stat-label">{{ label }}</span>
      <span class="stat-icon"><el-icon><component :is="icon || 'DataLine'" /></el-icon></span>
    </div>
    <div class="stat-value">{{ value }}</div>
    <div class="stat-extra">
      <slot>{{ extra }}</slot>
    </div>
  </div>
</template>

<script setup lang="ts">
defineProps<{ label: string; value: any; extra?: string; icon?: string }>()
</script>

<style scoped>
.stat-card { padding: 16px 18px; }
</style>
