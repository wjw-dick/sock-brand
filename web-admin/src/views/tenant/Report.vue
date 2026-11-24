<template>
  <div class="page">
    <PageHeader title="报表中心" sub="款/色/码动销、库存周转、断码率、渠道与供应履约；导出仅限本租户数据">
      <template #actions>
        <el-button @click="loadAll"><el-icon><Refresh /></el-icon>刷新</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <el-tabs v-model="tab" @tab-change="onTab">
        <el-tab-pane label="销售报表" name="sales">
          <div class="toolbar">
            <el-date-picker v-model="range" type="daterange" value-format="YYYY-MM-DD" start-placeholder="开始日期" end-placeholder="结束日期" />
            <el-select v-model="orderType" placeholder="渠道" clearable style="width: 130px">
              <el-option label="零售" value="RETAIL" />
              <el-option label="批发" value="WHOLESALE" />
              <el-option label="代发" value="AGENT" />
            </el-select>
            <el-button type="primary" @click="loadSales">查询</el-button>
            <el-button @click="exportReport('sales')">导出 Excel</el-button>
          </div>
          <div class="grid grid-4">
            <StatCard label="销售额" :value="'¥ ' + money(sales.summary?.amount)" icon="Wallet" />
            <StatCard label="订单数" :value="num(sales.summary?.orders)" icon="Tickets" />
            <StatCard label="销售件数" :value="num(sales.summary?.qty)" icon="Goods" />
            <StatCard label="客单价" :value="'¥ ' + money(sales.summary?.avgAmount)" icon="TrendCharts" />
          </div>
          <div class="grid grid-2" style="margin-top: 16px">
            <div class="card">
              <div class="card-title">销售趋势</div>
              <ChartBox :option="salesTrendOption" :height="260" />
            </div>
            <div class="card">
              <div class="card-title">颜色 / 尺码动销</div>
              <el-table :data="sales.byColor" size="small" max-height="260">
                <el-table-column prop="name" label="颜色" />
                <el-table-column prop="qty" label="销量" width="90" />
              </el-table>
              <el-table :data="sales.bySize" size="small" max-height="160" style="margin-top: 10px">
                <el-table-column prop="name" label="尺码" />
                <el-table-column prop="qty" label="销量" width="90" />
              </el-table>
            </div>
          </div>
          <div class="card" style="margin-top: 16px">
            <div class="card-title">款号动销</div>
            <el-table :data="sales.bySpu" size="small" border>
              <el-table-column prop="name" label="商品" />
              <el-table-column prop="qty" label="销量" width="100" />
              <el-table-column label="销售额" width="140">
                <template #default="{ row }">¥ {{ money(row.amount) }}</template>
              </el-table-column>
            </el-table>
          </div>
        </el-tab-pane>

        <el-tab-pane label="库存报表" name="inventory">
          <div class="toolbar">
            <el-button type="primary" @click="loadInventory">刷新</el-button>
            <el-button @click="exportReport('inventory')">导出 Excel</el-button>
          </div>
          <div class="grid grid-4">
            <StatCard label="SKU 数" :value="num(inv.summary?.skuCount)" icon="Grid" />
            <StatCard label="实物库存" :value="num(inv.summary?.physical)" icon="Box" />
            <StatCard label="锁定" :value="num(inv.summary?.locked)" icon="Lock" />
            <StatCard label="库存成本" :value="'¥ ' + money(inv.summary?.stockValue)" icon="Wallet" />
          </div>
          <div class="grid grid-2" style="margin-top: 16px">
            <div class="card">
              <div class="card-title">断码款</div>
              <el-table :data="inv.breakSize" size="small">
                <el-table-column prop="spuName" label="商品" />
                <el-table-column prop="totalSizes" label="尺码数" width="90" />
                <el-table-column label="缺货尺码"><template #default="{ row }">{{ (row.missingSizes || []).join('、') }}</template></el-table-column>
              </el-table>
            </div>
            <div class="card">
              <div class="card-title">滞销款</div>
              <el-table :data="inv.slowMoving" size="small">
                <el-table-column prop="spuName" label="商品" />
                <el-table-column prop="physical" label="实物" width="90" />
              </el-table>
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane label="渠道报表" name="channel">
          <div class="grid grid-4">
            <StatCard label="佣金支出" :value="'¥ ' + money(channel.commissionTotal)" icon="Share" />
            <StatCard label="代发订单" :value="num(channel.agentOrders)" icon="Tickets" />
            <StatCard label="已发货" :value="num(channel.shippedOrders)" icon="Van" />
            <StatCard label="平均发货时长" :value="(channel.avgShipHours || 0) + ' h'" icon="Timer" />
          </div>
          <div class="card" style="margin-top: 16px">
            <div class="card-title">分销商排行</div>
            <el-table :data="channel.ranking" size="small" border>
              <el-table-column prop="name" label="分销商" />
              <el-table-column label="订单金额" width="150"><template #default="{ row }">¥ {{ money(row.orderAmount) }}</template></el-table-column>
              <el-table-column label="佣金" width="140"><template #default="{ row }">¥ {{ money(row.commission) }}</template></el-table-column>
            </el-table>
            <el-button style="margin-top: 12px" @click="exportReport('channel')">导出 Excel</el-button>
          </div>
        </el-tab-pane>

        <el-tab-pane label="供应报表" name="supply">
          <div class="grid grid-3">
            <StatCard label="对账单数" :value="num(supply.reconciliationCount)" icon="Document" />
            <StatCard label="差异申诉" :value="num(supply.disputeCount)" icon="Warning" />
            <StatCard label="差异金额" :value="'¥ ' + money(supply.disputeAmount)" icon="Wallet" />
          </div>
          <div class="card" style="margin-top: 16px">
            <div class="card-title">供应商履约率</div>
            <el-table :data="supply.suppliers" size="small" border>
              <el-table-column prop="supplier" label="供应商" />
              <el-table-column prop="type" label="类型" width="110" />
              <el-table-column prop="poCount" label="供货单" width="100" />
              <el-table-column prop="receivedCount" label="已验收" width="100" />
              <el-table-column prop="fulfillmentRate" label="履约率 %" width="110" />
              <el-table-column label="金额" width="140"><template #default="{ row }">¥ {{ money(row.amount) }}</template></el-table-column>
            </el-table>
            <el-button style="margin-top: 12px" @click="exportReport('supply')">导出 Excel</el-button>
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import PageHeader from '../../components/PageHeader.vue'
import StatCard from '../../components/StatCard.vue'
import ChartBox from '../../components/ChartBox.vue'
import { downloadBlob } from '../../api/http'
import { reportApi } from '../../api'
import { money, num } from '../../utils/format'

