<template>
  <div class="page">
    <PageHeader title="售后处理" sub="仅退款 / 退货退款 / 换货；退货必须质检分级后才回可售库存">
      <template #actions>
        <el-button @click="load"><el-icon><Refresh /></el-icon>刷新</el-button>
        <el-button @click="$router.push('/tenant/fulfill')">去退货入库</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <div class="toolbar">
        <el-select v-model="query.status" placeholder="售后状态" clearable style="width: 150px">
          <el-option label="待审核" value="APPLYING" />
          <el-option label="已通过" value="APPROVED" />
          <el-option label="待退货" value="WAIT_RETURN" />
          <el-option label="已退款" value="REFUNDED" />
          <el-option label="已拒绝" value="REJECTED" />
        </el-select>
        <el-button type="primary" @click="load">查询</el-button>
        <div class="grow" />
        <span class="muted">共 {{ total }} 条</span>
      </div>

      <el-table v-loading="loading" :data="rows" stripe border>
        <el-table-column prop="refundNo" label="退款单号" width="170" />
        <el-table-column prop="orderNo" label="订单号" width="180" />
        <el-table-column prop="receiverName" label="收货人" width="110" />
        <el-table-column label="类型" width="110">
          <template #default="{ row }">{{ typeLabel(row.type) }}</template>
        </el-table-column>
        <el-table-column label="原因" width="110">
          <template #default="{ row }">{{ REASON_LABEL[row.reasonCategory] || row.reasonCategory }}</template>
        </el-table-column>
        <el-table-column label="金额" width="110">
          <template #default="{ row }">¥ {{ money(row.amount) }}</template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="110" />
        <el-table-column prop="reason" label="说明" min-width="180" show-overflow-tooltip />
        <el-table-column label="操作" width="210" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'APPLYING'" text type="success" size="small" @click="approve(row, true)">通过</el-button>
            <el-button v-if="row.status === 'APPLYING'" text type="danger" size="small" @click="approve(row, false)">拒绝</el-button>
            <el-button v-if="row.status === 'WAIT_RETURN'" text type="primary" size="small" @click="signReturn(row)">登记退货签收</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
                       layout="total, prev, pager, next" @change="load" />
      </div>
    </div>

    <div class="card hint-banner">
      流程：申请 → 审批 →（退货退款）签收 → 质检分级（可再售 / 降级 / 报损）→ 回库存或报损 → 退款完成。
      退货颜色或款号不符时挂“待质检”，不会直接回可售库存。
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '../../components/PageHeader.vue'
import { fulfillApi, orderApi } from '../../api'
import { REASON_LABEL, money } from '../../utils/format'

const loading = ref(false)
const rows = ref<any[]>([])
const total = ref(0)
const query = reactive({ page: 1, size: 20, status: '' })

function typeLabel(t: string) {
  return { REFUND_ONLY: '仅退款', RETURN_REFUND: '退货退款', EXCHANGE: '换货' }[t] || t
}

async function load() {
  loading.value = true
  try {
    const data: any = await orderApi.refundPage({ page: query.page, size: query.size, status: query.status || undefined })
    rows.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

async function approve(row: any, approve: boolean) {
  const { value } = await ElMessageBox.prompt(approve ? '审批备注（可选）' : '请填写拒绝原因', '售后审批', {
    inputValue: approve ? '同意售后' : '不符合售后条件'
  })
  await orderApi.approveRefund(row.id, approve, value)
  ElMessage.success(approve ? '已通过' : '已拒绝')
  load()
}

async function signReturn(row: any) {
  await ElMessageBox.confirm(`确认已收到订单 ${row.orderNo} 的退货？将生成待质检退货单。`, '退货签收', { type: 'info' })
  await fulfillApi.signReturn({ orderId: row.orderId, refundId: row.id })
  ElMessage.success('已登记退货，请到发货作业完成质检分级')
  load()
}

onMounted(load)
</script>

<style scoped>
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
</style>
