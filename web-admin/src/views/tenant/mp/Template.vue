﻿﻿﻿<template>
  <div class="page">
    <PageHeader title="模版消息" sub="仅同步查看；禁止发送与节点映射，不产生第二套模板表">
      <template #actions>
        <el-button @click="sync">同步模板</el-button>
      </template>
    </PageHeader>

    <div class="hint-banner" style="margin-bottom: 16px">
      模板消息的节点映射与发送统一在「系统设置 → 消息配置」维护；本页只做微信侧模板的同步与查看，避免出现两套模板表。
    </div>

    <div class="card">
      <div class="toolbar">
        <el-select v-model="appId" placeholder="公众号" clearable style="width: 240px" @change="load">
          <el-option v-for="a in accounts" :key="a.appId" :label="a.name" :value="a.appId" />
        </el-select>
      </div>
      <el-table :data="rows" stripe border>
        <el-table-column prop="templateId" label="模板 ID" width="230" />
        <el-table-column prop="title" label="标题" width="180" />
        <el-table-column prop="content" label="模板内容" min-width="300" />
        <el-table-column prop="industry" label="所属行业" width="130" />
        <el-table-column label="同步时间" width="170">
          <template #default="{ row }">{{ dt(row.createdAt) }}</template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeader from '../../../components/PageHeader.vue'
import { mpApi } from '../../../api'
import { dt } from '../../../utils/format'

const accounts = ref<any[]>([])
const appId = ref('')
const rows = ref<any[]>([])

async function load() {
  rows.value = await mpApi.templates(appId.value || undefined) as any[]
}

async function sync() {
  const result: any = await mpApi.syncTemplates(appId.value || undefined)
  ElMessage.success(result.message)
  load()
}

onMounted(async () => {
  accounts.value = await mpApi.accounts() as any[]
  appId.value = accounts.value.find((a: any) => a.accountType === 'MP')?.appId || ''
  load()
})
</script>

