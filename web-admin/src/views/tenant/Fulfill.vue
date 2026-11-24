<template>
  <div class="page">
    <PageHeader title="发货作业" sub="拣货扫码核对、打包称重、面单发货、退货质检入库">
      <template #actions>
        <el-button @click="loadAll"><el-icon><Refresh /></el-icon>刷新</el-button>
      </template>
    </PageHeader>

    <div class="grid grid-4">
      <StatCard label="待拣货" :value="work.pendingPick" icon="Box" />
      <StatCard label="拣货中" :value="work.picking" icon="EditPen" />
      <StatCard label="待发货" :value="work.packed" icon="Van" />
      <StatCard label="退货待质检" :value="work.returnQc" icon="RefreshLeft" />
    </div>

    <div class="card" style="margin-top: 16px">
      <el-tabs v-model="tab">
        <el-tab-pane label="拣货任务" name="pick">
          <el-table v-loading="loading" :data="picks" stripe border>
            <el-table-column prop="task.taskNo" label="任务号" width="170" />
            <el-table-column prop="orderNo" label="订单号" width="180" />
            <el-table-column label="类型" width="80">
              <template #default="{ row }">{{ ORDER_TYPE[row.orderType] || row.orderType }}</template>
            </el-table-column>
            <el-table-column prop="receiver" label="收货人" width="110" />
            <el-table-column prop="task.status" label="状态" width="100" />
            <el-table-column prop="task.pickerName" label="拣货人" width="110" />
            <el-table-column label="操作" width="150">
              <template #default="{ row }">
                <el-button text type="primary" size="small" @click="openPick(row)">开始拣货</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="pager">
            <el-pagination v-model:current-page="pickQuery.page" v-model:page-size="pickQuery.size"
                           :total="pickTotal" layout="total, prev, pager, next" @change="loadPicks" />
          </div>
        </el-tab-pane>

        <el-tab-pane label="打包发货" name="ship">
          <div class="toolbar">
            <el-select v-model="shipQuery.status" placeholder="订单状态" clearable style="width: 150px">
              <el-option label="已支付" value="PAID" />
              <el-option label="拣货中" value="PICKING" />
              <el-option label="已打包" value="PACKED" />
            </el-select>
            <el-button type="primary" @click="loadShipOrders">查询</el-button>
          </div>
          <el-table :data="shipOrders" stripe border>
            <el-table-column prop="orderNo" label="订单号" width="190" />
            <el-table-column prop="receiverName" label="收货人" width="110" />
            <el-table-column prop="receiverAddress" label="地址" min-width="220" show-overflow-tooltip />
            <el-table-column label="金额" width="110">
              <template #default="{ row }">¥ {{ money(row.payableAmount) }}</template>
            </el-table-column>
            <el-table-column label="状态" width="100">
              <template #default="{ row }"><StatusTag :value="row.status" type="order" /></template>
            </el-table-column>
            <el-table-column label="操作" width="160">
              <template #default="{ row }">
                <el-button text type="primary" size="small" @click="openPack(row)">打包并发货</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="退货入库" name="return">
          <el-table :data="returns" stripe border>
            <el-table-column prop="ret.returnNo" label="退货单号" width="170" />
            <el-table-column prop="orderNo" label="订单号" width="180" />
            <el-table-column prop="ret.status" label="状态" width="100" />
            <el-table-column prop="ret.qcResult" label="质检结果" width="110" />
            <el-table-column label="商品" min-width="240">
              <template #default="{ row }">
                <div v-for="it in row.items" :key="it.id" class="muted">
                  SKU {{ it.skuId }} × {{ it.qty }} <span v-if="it.qcResult">（{{ it.qcResult }}）</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="140">
              <template #default="{ row }">
                <el-button v-if="row.ret.status === 'SIGNED'" text type="primary" size="small" @click="openQc(row)">质检分级</el-button>
                <span v-else class="muted">已完成</span>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-dialog v-model="pickDialog.visible" title="拣货扫码核对" width="760px" destroy-on-close>
      <div v-if="pickDialog.data">
        <el-descriptions :column="3" border size="small">
          <el-descriptions-item label="任务号">{{ pickDialog.data.task.taskNo }}</el-descriptions-item>
          <el-descriptions-item label="订单号">{{ pickDialog.data.order.orderNo }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ pickDialog.data.task.status }}</el-descriptions-item>
          <el-descriptions-item label="收货人">{{ pickDialog.data.order.receiverName }}</el-descriptions-item>
          <el-descriptions-item label="电话">{{ pickDialog.data.order.receiverPhone }}</el-descriptions-item>
          <el-descriptions-item label="地址">{{ pickDialog.data.order.receiverAddress }}</el-descriptions-item>
        </el-descriptions>
        <div class="scan-bar">
          <el-input v-model="scan.skuCode" placeholder="扫描 / 输入 SKU 编码" style="width: 260px" @keyup.enter="doScan" />
          <el-input-number v-model="scan.qty" :min="1" />
          <el-button type="primary" @click="doScan">核对并拣货</el-button>
          <el-button @click="startPick">开始任务</el-button>
        </div>
        <el-table :data="pickDialog.data.items" size="small" border>
          <el-table-column prop="skuCode" label="SKU 编码" width="180" />
          <el-table-column prop="spuName" label="商品" />
          <el-table-column prop="colorName" label="颜色" width="90" />
          <el-table-column prop="sizeName" label="尺码" width="100" />
          <el-table-column prop="qty" label="应拣" width="70" />
          <el-table-column prop="pickedQty" label="已拣" width="70" />
          <el-table-column label="操作" width="120">
            <template #default="{ row }">
              <el-button v-if="row.pickedQty < row.qty" text type="warning" size="small" @click="shortage(row)">缺货</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-dialog>

    <el-dialog v-model="packDialog.visible" title="打包并发货" width="480px">
      <el-form :model="packDialog.form" label-width="100px">
        <el-form-item label="订单号">{{ packDialog.orderNo }}</el-form-item>
        <el-form-item label="称重 kg"><el-input-number v-model="packDialog.form.weight" :min="0" :precision="2" /></el-form-item>
        <el-form-item label="快递公司"><el-input v-model="packDialog.form.expressCompany" /></el-form-item>
        <el-form-item label="快递单号"><el-input v-model="packDialog.form.expressNo" placeholder="留空自动生成" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="packDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="doPackShip">打包并发货</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="qcDialog.visible" title="退货质检分级" width="480px">
      <el-form :model="qcDialog.form" label-width="100px">
        <el-form-item label="质检结果">
          <el-radio-group v-model="qcDialog.form.qcResult">
            <el-radio-button value="RESELL">可再售</el-radio-button>
            <el-radio-button value="DEGRADE">降级</el-radio-button>
            <el-radio-button value="LOSS">报损</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="qcDialog.form.remark" type="textarea" :rows="3" /></el-form-item>
        <div class="form-tip">可再售回成品仓；降级入退货仓；报损不回库存。质检通过后关联退款自动完成。</div>
      </el-form>
      <template #footer>
        <el-button @click="qcDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="doQc">提交质检</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '../../components/PageHeader.vue'
