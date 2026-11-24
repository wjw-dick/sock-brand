<template>
  <div class="page">
    <PageHeader title="盘点与报损" sub="全盘 / 抽盘 / 循环盘；差异审批后调整库存；报损需原因与审批">
      <template #actions>
        <el-button @click="loadAll"><el-icon><Refresh /></el-icon>刷新</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <el-tabs v-model="tab">
        <el-tab-pane label="盘点" name="check">
          <div class="toolbar">
            <el-button type="primary" @click="openCheck"><el-icon><Plus /></el-icon>新建盘点</el-button>
          </div>
          <el-table v-loading="loading" :data="checks" stripe border>
            <el-table-column prop="checkNo" label="盘点单号" width="180" />
            <el-table-column prop="checkType" label="类型" width="100" />
            <el-table-column prop="status" label="状态" width="110" />
            <el-table-column prop="diffCount" label="差异项" width="90" />
            <el-table-column prop="creator" label="创建人" width="110" />
            <el-table-column label="审批人" width="110">
              <template #default="{ row }">{{ row.approver || '-' }}</template>
            </el-table-column>
            <el-table-column label="操作" width="220">
              <template #default="{ row }">
                <el-button v-if="row.status === 'DRAFT'" text type="primary" size="small" @click="submitCheck(row)">提交</el-button>
                <el-button v-if="row.status === 'SUBMITTED'" text type="success" size="small" @click="approveCheck(row)">审批差异</el-button>
                <el-button text size="small" @click="showItems(row)">明细</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="pager">
            <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
                           layout="total, prev, pager, next" @change="loadChecks" />
          </div>
        </el-tab-pane>

        <el-tab-pane label="报损" name="loss">
          <div class="toolbar">
            <el-button type="primary" @click="openLoss"><el-icon><Plus /></el-icon>新建报损</el-button>
          </div>
          <el-table :data="losses" stripe border>
            <el-table-column prop="lossNo" label="报损单号" width="180" />
            <el-table-column prop="skuId" label="SKU ID" width="100" />
            <el-table-column prop="qty" label="数量" width="80" />
            <el-table-column prop="reason" label="原因" width="130" />
            <el-table-column prop="status" label="状态" width="110" />
            <el-table-column prop="creator" label="创建人" width="110" />
            <el-table-column label="操作" width="120">
              <template #default="{ row }">
                <el-button v-if="row.status === 'PENDING'" text type="success" size="small" @click="approveLoss(row)">审批通过</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="调拨" name="transfer">
          <div class="toolbar">
            <el-button type="primary" @click="openTransfer"><el-icon><Plus /></el-icon>新建调拨</el-button>
          </div>
          <el-table :data="transfers" stripe border>
            <el-table-column prop="transferNo" label="调拨单号" width="180" />
            <el-table-column prop="fromWarehouseId" label="调出仓" width="100" />
            <el-table-column prop="toWarehouseId" label="调入仓" width="100" />
            <el-table-column prop="status" label="状态" width="110" />
            <el-table-column prop="creator" label="创建人" width="110" />
            <el-table-column label="操作" width="120">
              <template #default="{ row }">
                <el-button v-if="row.status === 'PENDING'" text type="success" size="small" @click="approveTransfer(row)">审批调拨</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-dialog v-model="checkDialog.visible" title="新建盘点" width="680px">
      <el-form :model="checkDialog.form" label-width="100px">
        <el-form-item label="仓库">
          <el-select v-model="checkDialog.form.warehouseId" style="width: 100%">
            <el-option v-for="w in warehouses" :key="w.id" :label="w.name" :value="w.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="盘点类型">
          <el-radio-group v-model="checkDialog.form.checkType">
            <el-radio-button value="FULL">全盘</el-radio-button>
            <el-radio-button value="SAMPLE">抽盘</el-radio-button>
            <el-radio-button value="CYCLE">循环盘</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="盘点明细">
          <el-table :data="checkDialog.items" size="small" border>
            <el-table-column label="SKU ID" width="150">
              <template #default="{ row }"><el-input-number v-model="row.skuId" :min="1" size="small" /></template>
            </el-table-column>
            <el-table-column label="批次" width="160">
              <template #default="{ row }"><el-input v-model="row.batchNo" size="small" /></template>
            </el-table-column>
            <el-table-column label="实盘数量" width="150">
              <template #default="{ row }"><el-input-number v-model="row.actualQty" :min="0" size="small" /></template>
            </el-table-column>
            <el-table-column>
              <template #default="{ $index }">
                <el-button text type="danger" size="small" @click="checkDialog.items.splice($index, 1)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-button size="small" style="margin-top: 8px" @click="checkDialog.items.push({ skuId: 1, batchNo: '', actualQty: 0 })">
            添加明细
          </el-button>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="checkDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="createCheck">创建</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="lossDialog.visible" title="新建报损" width="480px">
      <el-form :model="lossDialog.form" label-width="100px">
        <el-form-item label="仓库">
          <el-select v-model="lossDialog.form.warehouseId" style="width: 100%">
            <el-option v-for="w in warehouses" :key="w.id" :label="w.name" :value="w.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="SKU ID"><el-input-number v-model="lossDialog.form.skuId" :min="1" /></el-form-item>
        <el-form-item label="数量"><el-input-number v-model="lossDialog.form.qty" :min="1" /></el-form-item>
        <el-form-item label="原因">
          <el-select v-model="lossDialog.form.reason" style="width: 100%">
            <el-option label="次品" value="DEFECT" />
            <el-option label="污损" value="DIRTY" />
            <el-option label="色差" value="COLOR_DIFF" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="lossDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="createLoss">创建</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="transferDialog.visible" title="新建调拨" width="520px">
      <el-form :model="transferDialog.form" label-width="100px">
        <el-form-item label="调出仓">
          <el-select v-model="transferDialog.form.fromWarehouseId" style="width: 100%">
            <el-option v-for="w in warehouses" :key="w.id" :label="w.name" :value="w.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="调入仓">
          <el-select v-model="transferDialog.form.toWarehouseId" style="width: 100%">
            <el-option v-for="w in warehouses" :key="w.id" :label="w.name" :value="w.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="SKU ID"><el-input-number v-model="transferDialog.form.skuId" :min="1" /></el-form-item>
        <el-form-item label="数量"><el-input-number v-model="transferDialog.form.qty" :min="1" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="transferDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="createTransfer">创建</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '../../components/PageHeader.vue'
