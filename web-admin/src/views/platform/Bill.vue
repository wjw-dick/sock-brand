<template>
  <div class="page">
    <PageHeader title="账单与计费" sub="按席位 + 存储生成账单；标记已付、导出与逾期提醒">
      <template #actions>
        <el-button @click="generate" :loading="generating"><el-icon><Refresh /></el-icon>生成本月账单</el-button>
        <el-button @click="exportExcel"><el-icon><Download /></el-icon>导出</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <div class="toolbar">
        <el-select v-model="query.period" placeholder="账期" clearable style="width: 140px">
          <el-option v-for="p in periods" :key="p" :label="p" :value="p" />
        </el-select>
        <el-select v-model="query.status" placeholder="状态" clearable style="width: 130px">
          <el-option label="待支付" value="UNPAID" />
          <el-option label="已支付" value="PAID" />
        </el-select>
        <el-button type="primary" @click="load">查询</el-button>
        <div class="grow" />
        <span class="muted">共 {{ total }} 条账单</span>
      </div>

      <el-table v-loading="loading" :data="rows" stripe border>
        <el-table-column prop="billNo" label="账单号" width="180" />
        <el-table-column prop="tenantName" label="租户" min-width="150" />
        <el-table-column prop="period" label="账期" width="100" />
        <el-table-column prop="item" label="计费项" width="110" />
        <el-table-column prop="quantity" label="数量" width="100" />
        <el-table-column label="单价" width="100">
          <template #default="{ row }">¥ {{ money(row.unitPrice) }}</template>
        </el-table-column>
        <el-table-column label="金额" width="120">
          <template #default="{ row }"><strong>¥ {{ money(row.amount) }}</strong></template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }"><StatusTag :value="row.status" /></template>
        </el-table-column>
        <el-table-column label="到期日" width="120">
          <template #default="{ row }">{{ day(row.dueDate) }}</template>
        </el-table-column>
        <el-table-column label="支付时间" width="170">
          <template #default="{ row }">{{ dt(row.paidAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status !== 'PAID'" text type="primary" size="small" @click="markPaid(row)">标记已付</el-button>
            <span v-else class="muted">已结清</span>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
                       layout="total, prev, pager, next" @change="load" />
      </div>
    </div>

    <div class="card hint-banner">
      计费口径：席位费 = 月费 × 活跃席位数；存储费 = 已用 GB × 2.00 元。账单到期 15 天，逾期后租户进入欠费状态并限制写操作。
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeader from '../../components/PageHeader.vue'
import StatusTag from '../../components/StatusTag.vue'
import { downloadBlob } from '../../api/http'
import { platformApi } from '../../api'
import { day, dt, money } from '../../utils/format'

const loading = ref(false)
const generating = ref(false)
const rows = ref<any[]>([])
const total = ref(0)
const query = reactive({ page: 1, size: 20, period: '', status: '' })
const periods = computed(() => {
  const list: string[] = []
  const now = new Date()
  for (let i = 0; i < 6; i++) {
    const d = new Date(now.getFullYear(), now.getMonth() - i, 1)
    list.push(`${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`)
  }
  return list
})

async function load() {
  loading.value = true
  try {
    const data: any = await platformApi.bills({
      page: query.page, size: query.size, period: query.period || undefined, status: query.status || undefined
    })
    rows.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

async function generate() {
  generating.value = true
  try {
    const count = await platformApi.generateBills()
    ElMessage.success(`已生成 ${count} 条账单（如已存在则跳过）`)
    load()
  } finally {
    generating.value = false
  }
}

async function markPaid(row: any) {
  await platformApi.markBillPaid(row.id)
  ElMessage.success('已标记为已支付')
  load()
}

async function exportExcel() {
  const blob: any = await platformApi.exportBills()
  downloadBlob(blob, 'platform-bills.xlsx')
}

onMounted(load)
</script>

<style scoped>
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
</style>
