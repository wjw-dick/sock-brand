﻿﻿﻿<template>
  <div class="page">
    <PageHeader title="审计日志" sub="全操作留痕、只读、可检索导出；留存不少于 180 天">
      <template #actions>
        <el-button @click="exportExcel"><el-icon><Download /></el-icon>导出</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <div class="toolbar">
        <el-input v-model="query.username" placeholder="操作人" clearable style="width: 150px" />
        <el-input v-model="query.module" placeholder="模块" clearable style="width: 150px" />
        <el-date-picker v-model="query.start" type="date" value-format="YYYY-MM-DD" placeholder="开始" style="width: 140px" />
        <el-date-picker v-model="query.end" type="date" value-format="YYYY-MM-DD" placeholder="结束" style="width: 140px" />
        <el-button type="primary" @click="load">查询</el-button>
        <div class="grow" />
        <span class="muted">共 {{ total }} 条</span>
      </div>
      <el-table :data="rows" stripe border size="small">
        <el-table-column label="时间" width="170">
          <template #default="{ row }">{{ dt(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column prop="username" label="操作人" width="110" />
        <el-table-column prop="module" label="模块" width="130" />
        <el-table-column prop="action" label="动作" width="150" />
        <el-table-column prop="target" label="目标 / 参数" min-width="300" show-overflow-tooltip />
        <el-table-column label="结果" width="90">
          <template #default="{ row }">
            <el-tag :type="row.result === 'SUCCESS' ? 'success' : 'danger'" size="small">{{ row.result }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="ip" label="IP" width="130" />
        <el-table-column prop="costMs" label="耗时 ms" width="90" />
      </el-table>
      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
                       layout="total, prev, pager, next" @change="load" />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import PageHeader from '../../../components/PageHeader.vue'
import { downloadBlob } from '../../../api/http'
import { systemApi } from '../../../api'
import { dt } from '../../../utils/format'

const rows = ref<any[]>([])
const total = ref(0)
const query = reactive({ page: 1, size: 20, username: '', module: '', start: '', end: '' })

async function load() {
  const data: any = await systemApi.audits({
    page: query.page, size: query.size,
    username: query.username || undefined, module: query.module || undefined,
    start: query.start || undefined, end: query.end || undefined
  })
  rows.value = data.list
  total.value = data.total
}

async function exportExcel() {
  const blob: any = await systemApi.exportAudits({})
  downloadBlob(blob, 'audit-logs.xlsx')
}

onMounted(load)
</script>

<style scoped>
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
</style>