import StatCard from '../../components/StatCard.vue'
import StatusTag from '../../components/StatusTag.vue'
import { fulfillApi, orderApi } from '../../api'
import { ORDER_TYPE, money } from '../../utils/format'

const tab = ref('pick')
const loading = ref(false)
const work = ref<any>({})
const picks = ref<any[]>([])
const pickTotal = ref(0)
const pickQuery = reactive({ page: 1, size: 20 })
const shipOrders = ref<any[]>([])
const shipQuery = reactive({ status: 'PAID' })
const returns = ref<any[]>([])
const scan = reactive({ skuCode: '', qty: 1 })
const pickDialog = reactive({ visible: false, id: 0, data: null as any })
const packDialog = reactive({ visible: false, orderId: 0, orderNo: '', form: {} as any })
const qcDialog = reactive({ visible: false, id: 0, form: { qcResult: 'RESELL', remark: '' } })

async function loadAll() {
  work.value = await fulfillApi.workbench()
  await Promise.all([loadPicks(), loadShipOrders(), loadReturns()])
}

async function loadPicks() {
  loading.value = true
  try {
    const data: any = await fulfillApi.picks({ page: pickQuery.page, size: pickQuery.size })
    picks.value = data.list
    pickTotal.value = data.total
  } finally {
    loading.value = false
  }
}