const tab = ref('sales')
const range = ref<[string, string] | null>(null)
const orderType = ref('')
const sales = ref<any>({})
const inv = ref<any>({})
const channel = ref<any>({})
const supply = ref<any>({})

const salesTrendOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  grid: { left: 16, right: 16, top: 24, bottom: 20, containLabel: true },
  xAxis: { type: 'category', data: (sales.value.trend || []).map((x: any) => x.date?.slice(5)) },
  yAxis: { type: 'value', splitLine: { lineStyle: { color: '#eef1f7' } } },
  series: [{
    type: 'bar', data: (sales.value.trend || []).map((x: any) => Number(x.amount || 0)),
    itemStyle: { color: '#0f6b73', borderRadius: [4, 4, 0, 0] }, barMaxWidth: 28
  }]
}))

async function loadSales() {
  const params: any = { orderType: orderType.value || undefined }
  if (range.value) {
    params.start = range.value[0]
    params.end = range.value[1]
  }
  sales.value = await reportApi.sales(params) as any
}

async function loadInventory() {
  inv.value = await reportApi.inventory({}) as any
}

async function loadChannel() {
  channel.value = await reportApi.channel() as any
}

async function loadSupply() {
  supply.value = await reportApi.supply() as any
}

async function loadAll() {
  await Promise.all([loadSales(), loadInventory(), loadChannel(), loadSupply()])
}

function onTab(name: string) {
  if (name === 'sales') loadSales()
  if (name === 'inventory') loadInventory()
  if (name === 'channel') loadChannel()
  if (name === 'supply') loadSupply()
}

async function exportReport(type: string) {
  const params: any = {}
  if (type === 'sales' && range.value) {
    params.start = range.value[0]
    params.end = range.value[1]
  }
  const blob: any = await reportApi.export(type, params)
  downloadBlob(blob, `${type}-report.xlsx`)
}

onMounted(loadAll)
</script>
