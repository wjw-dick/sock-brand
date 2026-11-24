<template>
  <div class="page">
    <PageHeader title="供应商" sub="纱线 / 辅料 / 染厂 / 外协；资质到期阻断采购，供货单、对账与结算闭环">
      <template #actions>
        <el-button @click="loadAll"><el-icon><Refresh /></el-icon>刷新</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <el-tabs v-model="tab">
        <el-tab-pane label="供应商档案" name="suppliers">
          <div class="toolbar">
            <el-input v-model="supplierQuery.keyword" placeholder="名称 / 编号" clearable style="width: 200px" />
            <el-button type="primary" @click="loadSuppliers">查询</el-button>
            <div class="grow" />
            <el-button type="primary" @click="openSupplier()">新增供应商</el-button>
          </div>
          <el-table :data="suppliers" stripe border>
            <el-table-column prop="supplierNo" label="编号" width="180" />
            <el-table-column prop="name" label="名称" min-width="180" />
            <el-table-column prop="type" label="类型" width="110" />
            <el-table-column prop="contact" label="联系人" width="100" />
            <el-table-column prop="phone" label="电话" width="130" />
            <el-table-column prop="accountPeriod" label="账期(天)" width="90" />
            <el-table-column label="资质" width="120">
              <template #default="{ row }">
                <el-tag :type="row.qualified ? 'success' : 'danger'" size="small">
                  {{ row.qualified ? '有效' : '已过期/停用' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="执照到期" width="120">
              <template #default="{ row }">{{ day(row.licenseExpire) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="110">
              <template #default="{ row }">
                <el-button text type="primary" size="small" @click="openSupplier(row)">编辑</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="供货单" name="pos">
          <div class="toolbar">
            <el-button type="primary" @click="openPo()">新建供货单</el-button>
          </div>
          <el-table :data="pos" stripe border>
            <el-table-column prop="po.poNo" label="单号" width="180" />
            <el-table-column prop="supplierName" label="供应商" width="180" />
            <el-table-column prop="po.poType" label="类型" width="100" />
            <el-table-column label="金额" width="120">
              <template #default="{ row }">¥ {{ money(row.po.totalAmount) }}</template>
            </el-table-column>
            <el-table-column label="交期" width="110">
              <template #default="{ row }">{{ day(row.po.deliveryDate) }}</template>
            </el-table-column>
            <el-table-column prop="po.status" label="状态" width="110" />
            <el-table-column label="操作" width="260">
              <template #default="{ row }">
                <el-button v-if="row.po.status === 'PENDING'" text type="success" size="small" @click="poAction(row, 'accept')">接单</el-button>
                <el-button v-if="row.po.status === 'PENDING'" text type="danger" size="small" @click="poAction(row, 'reject')">拒单</el-button>
                <el-button v-if="row.po.status === 'ACCEPTED'" text type="primary" size="small" @click="poAction(row, 'ship')">发货</el-button>
                <el-button v-if="row.po.status === 'SHIPPED'" text type="success" size="small" @click="poAction(row, 'receive')">到货验收</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="对账" name="reconciliations">
          <div class="toolbar">
            <el-button type="primary" @click="openReconciliation">生成对账单</el-button>
          </div>
          <el-table :data="reconciliations" stripe border>
            <el-table-column prop="reconciliationNo" label="对账单号" width="180" />
            <el-table-column prop="supplierName" label="供应商" width="180" />
            <el-table-column prop="period" label="账期" width="110" />
            <el-table-column label="金额" width="120">
              <template #default="{ row }">¥ {{ money(row.amount) }}</template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="110" />
            <el-table-column prop="disputeReason" label="差异原因" min-width="160" />
            <el-table-column label="操作" width="200">
              <template #default="{ row }">
                <el-button v-if="row.status !== 'CONFIRMED'" text type="success" size="small" @click="confirmReconciliation(row)">确认</el-button>
                <el-button v-if="row.status !== 'CONFIRMED'" text type="warning" size="small" @click="disputeReconciliation(row)">差异申诉</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="结算" name="settlements">
          <div class="toolbar">
            <el-button type="primary" @click="openSettlement">生成结算单</el-button>
          </div>
          <el-table :data="settlements" stripe border>
            <el-table-column prop="settlementNo" label="结算单号" width="180" />
            <el-table-column prop="supplierName" label="供应商" width="180" />
            <el-table-column label="金额" width="120">
              <template #default="{ row }">¥ {{ money(row.amount) }}</template>
            </el-table-column>
            <el-table-column prop="invoiceStatus" label="开票" width="110" />
            <el-table-column prop="status" label="状态" width="110" />
            <el-table-column label="操作" width="260">
              <template #default="{ row }">
                <el-button v-if="row.invoiceStatus === 'REQUESTED'" text type="primary" size="small" @click="issueInvoice(row)">开票</el-button>
                <el-button v-if="row.status !== 'PAID'" text type="success" size="small" @click="paySettlement(row)">打款</el-button>
                <span v-if="row.status === 'PAID'" class="muted">已结清</span>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-dialog v-model="supplierDialog.visible" :title="supplierDialog.form.id ? '编辑供应商' : '新增供应商'" width="600px">
      <el-form :model="supplierDialog.form" label-width="110px">
        <el-form-item label="名称"><el-input v-model="supplierDialog.form.name" /></el-form-item>
        <el-form-item label="类型">
          <el-select v-model="supplierDialog.form.type" style="width: 100%">
            <el-option label="纱线" value="YARN" />
            <el-option label="辅料" value="AUX" />
            <el-option label="染厂" value="DYE" />
            <el-option label="外协成品" value="OUTSOURCE" />
          </el-select>
        </el-form-item>
        <el-form-item label="联系人"><el-input v-model="supplierDialog.form.contact" /></el-form-item>
        <el-form-item label="电话"><el-input v-model="supplierDialog.form.phone" /></el-form-item>
        <el-form-item label="账期（天）"><el-input-number v-model="supplierDialog.form.accountPeriod" :min="0" /></el-form-item>
        <el-form-item label="执照到期">
          <el-date-picker v-model="supplierDialog.form.licenseExpire" type="date" value-format="YYYY-MM-DD" />
        </el-form-item>
        <el-form-item label="检测报告到期">
          <el-date-picker v-model="supplierDialog.form.reportExpire" type="date" value-format="YYYY-MM-DD" />
        </el-form-item>
        <template v-if="!supplierDialog.form.id">
          <el-form-item label="供应商账号"><el-input v-model="supplierDialog.form.account" placeholder="supplier" /></el-form-item>
          <el-form-item label="初始密码"><el-input v-model="supplierDialog.form.password" /></el-form-item>
        </template>
      </el-form>
      <template #footer>
        <el-button @click="supplierDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="saveSupplier">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="poDialog.visible" title="新建供货单" width="700px">
      <el-form :model="poDialog.form" label-width="100px">
        <el-form-item label="供应商">
          <el-select v-model="poDialog.form.supplierId" style="width: 100%">
            <el-option v-for="s in suppliers" :key="s.id" :label="s.name" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="交期">
          <el-date-picker v-model="poDialog.form.deliveryDate" type="date" value-format="YYYY-MM-DD" />
        </el-form-item>
        <el-form-item label="明细">
          <el-table :data="poDialog.items" size="small" border>
            <el-table-column label="物料"><template #default="{ row }"><el-input v-model="row.itemName" size="small" /></template></el-table-column>
            <el-table-column label="规格" width="150"><template #default="{ row }"><el-input v-model="row.spec" size="small" /></template></el-table-column>
            <el-table-column label="数量" width="120"><template #default="{ row }"><el-input-number v-model="row.qty" :min="1" size="small" /></template></el-table-column>
            <el-table-column label="单价" width="120"><template #default="{ row }"><el-input-number v-model="row.unitPrice" :min="0" :precision="2" size="small" /></template></el-table-column>
            <el-table-column width="70"><template #default="{ $index }"><el-button text type="danger" size="small" @click="poDialog.items.splice($index, 1)">删</el-button></template></el-table-column>
          </el-table>
          <el-button size="small" style="margin-top: 8px" @click="poDialog.items.push({ itemName: '', spec: '', qty: 1, unitPrice: 0 })">添加物料</el-button>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="poDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="savePo">创建</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="reconciliationDialog.visible" title="生成对账单" width="480px">
      <el-form :model="reconciliationDialog.form" label-width="100px">
        <el-form-item label="供应商">
          <el-select v-model="reconciliationDialog.form.supplierId" style="width: 100%">
            <el-option v-for="s in suppliers" :key="s.id" :label="s.name" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="账期"><el-input v-model="reconciliationDialog.form.period" placeholder="2026-11" /></el-form-item>
        <el-form-item label="金额"><el-input-number v-model="reconciliationDialog.form.amount" :min="0" :precision="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reconciliationDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="createReconciliation">生成</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="settlementDialog.visible" title="生成结算单" width="480px">
      <el-form :model="settlementDialog.form" label-width="100px">
        <el-form-item label="供应商">
          <el-select v-model="settlementDialog.form.supplierId" style="width: 100%">
            <el-option v-for="s in suppliers" :key="s.id" :label="s.name" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="对账单 ID"><el-input-number v-model="settlementDialog.form.reconciliationId" :min="1" /></el-form-item>
        <el-form-item label="金额"><el-input-number v-model="settlementDialog.form.amount" :min="0" :precision="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="settlementDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="createSettlement">生成</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '../../components/PageHeader.vue'
import { supplyApi } from '../../api'
import { day, money } from '../../utils/format'

const tab = ref('suppliers')
const suppliers = ref<any[]>([])
const pos = ref<any[]>([])
const reconciliations = ref<any[]>([])
const settlements = ref<any[]>([])
const supplierQuery = reactive({ keyword: '' })
const supplierDialog = reactive({ visible: false, form: {} as any })
const poDialog = reactive({ visible: false, form: {} as any, items: [] as any[] })
const reconciliationDialog = reactive({ visible: false, form: {} as any })
const settlementDialog = reactive({ visible: false, form: {} as any })

async function loadAll() {
  await Promise.all([loadSuppliers(), loadPos(), loadReconciliations(), loadSettlements()])
}

async function loadSuppliers() {
  const data: any = await supplyApi.suppliers({ page: 1, size: 100, keyword: supplierQuery.keyword || undefined })
  suppliers.value = data.list
}

async function loadPos() {
  pos.value = (await supplyApi.pos({ page: 1, size: 100 }) as any).list
}

async function loadReconciliations() {
  reconciliations.value = (await supplyApi.reconciliations({ page: 1, size: 100 }) as any).list
}

async function loadSettlements() {
  settlements.value = (await supplyApi.settlements({ page: 1, size: 100 }) as any).list
}

function openSupplier(row?: any) {
  supplierDialog.form = row ? { ...row } : {
    name: '', type: 'YARN', contact: '', phone: '', accountPeriod: 30,
    licenseExpire: '', reportExpire: '', account: '', password: '123456', status: 'active'
  }
  supplierDialog.visible = true
}

async function saveSupplier() {
  await supplyApi.saveSupplier(supplierDialog.form)
  ElMessage.success('已保存')
  supplierDialog.visible = false
  loadAll()
}

function openPo() {
  poDialog.form = { supplierId: suppliers.value[0]?.id, deliveryDate: '', poType: 'PURCHASE' }
  poDialog.items = [{ itemName: '', spec: '', qty: 1, unitPrice: 0 }]
  poDialog.visible = true
}

async function savePo() {
  await supplyApi.savePo({ ...poDialog.form, items: poDialog.items })
  ElMessage.success('供货单已创建；资质过期的供应商会被阻断')
  poDialog.visible = false
  loadPos()
}

async function poAction(row: any, action: string) {
  if (action === 'reject') {
    const { value } = await ElMessageBox.prompt('请输入拒单原因', '拒单')
    await supplyApi.poAction(row.po.id, action, value)
  } else {
    await supplyApi.poAction(row.po.id, action)
  }
  ElMessage.success('操作成功')
  loadPos()
}

function openReconciliation() {
  reconciliationDialog.form = { supplierId: suppliers.value[0]?.id, period: new Date().toISOString().slice(0, 7), amount: 0 }
  reconciliationDialog.visible = true
}

async function createReconciliation() {
  await supplyApi.createReconciliation(reconciliationDialog.form)
  ElMessage.success('对账单已生成')
  reconciliationDialog.visible = false
  loadReconciliations()
}

async function confirmReconciliation(row: any) {
  await supplyApi.confirmReconciliation(row.id)
  ElMessage.success('已确认')
  loadReconciliations()
}

async function disputeReconciliation(row: any) {
  const { value } = await ElMessageBox.prompt('请输入差异原因', '差异申诉')
  await supplyApi.disputeReconciliation(row.id, value)
  ElMessage.success('已提交差异申诉')
  loadReconciliations()
}

function openSettlement() {
  settlementDialog.form = { supplierId: suppliers.value[0]?.id, reconciliationId: null, amount: 0 }
  settlementDialog.visible = true
}

async function createSettlement() {
  await supplyApi.createSettlement(settlementDialog.form)
  ElMessage.success('结算单已生成')
  settlementDialog.visible = false
  loadSettlements()
}

async function issueInvoice(row: any) {
  await supplyApi.issueInvoice(row.id)
  ElMessage.success('已开票')
  loadSettlements()
}

async function paySettlement(row: any) {
  await supplyApi.paySettlement(row.id)
  ElMessage.success('已打款')
  loadSettlements()
}

onMounted(loadAll)
</script>
