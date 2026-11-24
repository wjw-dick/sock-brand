<template>
  <div class="page">
    <PageHeader title="平台审计" sub="平台操作与登录日志，可按租户筛选；审计日志只读且不可删除" />
    <div class="card">
      <div class="toolbar">
        <el-input v-model="query.operator" placeholder="操作人" clearable style="width: 160px" />
        <el-input v-model="query.action" placeholder="动作关键字" clearable style="width: 180px" />
        <el-input v-model="query.tenantId" placeholder="租户 ID" clearable style="width: 120px" />
        <el-date-picker v-model="query.start" type="date" value-format="YYYY-MM-DD" placeholder="开始日期" style="width: 150px" />
        <el-date-picker v-model="query.end" type="date" value-format="YYYY-MM-DD" placeholder="结束日期" style="width: 150px" />
        <el-button type="primary" @click="load">查询</el-button>
        <div class="grow" />
        <span class="muted">共 {{ total }} 条</span>
      </div>
      <el-table v-loading="loading" :data="rows" stripe border>
        <el-table-column prop="createdAt" label="时间" width="170">
          <template #default="{ row }">{{ dt(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column prop="operatorName" label="操作人" width="120" />
        <el-table-column prop="action" label="动作" width="180" />
        <el-table-column prop="target" label="目标" min-width="240" show-overflow-tooltip />
        <el-table-column label="结果" width="90">
          <template #default="{ row }">
            <el-tag :type="row.result === 'SUCCESS' ? 'success' : 'danger'" size="small">{{ row.result }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="tenantId" label="租户 ID" width="90" />
        <el-table-column prop="ip" label="IP" width="130" />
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
import PageHeader from '../../components/PageHeader.vue'
import { platformApi } from '../../api'
import { dt } from '../../utils/format'

const loading = ref(false)
const rows = ref<any[]>([])
const total = ref(0)
const query = reactive({ page: 1, size: 20, operator: '', action: '', tenantId: '', start: '', end: '' })

async function load() {
  loading.value = true
  try {
    const data: any = await platformApi.audits({
      page: query.page, size: query.size,
      operator: query.operator || undefined, action: query.action || undefined,
      tenantId: query.tenantId || undefined, start: query.start || undefined, end: query.end || undefined
    })
    rows.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
</style>