async function loadShipOrders() {
  const data: any = await orderApi.page({ page: 1, size: 100, status: shipQuery.status || 'PAID' })
  shipOrders.value = data.list.filter((o: any) => ['PAID', 'PICKING', 'PACKED'].includes(o.status))
}

async function loadReturns() {
  const data: any = await fulfillApi.returns({ page: 1, size: 50 })
  returns.value = data.list
}

async function openPick(row: any) {
  pickDialog.id = row.task.id
  pickDialog.data = await fulfillApi.pick(row.task.id)
  scan.skuCode = ''
  scan.qty = 1
  pickDialog.visible = true
}

async function startPick() {
  await fulfillApi.startPick(pickDialog.id)
  ElMessage.success('任务已开始')
  pickDialog.data = await fulfillApi.pick(pickDialog.id)
  loadPicks()
}

async function doScan() {
  if (!scan.skuCode) return
  const result: any = await fulfillApi.scan(pickDialog.id, { skuCode: scan.skuCode, qty: scan.qty })
  ElMessage.success(result.allPicked ? '全部拣货完成' : '核对通过')
  pickDialog.data = await fulfillApi.pick(pickDialog.id)
  scan.skuCode = ''
  scan.qty = 1
  loadPicks()
}

async function shortage(row: any) {
  const { value } = await ElMessageBox.prompt(`SKU ${row.skuCode} 缺货数量`, '缺货登记', {
    inputValue: String(row.qty - row.pickedQty), inputPattern: /^\d+$/, inputErrorMessage: '请输入数字'
  })
  await fulfillApi.shortage(pickDialog.id, { itemId: row.id, diffQty: Number(value), reason: '仓库实物缺码' })
  ElMessage.warning('已登记缺货，订单转缺货处理')
  pickDialog.data = await fulfillApi.pick(pickDialog.id)
  loadAll()
}

function openPack(row: any) {
  packDialog.orderId = row.id
  packDialog.orderNo = row.orderNo
  packDialog.form = { weight: 0.5, expressCompany: '顺丰', expressNo: '' }
  packDialog.visible = true
}

async function doPackShip() {
  await fulfillApi.pack(packDialog.orderId, {
    weight: packDialog.form.weight, expressCompany: packDialog.form.expressCompany,
    expressNo: packDialog.form.expressNo || 'SF' + Date.now()
  })
  await fulfillApi.ship(packDialog.orderId, {
    expressCompany: packDialog.form.expressCompany,
    expressNo: packDialog.form.expressNo || 'SF' + Date.now()
  })
  ElMessage.success('已打包并发货')
  packDialog.visible = false
  loadAll()
}

function openQc(row: any) {
  qcDialog.id = row.ret.id
  qcDialog.form = { qcResult: 'RESELL', remark: '' }
  qcDialog.visible = true
}

async function doQc() {
  await fulfillApi.qcReturn(qcDialog.id, qcDialog.form)
  ElMessage.success('质检完成，库存已按分级处理')
  qcDialog.visible = false
  loadAll()
}

onMounted(loadAll)
</script>

<style scoped>
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
.scan-bar { display: flex; gap: 10px; align-items: center; margin: 16px 0; }
</style>
