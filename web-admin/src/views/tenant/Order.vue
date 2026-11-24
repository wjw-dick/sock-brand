<template>
  <div class="page">
    <PageHeader title="订单管理" sub="零售 / 批发 / 代发三类订单；支付回调幂等、状态机不可跳变">
      <template #actions>
        <el-button @click="load"><el-icon><Refresh /></el-icon>刷新</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <div class="toolbar">
        <el-input v-model="query.keyword" placeholder="订单号 / 收货人" clearable style="width: 210px" @keyup.enter="load" />
        <el-select v-model="query.orderType" placeholder="订单类型" clearable style="width: 130px">
          <el-option label="零售" value="RETAIL" />
          <el-option label="批发" value="WHOLESALE" />
          <el-option label="代发" value="AGENT" />
        </el-select>
        <el-select v-model="query.status" placeholder="状态" clearable style="width: 140px">
          <el-option v-for="s in statuses" :key="s.value" :label="s.label" :value="s.value" />
        </el-select>
        <el-date-picker v-model="query.start" type="date" value-format="YYYY-MM-DD" placeholder="开始日期" style="width: 150px" />
        <el-date-picker v-model="query.end" type="date" value-format="YYYY-MM-DD" placeholder="结束日期" style="width: 150px" />
        <el-button type="primary" @click="load">查询</el-button>
        <div class="grow" />
        <span class="muted">共 {{ total }} 单</span>
      </div>

      <el-table v-loading="loading" :data="rows" stripe border>
        <el-table-column prop="orderNo" label="订单号" width="190" />
        <el-table-column label="类型" width="80">
          <template #default="{ row }">{{ ORDER_TYPE[row.orderType] || row.orderType }}</template>
        </el-table-column>
        <el-table-column prop="memberNickname" label="会员" width="110" />
        <el-table-column prop="receiverName" label="收货人" width="110" />
        <el-table-column label="金额" width="150">
          <template #default="{ row }">
            <div>¥ {{ money(row.payableAmount) }}</div>
            <div v-if="isDepositPending(row)" class="balance-tip">待收尾款 ¥ {{ money(balanceDue(row)) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="支付" width="110">
          <template #default="{ row }">
            <StatusTag :value="row.payStatus" type="pay" />
            <el-tag v-if="isDepositPending(row)" type="warning" size="small" style="margin-left: 6px">待补尾款</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="订单状态" width="110">
          <template #default="{ row }"><StatusTag :value="row.status" type="order" /></template>
        </el-table-column>
        <el-table-column prop="itemCount" label="件数" width="70" />
        <el-table-column label="下单时间" width="170">
          <template #default="{ row }">{{ dt(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="300" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="showDetail(row)">详情</el-button>
            <el-button v-if="row.status === 'PENDING_PAY'" text type="success" size="small" @click="pay(row)">模拟支付</el-button>
            <el-button v-if="isDepositPending(row)" text type="warning" size="small" @click="payBalance(row)">补收尾款</el-button>
            <el-button v-if="canShip(row)" text type="primary" size="small" @click="openShip(row)">发货</el-button>
            <el-button v-if="isDepositPending(row)" text size="small" disabled>需先收清尾款</el-button>
            <el-button v-if="['PAID','PENDING_PAY'].includes(row.status)" text type="danger" size="small" @click="cancel(row)">取消</el-button>
            <el-button v-if="row.status === 'SHIPPED'" text type="success" size="small" @click="confirm(row)">确认收货</el-button>
            <el-button v-if="['PAID','SHIPPED','FINISHED'].includes(row.status)" text size="small" @click="openRefund(row)">售后</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
                       :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @change="load" />
      </div>
    </div>

    <el-drawer v-model="detail.visible" title="订单详情" size="760px">
      <div v-if="detail.data">
        <el-descriptions :column="3" border>
          <el-descriptions-item label="订单号">{{ detail.data.orderNo }}</el-descriptions-item>
          <el-descriptions-item label="类型">{{ ORDER_TYPE[detail.data.orderType] }}</el-descriptions-item>
          <el-descriptions-item label="状态"><StatusTag :value="detail.data.status" type="order" /></el-descriptions-item>
          <el-descriptions-item label="收货人">{{ detail.data.receiverName }}</el-descriptions-item>
          <el-descriptions-item label="电话">{{ detail.data.receiverPhone }}</el-descriptions-item>
          <el-descriptions-item label="支付状态"><StatusTag :value="detail.data.payStatus" type="pay" /></el-descriptions-item>
          <el-descriptions-item label="地址" :span="3">{{ detail.data.receiverAddress }}</el-descriptions-item>
          <el-descriptions-item label="商品金额">¥ {{ money(detail.data.totalAmount) }}</el-descriptions-item>
          <el-descriptions-item label="优惠">- ¥ {{ money(detail.data.discountAmount) }}</el-descriptions-item>
          <el-descriptions-item label="运费/服务费">¥ {{ money(detail.data.freightAmount) }}</el-descriptions-item>
          <el-descriptions-item label="应付">¥ {{ money(detail.data.payableAmount) }}</el-descriptions-item>
          <el-descriptions-item label="已付">¥ {{ money(detail.data.paidAmount) }}</el-descriptions-item>
          <el-descriptions-item label="佣金">¥ {{ money(detail.data.commissionAmount) }}</el-descriptions-item>
          <template v-if="detail.data.orderType === 'WHOLESALE'">
            <el-descriptions-item label="定金金额">¥ {{ money(detail.data.depositAmount) }}</el-descriptions-item>
            <el-descriptions-item label="待收尾款">¥ {{ money(balanceDue(detail.data)) }}</el-descriptions-item>
            <el-descriptions-item label="尾款状态">
              <el-tag v-if="isDepositPending(detail.data)" type="warning" size="small">待补收</el-tag>
              <el-tag v-else type="success" size="small">已收清</el-tag>
            </el-descriptions-item>
          </template>
        </el-descriptions>

        <div class="section-title">商品明细</div>
        <el-table :data="detail.data.items" size="small" border>
          <el-table-column prop="spuName" label="商品" min-width="180" />
          <el-table-column prop="colorName" label="颜色" width="90" />
          <el-table-column prop="sizeName" label="尺码" width="100" />
          <el-table-column label="单价" width="100">
            <template #default="{ row }">¥ {{ money(row.price) }}</template>
          </el-table-column>
          <el-table-column prop="qty" label="数量" width="70" />
          <el-table-column label="金额" width="110">
            <template #default="{ row }">¥ {{ money(row.amount) }}</template>
          </el-table-column>
        </el-table>

        <div v-if="detail.data.pickTask" class="section-title">拣货任务</div>
        <div v-if="detail.data.pickTask" class="kv">
          <dt>任务号</dt><dd class="mono">{{ detail.data.pickTask.taskNo }}</dd>
          <dt>状态</dt><dd>{{ detail.data.pickTask.status }}</dd>
          <dt>拣货人</dt><dd>{{ detail.data.pickTask.pickerName || '-' }}</dd>
        </div>
        <el-table v-if="detail.data.pickItems?.length" :data="detail.data.pickItems" size="small" border style="margin-top: 10px">
          <el-table-column prop="skuCode" label="SKU" width="160" />
          <el-table-column prop="spuName" label="商品" />
          <el-table-column prop="qty" label="应拣" width="70" />
          <el-table-column prop="pickedQty" label="已拣" width="70" />
          <el-table-column prop="diffQty" label="差异" width="70" />
        </el-table>

        <div class="section-title">支付记录</div>
        <el-table :data="detail.data.payments" size="small" border>
          <el-table-column prop="payNo" label="支付单号" width="170" />
          <el-table-column prop="payChannel" label="渠道" width="90" />
          <el-table-column label="金额" width="110">
            <template #default="{ row }">¥ {{ money(row.amount) }}</template>
          </el-table-column>
          <el-table-column prop="status" label="状态" width="90" />
          <el-table-column label="时间" width="170">
            <template #default="{ row }">{{ dt(row.paidAt) }}</template>
          </el-table-column>
        </el-table>

        <template v-if="detail.data.refunds?.length">
          <div class="section-title">售后记录</div>
          <el-table :data="detail.data.refunds" size="small" border>
            <el-table-column prop="refundNo" label="退款单号" width="160" />
            <el-table-column prop="type" label="类型" width="120" />
            <el-table-column prop="reasonCategory" label="原因" width="100" />
            <el-table-column label="金额" width="100">
              <template #default="{ row }">¥ {{ money(row.amount) }}</template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="110" />
          </el-table>
        </template>
      </div>
    </el-drawer>

    <el-dialog v-model="shipDialog.visible" title="发货" width="460px">
      <el-form :model="shipDialog.form" label-width="90px">
        <el-form-item label="快递公司"><el-input v-model="shipDialog.form.expressCompany" /></el-form-item>
        <el-form-item label="快递单号"><el-input v-model="shipDialog.form.expressNo" placeholder="留空自动生成" /></el-form-item>
        <div class="form-tip">发货将扣减实物库存，并生成物流轨迹；批发订单需付清尾款。</div>
      </el-form>
      <template #footer>
        <el-button @click="shipDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="doShip">确认发货</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="refundDialog.visible" title="发起售后" width="520px">
      <el-form :model="refundDialog.form" label-width="100px">
        <el-form-item label="售后类型">
          <el-radio-group v-model="refundDialog.form.type">
            <el-radio-button value="REFUND_ONLY">仅退款</el-radio-button>
            <el-radio-button value="RETURN_REFUND">退货退款</el-radio-button>
            <el-radio-button value="EXCHANGE">换货</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="原因分类">
          <el-select v-model="refundDialog.form.reasonCategory" style="width: 100%">
            <el-option label="尺码不符" value="SIZE" />
            <el-option label="色差" value="COLOR" />
            <el-option label="质量问题" value="QUALITY" />
            <el-option label="发错货" value="WRONG" />
          </el-select>
        </el-form-item>
        <el-form-item label="退款金额"><el-input-number v-model="refundDialog.form.amount" :min="0" :precision="2" /></el-form-item>
        <el-form-item label="说明"><el-input v-model="refundDialog.form.reason" type="textarea" :rows="3" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="refundDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="doRefund">提交售后</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '../../components/PageHeader.vue'
import StatusTag from '../../components/StatusTag.vue'
import { fulfillApi, orderApi } from '../../api'
import { ORDER_TYPE, dt, money } from '../../utils/format'

const loading = ref(false)
const rows = ref<any[]>([])
const total = ref(0)
const query = reactive({ page: 1, size: 20, keyword: '', orderType: '', status: '', start: '', end: '' })
const detail = reactive({ visible: false, data: null as any })
const shipDialog = reactive({ visible: false, orderId: 0, form: { expressCompany: '顺丰', expressNo: '' } })
const refundDialog = reactive({ visible: false, orderId: 0, form: {} as any })

const statuses = [
  { label: '待支付', value: 'PENDING_PAY' }, { label: '已支付', value: 'PAID' },
  { label: '拣货中', value: 'PICKING' }, { label: '已打包', value: 'PACKED' },
  { label: '已发货', value: 'SHIPPED' }, { label: '已完成', value: 'FINISHED' },
  { label: '售后中', value: 'AFTER_SALE' }, { label: '已取消', value: 'CANCELLED' },
  { label: '缺货处理', value: 'STOCK_SHORT' }
]

async function load() {
  loading.value = true
  try {
    const data: any = await orderApi.page({
      page: query.page, size: query.size, keyword: query.keyword || undefined,
      orderType: query.orderType || undefined, status: query.status || undefined,
      start: query.start || undefined, end: query.end || undefined
    })
    rows.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

async function showDetail(row: any) {
  detail.data = await orderApi.detail(row.id)
  detail.visible = true
}

async function pay(row: any) {
  await orderApi.pay(row.id)
  ElMessage.success('模拟支付成功，已生成拣货任务')
  load()
}

function isDepositPending(row: any) {
  return row?.orderType === 'WHOLESALE' && row?.payStatus === 'DEPOSIT_PAID'
}

function balanceDue(row: any) {
  return Math.max(Number(row?.payableAmount || 0) - Number(row?.paidAmount || 0), 0)
}

function canShip(row: any) {
  if (!['PAID', 'PICKING', 'PACKED'].includes(row.status)) return false
  return !(row.orderType === 'WHOLESALE' && row.payStatus !== 'PAID')
}

async function payBalance(row: any) {
  await orderApi.pay(row.id, 'BALANCE')
  ElMessage.success('尾款已收，可安排发货')
  await load()
  if (detail.visible && detail.data?.id === row.id) {
    detail.data = await orderApi.detail(row.id)
  }
}

async function cancel(row: any) {
  const { value } = await ElMessageBox.prompt('请输入取消原因', '取消订单', { inputValue: '客户取消' })
  await orderApi.cancel(row.id, value)
  ElMessage.success('订单已取消，库存已释放')
  load()
}

function openShip(row: any) {
  shipDialog.orderId = row.id
  shipDialog.form = { expressCompany: '顺丰', expressNo: '' }
  shipDialog.visible = true
}

async function doShip() {
  await fulfillApi.ship(shipDialog.orderId, shipDialog.form)
  ElMessage.success('已发货，库存已扣减')
  shipDialog.visible = false
  load()
}

async function confirm(row: any) {
  await orderApi.confirm(row.id)
  ElMessage.success('已确认收货')
  load()
}

function openRefund(row: any) {
  refundDialog.orderId = row.id
  refundDialog.form = { type: 'REFUND_ONLY', reasonCategory: 'SIZE', amount: Number(row.payableAmount || 0), reason: '' }
  refundDialog.visible = true
}

async function doRefund() {
  await orderApi.refund(refundDialog.orderId, refundDialog.form)
  ElMessage.success('售后已提交，请在售后处理中审批')
  refundDialog.visible = false
  load()
}

onMounted(load)
</script>

<style scoped>
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
.balance-tip { margin-top: 2px; color: var(--el-color-warning); font-size: 12px; }
</style>