import { inventoryApi } from '../../api'

const tab = ref('check')
const loading = ref(false)
const warehouses = ref<any[]>([])
const checks = ref<any[]>([])
const losses = ref<any[]>([])
const transfers = ref<any[]>([])
const total = ref(0)
const query = reactive({ page: 1, size: 20 })
const checkDialog = reactive({ visible: false, form: {} as any, items: [] as any[] })
const lossDialog = reactive({ visible: false, form: {} as any })
const transferDialog = reactive({ visible: false, form: {} as any })

async function loadAll() {
  warehouses.value = await inventoryApi.warehouses() as any[]
  await Promise.all([loadChecks(), loadLosses(), loadTransfers()])
}

async function loadChecks() {
  loading.value = true
  try {
    const data: any = await inventoryApi.checks(query)
    checks.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

async function loadLosses() {
  losses.value = (await inventoryApi.losses({ page: 1, size: 50 }) as any).list
}

async function loadTransfers() {
  transfers.value = (await inventoryApi.transfers({ page: 1, size: 50 }) as any).list
}

function openCheck() {
  checkDialog.form = { warehouseId: warehouses.value[0]?.id, checkType: 'SAMPLE' }
  checkDialog.items = [{ skuId: 1, batchNo: '', actualQty: 0 }]
  checkDialog.visible = true
}

async function createCheck() {
  await inventoryApi.createCheck({ ...checkDialog.form, items: checkDialog.items })
  ElMessage.success('盘点单已创建')
  checkDialog.visible = false
  loadChecks()
}

async function submitCheck(row: any) {
  await inventoryApi.submitCheck(row.id)
  ElMessage.success('已提交，等待审批')
  loadChecks()
}

async function approveCheck(row: any) {
  await ElMessageBox.confirm('差异审批后将直接调整库存，确认继续？', '差异审批', { type: 'warning' })
  await inventoryApi.approveCheck(row.id)
  ElMessage.success('已审批，库存已调整')
  loadChecks()
}

async function showItems(row: any) {
  const items: any[] = await inventoryApi.checkItems(row.id) as any[]
  ElMessageBox.alert(
    items.map((i) => `SKU ${i.skuId} / ${i.batchNo}：账面 ${i.bookQty}，实盘 ${i.actualQty}，差异 ${i.diffQty}`).join('<br/>'),
    '盘点明细', { dangerouslyUseHTMLString: true }
  )
}

function openLoss() {
  lossDialog.form = { warehouseId: warehouses.value[0]?.id, skuId: 1, qty: 1, reason: 'DEFECT' }
  lossDialog.visible = true
}

async function createLoss() {
  await inventoryApi.createLoss(lossDialog.form)
  ElMessage.success('报损单已创建')
  lossDialog.visible = false
  loadLosses()
}

async function approveLoss(row: any) {
  await inventoryApi.approveLoss(row.id)
  ElMessage.success('报损已审批，库存已扣减')
  loadLosses()
}

function openTransfer() {
  transferDialog.form = { fromWarehouseId: warehouses.value[0]?.id, toWarehouseId: warehouses.value[1]?.id, skuId: 1, qty: 1 }
  transferDialog.visible = true
}

async function createTransfer() {
  await inventoryApi.createTransfer({ ...transferDialog.form, items: [{ skuId: transferDialog.form.skuId, qty: transferDialog.form.qty }] })
  ElMessage.success('调拨单已创建')
  transferDialog.visible = false
  loadTransfers()
}

async function approveTransfer(row: any) {
  await inventoryApi.approveTransfer(row.id)
  ElMessage.success('调拨已完成')
  loadTransfers()
}

onMounted(loadAll)
</script>

<style scoped>
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
</style>
