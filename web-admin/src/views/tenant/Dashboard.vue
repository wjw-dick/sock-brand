<template>
  <div class="page">
    <PageHeader title="工作台" sub="销售、库存、会员与渠道关键指标；数据来自当前租户真实业务表">
      <template #actions>
        <el-button :loading="loading" @click="load"><el-icon><Refresh /></el-icon>刷新</el-button>
        <el-button type="primary" @click="$router.push('/tenant/product/edit')"><el-icon><Plus /></el-icon>新建商品</el-button>
      </template>
    </PageHeader>

    <div class="grid grid-4">
      <StatCard label="销售额" :value="'¥ ' + money(data.salesAmount)" icon="Wallet">
        <span>已支付口径</span>
      </StatCard>
      <StatCard label="订单总数" :value="num(data.orderCount)" icon="Tickets">
        <span>今日新增 {{ data.todayOrders }} · 待处理 {{ data.pendingOrders }}</span>
      </StatCard>
      <StatCard label="会员数" :value="num(data.memberCount)" icon="UserFilled">
        <span>售后中 {{ data.afterSaleOrders }}</span>
      </StatCard>
      <StatCard label="待结算佣金" :value="'¥ ' + money(data.pendingCommission)" icon="Share">
        <span>在售 SPU {{ data.onShelfProducts }} · 库存预警 {{ data.lowStockCount }}</span>
      </StatCard>
    </div>

    <div class="grid grid-2" style="margin-top: 16px">
      <div class="card">
        <div class="card-title">近 7 天销售趋势</div>
        <ChartBox :option="trendOption" :height="260" />
      </div>
      <div class="card">
        <div class="card-title">渠道结构</div>
        <ChartBox :option="channelOption" :height="260" />
      </div>
    </div>

    <div class="grid grid-3" style="margin-top: 16px">
      <div class="card">
        <div class="card-title">热销款 Top</div>
        <div v-if="!data.topProducts?.length" class="empty-card">暂无销量数据</div>
        <div v-for="(p, i) in data.topProducts" :key="p.name" class="rank-row">
          <span class="rank-index" :class="{ top: i < 3 }">{{ i + 1 }}</span>
          <span class="rank-name">{{ p.name }}</span>
          <span class="rank-value">{{ p.qty }} 双</span>
        </div>
      </div>
      <div class="card">
        <div class="card-title">库存预警</div>
        <div class="alert-block">
          <div class="alert-item danger"><span>缺货款</span><strong>{{ data.alerts?.outOfStock?.length || 0 }}</strong></div>
          <div class="alert-item warning"><span>低于安全库存</span><strong>{{ data.alerts?.lowStock?.length || 0 }}</strong></div>
          <div class="alert-item"><span>断码款</span><strong>{{ data.alerts?.breakSize?.length || 0 }}</strong></div>
          <div class="alert-item"><span>滞销款</span><strong>{{ data.alerts?.slowMoving?.length || 0 }}</strong></div>
        </div>
        <el-button text type="primary" style="margin-top: 12px" @click="$router.push('/tenant/inventory')">去补货 / 调拨</el-button>
      </div>
      <div class="card">
        <div class="card-title">合规与待办</div>
        <div class="todo-list">
          <div class="todo-item"><el-icon><Warning /></el-icon><span>商品上架必须通过 GB 5296.4 标识校验</span></div>
          <div class="todo-item"><el-icon><ChatDotSquare /></el-icon><span>OEM 询盘与打样跟进</span></div>
          <div class="todo-item"><el-icon><Van /></el-icon><span>待拣货 {{ data.pendingOrders }} 单</span></div>
          <div class="todo-item"><el-icon><RefreshLeft /></el-icon><span>售后处理 {{ data.afterSaleOrders }} 单</span></div>
        </div>
      </div>
    </div>

    <div class="card">
      <div class="card-title">
        <span>最近订单</span>
        <el-button text type="primary" @click="$router.push('/tenant/order')">全部订单</el-button>
      </div>
      <el-table :data="data.recentOrders" stripe size="small">
        <el-table-column prop="orderNo" label="订单号" width="190" />
        <el-table-column label="类型" width="90">
          <template #default="{ row }">{{ ORDER_TYPE[row.orderType] || row.orderType }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }"><StatusTag :value="row.status" type="order" /></template>
        </el-table-column>
        <el-table-column label="金额" width="120">
          <template #default="{ row }">¥ {{ money(row.payableAmount) }}</template>
        </el-table-column>
        <el-table-column label="下单时间" width="170">
          <template #default="{ row }">{{ dt(row.createdAt) }}</template>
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
import { reportApi } from '../../api'
import { ORDER_TYPE, dt, money, num } from '../../utils/format'

const loading = ref(false)
const data = ref<any>({ alerts: {}, topProducts: [], recentOrders: [], salesTrend: [], channelDistribution: [] })

const trendOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  grid: { left: 16, right: 16, top: 24, bottom: 20, containLabel: true },
  xAxis: { type: 'category', data: (data.value.salesTrend || []).map((x: any) => x.date?.slice(5)) },
  yAxis: { type: 'value', splitLine: { lineStyle: { color: '#eef1f7' } } },
  series: [{
    type: 'line', smooth: true, data: (data.value.salesTrend || []).map((x: any) => Number(x.amount || 0)),
    lineStyle: { width: 3, color: '#0f6b73' }, itemStyle: { color: '#0f6b73' }, symbolSize: 7,
    areaStyle: { color: { type: 'linear', x: 0, y: 0, x2: 0, y2: 1, colorStops: [{ offset: 0, color: 'rgba(15,107,115,.22)' }, { offset: 1, color: 'rgba(15,107,115,0)' }] } }
  }]
}))

const channelOption = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { bottom: 0 },
  series: [{
    type: 'pie', radius: ['46%', '70%'], center: ['50%', '44%'],
    itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 3 },
    label: { formatter: '{b}\n¥{c}' },
    data: (data.value.channelDistribution || []).map((x: any) => ({ name: ORDER_TYPE[x.name] || x.name, value: x.value }))
  }]
}))

async function load() {
  loading.value = true
  try {
    data.value = await reportApi.dashboard() as any
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.rank-row { display: flex; align-items: center; gap: 10px; padding: 9px 0; border-bottom: 1px dashed var(--line); font-size: 13px; }
.rank-row:last-child { border-bottom: none; }
.rank-index { width: 20px; height: 20px; border-radius: 5px; background: #eef2f8; color: #64748b; display: grid; place-items: center; font-size: 11px; font-weight: 700; }
.rank-index.top { background: var(--brand); color: #fff; }
.rank-name { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.rank-value { color: var(--muted); font-variant-numeric: tabular-nums; }
.alert-block { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
.alert-item { border: 1px solid var(--line); border-radius: 6px; padding: 10px 12px; display: flex; flex-direction: column; gap: 4px; }
.alert-item span { color: var(--muted); font-size: 12px; }
.alert-item strong { font-size: 20px; }
.alert-item.danger strong { color: var(--danger); }
.alert-item.warning strong { color: var(--warning); }
.todo-list { display: flex; flex-direction: column; gap: 12px; font-size: 13px; }
.todo-item { display: flex; gap: 8px; align-items: flex-start; color: var(--ink-2); line-height: 1.6; }
.todo-item .el-icon { color: var(--brand); margin-top: 2px; }
</style>
