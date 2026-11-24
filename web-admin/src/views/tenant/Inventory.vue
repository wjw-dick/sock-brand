<template>
  <div class="page">
    <PageHeader title="仓库与库存" sub="四口径：实物 / 可售 / 锁定 / 在途；三渠道可售量分配，避免零售与代发互相挤占">
      <template #actions>
        <el-button @click="load"><el-icon><Refresh /></el-icon>刷新</el-button>
        <el-button @click="openWarehouse()">新增仓库</el-button>
      </template>
    </PageHeader>

    <div class="grid grid-4">
      <StatCard label="缺货款" :value="alerts.outOfStock?.length || 0" icon="Warning" extra="建议立即补产或下架" />
      <StatCard label="低于安全库存" :value="alerts.lowStock?.length || 0" icon="Bell" extra="按 SKU 汇总" />
      <StatCard label="断码款" :value="alerts.breakSize?.length || 0" icon="Grid" extra="部分尺码缺货" />
      <StatCard label="滞销款" :value="alerts.slowMoving?.length || 0" icon="TrendCharts" extra="30 天无出库" />
    </div>

    <div class="card" style="margin-top: 16px">
      <div class="card-title">仓库</div>
      <el-table :data="warehouses" stripe border size="small">
        <el-table-column prop="code" label="编码" width="100" />
        <el-table-column prop="name" label="仓库名称" width="150" />
        <el-table-column label="类型" width="110">
          <template #default="{ row }">{{ whType(row.type) }}</template>
        </el-table-column>
        <el-table-column prop="address" label="地址" min-width="200" />
        <el-table-column prop="manager" label="负责人" width="110" />
        <el-table-column label="操作" width="140">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="openWarehouse(row)">编辑</el-button>
            <el-button text type="danger" size="small" @click="removeWarehouse(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <div class="card">
      <el-tabs v-model="tab">
        <el-tab-pane label="库存列表" name="stock">
          <div class="toolbar">
            <el-input v-model="query.keyword" placeholder="款号 / SKU 编码" clearable style="width: 220px" @keyup.enter="loadStock" />
            <el-select v-model="query.warehouseId" placeholder="仓库" clearable style="width: 150px">
              <el-option v-for="w in warehouses" :key="w.id" :label="w.name" :value="w.id" />
            </el-select>
            <el-select v-model="query.stockState" placeholder="库存状态" clearable style="width: 140px">
              <el-option label="正常" value="NORMAL" />
              <el-option label="低于安全库存" value="LOW" />
              <el-option label="缺货" value="OUT" />
            </el-select>
            <el-button type="primary" @click="loadStock">查询</el-button>
            <div class="grow" />
            <el-button @click="openInbound()">手工入库</el-button>
          </div>
          <el-table v-loading="loading" :data="stocks" stripe border>
            <el-table-column label="图片" width="70">
              <template #default="{ row }">
                <el-image v-if="row.imageUrl" :src="row.imageUrl" style="width: 44px; height: 44px; border-radius: 4px" fit="cover" />
              </template>
            </el-table-column>
            <el-table-column prop="spuName" label="商品" min-width="200" />
            <el-table-column prop="skuCode" label="SKU 编码" width="170" />
            <el-table-column prop="colorName" label="颜色" width="90" />
            <el-table-column prop="sizeName" label="尺码" width="100" />
            <el-table-column prop="physical" label="实物" width="80" />
            <el-table-column prop="locked" label="锁定" width="80" />
            <el-table-column prop="availableRetail" label="零售可售" width="95" />
            <el-table-column prop="availableWholesale" label="批采可售" width="100" />
            <el-table-column prop="availableAgent" label="代发可售" width="95" />
            <el-table-column prop="safety" label="安全库存" width="90" />
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="row.state === 'OUT' ? 'danger' : row.state === 'LOW' ? 'warning' : 'success'" size="small">
                  {{ row.state === 'OUT' ? '缺货' : row.state === 'LOW' ? '偏低' : '正常' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="200" fixed="right">
              <template #default="{ row }">
                <el-button text type="primary" size="small" @click="openBatches(row)">批次</el-button>
                <el-button text size="small" @click="openAlloc(row)">渠道分配</el-button>
                <el-button text type="success" size="small" @click="openInbound(row)">入库</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="pager">
            <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
                           layout="total, prev, pager, next" @change="loadStock" />
          </div>
        </el-tab-pane>

        <el-tab-pane label="预警" name="alerts">
          <div class="grid grid-2">
            <div class="alert-card">
              <div class="card-title">缺货款</div>
              <el-table :data="alerts.outOfStock" size="small">
                <el-table-column prop="spuName" label="商品" />
                <el-table-column prop="skuCode" label="SKU" width="170" />
                <el-table-column prop="physical" label="实物" width="70" />
              </el-table>
            </div>
            <div class="alert-card">
              <div class="card-title">断码款</div>
              <el-table :data="alerts.breakSize" size="small">
                <el-table-column prop="spuName" label="商品" />
                <el-table-column prop="totalSizes" label="总尺码" width="90" />
                <el-table-column label="缺货尺码" min-width="180">
                  <template #default="{ row }">{{ (row.missingSizes || []).join('、') }}</template>
                </el-table-column>
              </el-table>
            </div>
          </div>
          <div class="card" style="margin-top: 16px">
            <div class="card-title">每日对账</div>
            <div class="toolbar">
              <el-button type="primary" @click="doReconcile">立即校验四口径</el-button>
              <span class="muted">实物 − 锁定 − 渠道预留 = 可售；差异生成告警</span>
            </div>
            <el-alert v-if="reconcileResult" :type="reconcileResult.passed ? 'success' : 'error'" :closable="false"
                      :title="reconcileResult.passed ? `校验通过，共检查 ${reconcileResult.checked} 条库存` : `发现 ${reconcileResult.issues?.length} 条异常`" />
            <div v-if="reconcileResult && !reconcileResult.passed" class="alert-line" style="margin-top: 10px">
              <div v-for="(i, idx) in reconcileResult.issues" :key="idx">{{ i.skuId }} / {{ i.batchNo }}：{{ i.message }}</div>
            </div>
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-dialog v-model="warehouseDialog.visible" title="仓库" width="480px">
      <el-form :model="warehouseDialog.form" label-width="90px">
        <el-form-item label="编码"><el-input v-model="warehouseDialog.form.code" /></el-form-item>
        <el-form-item label="名称"><el-input v-model="warehouseDialog.form.name" /></el-form-item>
        <el-form-item label="类型">
          <el-select v-model="warehouseDialog.form.type" style="width: 100%">
            <el-option label="成品仓" value="FINISHED" />
            <el-option label="档口仓" value="STALL" />
            <el-option label="退货仓" value="RETURN" />
          </el-select>
        </el-form-item>
        <el-form-item label="地址"><el-input v-model="warehouseDialog.form.address" /></el-form-item>
        <el-form-item label="负责人"><el-input v-model="warehouseDialog.form.manager" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="warehouseDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="saveWarehouse">保存</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="batchDrawer.visible" title="批次库存" size="620px">
      <div class="muted" style="margin-bottom: 10px">{{ batchDrawer.row?.spuName }} · {{ batchDrawer.row?.skuCode }}</div>
      <el-table :data="batches" size="small" border>
        <el-table-column prop="batchNo" label="批次缸号" width="140" />
        <el-table-column prop="colorBatch" label="染色批" width="110" />
        <el-table-column prop="warehouseId" label="仓库 ID" width="90" />
        <el-table-column prop="physicalQty" label="实物" width="80" />
        <el-table-column prop="lockedQty" label="锁定" width="80" />
        <el-table-column prop="inTransitQty" label="在途" width="80" />
        <el-table-column prop="available" label="可用" width="80" />
      </el-table>
    </el-drawer>

    <el-dialog v-model="inboundDialog.visible" title="手工入库" width="500px">
      <el-form :model="inboundDialog.form" label-width="100px">
        <el-form-item label="SKU ID"><el-input-number v-model="inboundDialog.form.skuId" :min="1" :disabled="!!inboundDialog.form.skuIdLocked" style="width: 100%" /></el-form-item>
        <el-form-item label="仓库">
          <el-select v-model="inboundDialog.form.warehouseId" style="width: 100%">
            <el-option v-for="w in warehouses" :key="w.id" :label="w.name" :value="w.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="批次缸号"><el-input v-model="inboundDialog.form.batchNo" placeholder="如 B202611A" /></el-form-item>
        <el-form-item label="数量"><el-input-number v-model="inboundDialog.form.qty" :min="1" /></el-form-item>
        <el-form-item label="类型">
          <el-select v-model="inboundDialog.form.txnType" style="width: 100%">
            <el-option label="生产入库" value="PROD_IN" />
            <el-option label="采购入库" value="PURCHASE_IN" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="inboundDialog.form.remark" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="inboundDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="doInbound">确认入库</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="allocDialog.visible" title="三渠道可售量分配" width="520px">
      <div class="muted" style="margin-bottom: 12px">{{ allocDialog.skuCode }} · 比例合计必须为 100%</div>
      <el-form label-width="90px">
        <el-form-item v-for="item in allocDialog.items" :key="item.channel" :label="CHANNEL_LABEL[item.channel]">
          <el-input-number v-model="item.ratio" :min="0" :max="100" :precision="2" />
          <span class="muted" style="margin-left: 10px">%</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="allocDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="saveAlloc">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '../../components/PageHeader.vue'
import StatCard from '../../components/StatCard.vue'
import { inventoryApi } from '../../api'
import { CHANNEL_LABEL } from '../../utils/format'

const tab = ref('stock')
const loading = ref(false)
const warehouses = ref<any[]>([])
const stocks = ref<any[]>([])
const total = ref(0)
const alerts = ref<any>({})
const batches = ref<any[]>([])
const reconcileResult = ref<any>(null)
const query = reactive({ page: 1, size: 20, keyword: '', warehouseId: null as any, stockState: '' })
const warehouseDialog = reactive({ visible: false, form: {} as any })
const batchDrawer = reactive({ visible: false, row: null as any })
const inboundDialog = reactive({ visible: false, form: {} as any })
const allocDialog = reactive({ visible: false, skuId: 0, skuCode: '', items: [] as any[] })

function whType(t: string) {
  return { FINISHED: '成品仓', STALL: '档口仓', RETURN: '退货仓' }[t] || t
}

async function load() {
  warehouses.value = await inventoryApi.warehouses() as any[]
  alerts.value = await inventoryApi.alerts()
  await loadStock()
}

async function loadStock() {
  loading.value = true
  try {
    const data: any = await inventoryApi.stockPage({
      page: query.page, size: query.size, keyword: query.keyword || undefined,
      warehouseId: query.warehouseId || undefined, stockState: query.stockState || undefined
    })
    stocks.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function openWarehouse(row?: any) {
  warehouseDialog.form = row ? { ...row } : { code: '', name: '', type: 'FINISHED', address: '', manager: '', status: 'active' }
  warehouseDialog.visible = true
}

async function saveWarehouse() {
  await inventoryApi.saveWarehouse(warehouseDialog.form)
  ElMessage.success('已保存')
  warehouseDialog.visible = false
  load()
}

async function removeWarehouse(row: any) {
  await ElMessageBox.confirm(`确认删除仓库「${row.name}」？有库存时不可删除。`, '删除确认', { type: 'warning' })
  await inventoryApi.deleteWarehouse(row.id)
  ElMessage.success('已删除')
  load()
}

async function openBatches(row: any) {
  batchDrawer.row = row
  batches.value = await inventoryApi.batches(row.skuId) as any[]
  batchDrawer.visible = true
}

function openInbound(row?: any) {
  inboundDialog.form = {
    skuId: row ? row.skuId : null, skuIdLocked: !!row,
    warehouseId: warehouses.value[0]?.id, batchNo: '', qty: 1, txnType: 'PROD_IN', remark: '手工入库'
  }
  inboundDialog.visible = true
}

async function doInbound() {
  await inventoryApi.inbound(inboundDialog.form)
  ElMessage.success('入库成功')
  inboundDialog.visible = false
  load()
}

async function openAlloc(row: any) {
  allocDialog.skuId = row.skuId
  allocDialog.skuCode = row.skuCode
  allocDialog.items = await inventoryApi.channelAlloc(row.skuId) as any[]
  allocDialog.visible = true
}

async function saveAlloc() {
  await inventoryApi.saveChannelAlloc({ skuId: allocDialog.skuId, items: allocDialog.items })
  ElMessage.success('渠道分配已保存')
  allocDialog.visible = false
  loadStock()
}

async function doReconcile() {
  reconcileResult.value = await inventoryApi.reconcile()
}

onMounted(load)
</script>

<style scoped>
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
.alert-card { border: 1px solid var(--line); border-radius: 6px; padding: 14px; }
</style>
