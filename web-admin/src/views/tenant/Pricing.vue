<template>
  <div class="page">
    <PageHeader title="价格体系" sub="零售价 / 会员价 / 活动价 / 批发阶梯价 / 代发价；所有规则后台可配，禁止写死">
      <template #actions>
        <el-button @click="$router.push('/tenant/system/param')">去全局参数</el-button>
      </template>
    </PageHeader>

    <div class="grid grid-4">
      <div class="card rule-card">
        <div class="rule-name">零售价</div>
        <div class="rule-desc">活动价必须挂原价与生效区间，虚构原价会被拦截</div>
        <el-tag type="success" size="small">已启用</el-tag>
      </div>
      <div class="card rule-card">
        <div class="rule-name">会员价</div>
        <div class="rule-desc">登录会员自动取会员价，与零售价同 SKU 维度</div>
        <el-tag type="success" size="small">已启用</el-tag>
      </div>
      <div class="card rule-card">
        <div class="rule-name">批发阶梯价</div>
        <div class="rule-desc">起订量 {{ params['wholesale.moq'] || '100' }} 双，按数量区间取价；大货定金 {{ params['wholesale.deposit_rate'] || '30' }}%</div>
        <el-tag type="warning" size="small">可配置</el-tag>
      </div>
      <div class="card rule-card">
        <div class="rule-name">代发价</div>
        <div class="rule-desc">代发服务费 {{ params['price.agent_service_fee'] || '3' }} 元/单，佣金默认 {{ params['price.commission_rate'] || '8' }}%</div>
        <el-tag type="warning" size="small">可配置</el-tag>
      </div>
    </div>

    <div class="card" style="margin-top: 16px">
      <div class="card-title">商品价格概览</div>
      <el-table :data="rows" stripe border>
        <el-table-column prop="spuNo" label="款号" width="160" />
        <el-table-column prop="name" label="商品" min-width="220" />
        <el-table-column prop="skuCount" label="SKU" width="80" />
        <el-table-column label="零售价区间" width="170">
          <template #default="{ row }">¥ {{ money(row.minPrice) }} - {{ money(row.maxPrice) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="160">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="$router.push(`/tenant/product/edit/${row.id}`)">
              调整价格 / 阶梯价
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <div class="card hint-banner">
      低于成本价或最低限价的价格需要审批；批发与代发价只对对应角色可见。所有价格取数均来自 SKU 与阶梯价表，不在前端写死。
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import PageHeader from '../../components/PageHeader.vue'
import { productApi, systemApi } from '../../api'
import { money } from '../../utils/format'

const rows = ref<any[]>([])
const params = ref<Record<string, any>>({})

onMounted(async () => {
  const data: any = await productApi.page({ page: 1, size: 100 })
  rows.value = data.list
  const list: any[] = await systemApi.params() as any[]
  const map: Record<string, any> = {}
  list.forEach((p) => { map[p.paramKey] = p.paramValue })
  params.value = map
})
</script>

<style scoped>
.rule-card { display: flex; flex-direction: column; gap: 8px; }
.rule-name { font-weight: 700; font-size: 15px; }
.rule-desc { color: var(--muted); font-size: 12px; line-height: 1.7; flex: 1; }
</style>
