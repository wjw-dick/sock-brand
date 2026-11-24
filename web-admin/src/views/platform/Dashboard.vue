<template>
  <div class="page">
    <PageHeader title="平台看板" sub="租户规模、试用转化、收入趋势与到期预警一屏掌握">
      <template #actions>
        <el-button :loading="loading" @click="load"><el-icon><Refresh /></el-icon>刷新</el-button>
      </template>
    </PageHeader>

    <div class="grid grid-4">
      <StatCard label="租户总数" :value="num(data.totalTenants)" icon="OfficeBuilding">
        <span>活跃 {{ data.activeTenants }} · 试用 {{ data.trialTenants }}</span>
      </StatCard>
      <StatCard label="30 天内到期" :value="num(data.expiringTenants)" icon="Warning" extra="请提前续期，避免停服" />
      <StatCard label="累计收入" :value="'¥ ' + money(data.revenueTotal)" icon="Wallet" extra="按已付账单口径" />
      <StatCard label="已停用" :value="num(data.suspendedTenants)" icon="CircleClose" extra="停用后接口 403、回调只落库" />
    </div>

    <div class="grid grid-2" style="margin-top: 16px">
      <div class="card">
        <div class="card-title">收入趋势（近 6 个月）</div>
        <ChartBox :option="trendOption" :height="280" />
      </div>
      <div class="card">
        <div class="card-title">套餐分布</div>
        <ChartBox :option="planOption" :height="280" />
      </div>
    </div>

    <div class="card">
      <div class="card-title">
        <span>最近开通租户</span>
        <el-button text type="primary" @click="$router.push('/platform/tenant')">查看全部</el-button>
      </div>
      <el-table :data="data.recentTenants" stripe>
        <el-table-column prop="tenantCode" label="租户编码" width="140" />
        <el-table-column prop="tenantName" label="租户名称" min-width="160" />
        <el-table-column prop="planName" label="套餐" width="110" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }"><StatusTag :value="row.status" /></template>
        </el-table-column>
        <el-table-column label="到期时间" width="170">
          <template #default="{ row }">{{ dt(row.expireAt) }}</template>
        </el-table-column>
        <el-table-column label="席位" width="100">
          <template #default="{ row }">{{ row.quota?.seatUsed }} / {{ row.quota?.seatLimit }}</template>
        </el-table-column>
        <el-table-column label="SPU" width="110">
          <template #default="{ row }">{{ row.quota?.spuUsed }} / {{ row.quota?.spuLimit }}</template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import PageHeader from '../../components/PageHeader.vue'
import StatCard from '../../components/StatCard.vue'
import ChartBox from '../../components/ChartBox.vue'
import StatusTag from '../../components/StatusTag.vue'
import { platformApi } from '../../api'
import { dt, money, num } from '../../utils/format'

const loading = ref(false)
const data = ref<any>({ recentTenants: [], revenueTrend: [], planDistribution: [], totalTenants: 0 })

const trendOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  grid: { left: 20, right: 20, top: 24, bottom: 20, containLabel: true },
  xAxis: { type: 'category', data: (data.value.revenueTrend || []).map((x: any) => x.month), axisLine: { lineStyle: { color: '#e6eaf2' } } },
  yAxis: { type: 'value', splitLine: { lineStyle: { color: '#eef1f7' } } },
  series: [{
    type: 'line', smooth: true, symbolSize: 7,
    data: (data.value.revenueTrend || []).map((x: any) => Number(x.amount || 0)),
    lineStyle: { width: 3, color: '#0f6b73' },
    itemStyle: { color: '#0f6b73' },
    areaStyle: { color: { type: 'linear', x: 0, y: 0, x2: 0, y2: 1, colorStops: [{ offset: 0, color: 'rgba(15,107,115,.25)' }, { offset: 1, color: 'rgba(15,107,115,0)' }] } }
  }]
}))

const planOption = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { bottom: 0 },
  series: [{
    type: 'pie', radius: ['48%', '72%'], center: ['50%', '44%'],
    itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 3 },
    label: { formatter: '{b}\n{c} 户' },
    data: (data.value.planDistribution || []).map((x: any) => ({ name: x.name, value: x.value }))
  }]
}))

async function load() {
  loading.value = true
  try {
    data.value = await platformApi.dashboard() as any
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>
