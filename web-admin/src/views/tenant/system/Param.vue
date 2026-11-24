﻿﻿﻿<template>
  <div class="page">
    <PageHeader title="全局参数" sub="站点 / SEO / 客服 / 价格与佣金 / 起订量 / 库存阈值 / 色差说明模板；保存即生效">
      <template #actions>
        <el-button type="primary" :loading="saving" @click="save">保存参数</el-button>
      </template>
    </PageHeader>

    <div v-for="group in groups" :key="group.name" class="card">
      <div class="card-title">{{ groupLabel(group.name) }}</div>
      <el-form label-width="220px" style="max-width: 900px">
        <el-form-item v-for="p in group.items" :key="p.paramKey" :label="p.remark || p.paramKey">
          <el-input v-model="values[p.paramKey]" />
          <div class="param-key mono">{{ p.paramKey }}</div>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeader from '../../../components/PageHeader.vue'
import { systemApi } from '../../../api'

const params = ref<any[]>([])
const values = ref<Record<string, string>>({})
const saving = ref(false)

const groups = computed(() => {
  const map: Record<string, any[]> = {}
  params.value.forEach((p) => {
    const g = p.paramGroup || 'custom'
    map[g] = map[g] || []
    map[g].push(p)
  })
  return Object.entries(map).map(([name, items]) => ({ name, items }))
})

function groupLabel(name: string) {
  return {
    site: '站点与 SEO', service: '客服', price: '价格与佣金', stock: '库存',
    order: '订单', compliance: '合规文案', distribution: '分销', system: '系统'
  }[name] || name
}

async function load() {
  params.value = await systemApi.params() as any[]
  const map: Record<string, string> = {}
  params.value.forEach((p) => { map[p.paramKey] = p.paramValue })
  values.value = map
}

async function save() {
  saving.value = true
  try {
    await systemApi.saveParams(values.value)
    ElMessage.success('已保存并实时生效')
    load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.param-key { font-size: 11px; color: var(--muted); margin-top: 2px; }
</style>

