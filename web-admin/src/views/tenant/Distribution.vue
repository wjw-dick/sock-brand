<template>
  <div class="page">
    <PageHeader title="分销渠道" sub="等级、专属价、授信额度、佣金规则、对账结算与素材分发">
      <template #actions>
        <el-button @click="loadAll"><el-icon><Refresh /></el-icon>刷新</el-button>
      </template>
    </PageHeader>

    <div class="grid grid-3">
      <StatCard label="待结算佣金" :value="'¥ ' + money(summary.pending)" icon="Wallet" />
      <StatCard label="可提现佣金" :value="'¥ ' + money(summary.withdrawable)" icon="Money" />
      <StatCard label="已结算佣金" :value="'¥ ' + money(summary.settled)" icon="CircleCheck" />
    </div>

    <div class="card" style="margin-top: 16px">
      <el-tabs v-model="tab">
        <el-tab-pane label="分销商" name="distributors">
          <div class="toolbar">
            <el-input v-model="distQuery.keyword" placeholder="名称 / 编号" clearable style="width: 200px" />
            <el-button type="primary" @click="loadDistributors">查询</el-button>
            <div class="grow" />
            <el-button type="primary" @click="openDistributor()">新增分销商</el-button>
          </div>
          <el-table :data="distributors" stripe border>
            <el-table-column prop="distributorNo" label="编号" width="180" />
            <el-table-column prop="name" label="名称" min-width="160" />
            <el-table-column prop="levelName" label="等级" width="110" />
            <el-table-column prop="phone" label="手机号" width="130" />
            <el-table-column label="授信 / 已用" width="150">
              <template #default="{ row }">¥ {{ money(row.creditLimit) }} / {{ money(row.usedCredit) }}</template>
            </el-table-column>
            <el-table-column label="可用额度" width="120">
              <template #default="{ row }">¥ {{ money(row.availableCredit) }}</template>
            </el-table-column>
            <el-table-column prop="inviteCode" label="邀请码" width="110" />
            <el-table-column label="状态" width="90">
              <template #default="{ row }"><StatusTag :value="row.status" /></template>
            </el-table-column>
            <el-table-column label="操作" width="100">
              <template #default="{ row }">
                <el-button text type="primary" size="small" @click="openDistributor(row)">编辑</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="佣金规则" name="rules">
          <div class="toolbar">
            <el-button type="primary" @click="openRule()">新增规则</el-button>
            <span class="muted">优先级：商品 &gt; 分类 &gt; 全店；等级为空表示全部等级</span>
          </div>
          <el-table :data="rules" stripe border>
            <el-table-column prop="scope" label="范围" width="110" />
            <el-table-column prop="targetId" label="目标 ID" width="110" />
            <el-table-column prop="levelId" label="等级 ID" width="110" />
            <el-table-column prop="rate" label="比例 %" width="100" />
            <el-table-column prop="fixedAmount" label="固定金额" width="110" />
            <el-table-column label="生效区间" min-width="220">
              <template #default="{ row }">{{ dt(row.startAt) }} ~ {{ dt(row.endAt) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="100">
              <template #default="{ row }">
                <el-button text type="danger" size="small" @click="removeRule(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="佣金明细" name="commissions">
          <div class="toolbar">
            <el-select v-model="commissionQuery.status" placeholder="状态" clearable style="width: 140px">
              <el-option label="待结算" value="PENDING" />
              <el-option label="可提现" value="WITHDRAWABLE" />
              <el-option label="已结算" value="SETTLED" />
            </el-select>
            <el-button type="primary" @click="loadCommissions">查询</el-button>
          </div>
          <el-table :data="commissions" stripe border>
            <el-table-column prop="orderNo" label="订单号" width="190" />
            <el-table-column prop="distributorName" label="分销商" width="160" />
            <el-table-column label="佣金" width="110">
              <template #default="{ row }">¥ {{ money(row.amount) }}</template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="110" />
            <el-table-column label="创建时间" width="170">
              <template #default="{ row }">{{ dt(row.createdAt) }}</template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="对账结算" name="settlements">
          <div class="toolbar">
            <el-button type="primary" @click="generateSettlements">生成本月结算单</el-button>
            <span class="muted">将可提现佣金汇总为结算单，佣金状态转为已结算</span>
          </div>
          <el-table :data="settlements" stripe border>
            <el-table-column prop="settlementNo" label="结算单号" width="180" />
            <el-table-column prop="distributorName" label="分销商" width="160" />
            <el-table-column prop="period" label="账期" width="100" />
            <el-table-column label="金额" width="120">
              <template #default="{ row }">¥ {{ money(row.amount) }}</template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="110" />
            <el-table-column label="操作" width="180">
              <template #default="{ row }">
                <el-button v-if="row.status === 'CONFIRMED'" text type="success" size="small" @click="paySettlement(row)">打款</el-button>
                <span v-if="row.status === 'PAID'" class="muted">已打款</span>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="素材中心" name="materials">
          <div class="toolbar">
            <el-button type="primary" @click="openMaterial()">新增素材</el-button>
          </div>
          <div class="material-grid">
            <div v-for="m in materials" :key="m.id" class="material-card">
              <div class="material-type">{{ m.materialType }}</div>
              <div class="material-title">{{ m.title }}</div>
              <div class="material-content">{{ m.content || m.url }}</div>
              <el-button text type="danger" size="small" @click="removeMaterial(m)">删除</el-button>
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane label="等级" name="levels">
          <div class="toolbar">
            <el-button type="primary" @click="openLevel()">新增等级</el-button>
          </div>
          <el-table :data="levels" stripe border>
            <el-table-column prop="levelName" label="等级名称" width="150" />
            <el-table-column prop="discount" label="折扣（%）" width="120" />
            <el-table-column prop="commissionRate" label="佣金比例（%）" width="140" />
            <el-table-column label="状态" width="100">
              <template #default="{ row }"><StatusTag :value="row.status" /></template>
            </el-table-column>
            <el-table-column label="操作" width="100">
              <template #default="{ row }">
                <el-button text type="primary" size="small" @click="openLevel(row)">编辑</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-dialog v-model="levelDialog.visible" title="分销等级" width="460px">
      <el-form :model="levelDialog.form" label-width="110px">
        <el-form-item label="等级名称"><el-input v-model="levelDialog.form.levelName" /></el-form-item>
        <el-form-item label="折扣 %"><el-input-number v-model="levelDialog.form.discount" :min="0" :max="100" :precision="2" /></el-form-item>
        <el-form-item label="佣金比例 %"><el-input-number v-model="levelDialog.form.commissionRate" :min="0" :max="100" :precision="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="levelDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="saveLevel">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="distDialog.visible" :title="distDialog.form.id ? '编辑分销商' : '新增分销商'" width="560px">
      <el-form :model="distDialog.form" label-width="100px">
        <el-form-item label="名称"><el-input v-model="distDialog.form.name" /></el-form-item>
        <el-form-item label="等级">
          <el-select v-model="distDialog.form.levelId" style="width: 100%">
            <el-option v-for="l in levels" :key="l.id" :label="l.levelName" :value="l.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="手机号"><el-input v-model="distDialog.form.phone" /></el-form-item>
        <el-form-item label="授信额度"><el-input-number v-model="distDialog.form.creditLimit" :min="0" :precision="2" /></el-form-item>
        <el-form-item label="结算方式">
          <el-select v-model="distDialog.form.settleType" style="width: 100%">
            <el-option label="月结" value="MONTH" />
            <el-option label="周结" value="WEEK" />
          </el-select>
        </el-form-item>
        <template v-if="!distDialog.form.id">
          <el-form-item label="渠道商账号"><el-input v-model="distDialog.form.account" placeholder="channel" /></el-form-item>
          <el-form-item label="初始密码"><el-input v-model="distDialog.form.password" /></el-form-item>
        </template>
      </el-form>
      <template #footer>
        <el-button @click="distDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="saveDistributor">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="ruleDialog.visible" title="佣金规则" width="520px">
      <el-form :model="ruleDialog.form" label-width="100px">
        <el-form-item label="范围">
          <el-select v-model="ruleDialog.form.scope" style="width: 100%">
            <el-option label="全店" value="STORE" />
            <el-option label="按分类" value="CATEGORY" />
            <el-option label="按商品" value="PRODUCT" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="ruleDialog.form.scope !== 'STORE'" label="目标 ID">
          <el-input-number v-model="ruleDialog.form.targetId" :min="1" />
        </el-form-item>
        <el-form-item label="等级 ID"><el-input-number v-model="ruleDialog.form.levelId" :min="1" placeholder="留空全部" /></el-form-item>
        <el-form-item label="比例 %"><el-input-number v-model="ruleDialog.form.rate" :min="0" :max="100" :precision="2" /></el-form-item>
        <el-form-item label="固定金额"><el-input-number v-model="ruleDialog.form.fixedAmount" :min="0" :precision="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="ruleDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="saveRule">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="materialDialog.visible" title="推广素材" width="520px">
      <el-form :model="materialDialog.form" label-width="100px">
        <el-form-item label="关联 SPU"><el-input-number v-model="materialDialog.form.spuId" :min="1" /></el-form-item>
        <el-form-item label="素材类型">
          <el-select v-model="materialDialog.form.materialType" style="width: 100%">
            <el-option label="主图" value="MAIN" />
            <el-option label="详情" value="DETAIL" />
            <el-option label="短视频" value="VIDEO" />
            <el-option label="文案包" value="COPY" />
          </el-select>
        </el-form-item>
        <el-form-item label="标题"><el-input v-model="materialDialog.form.title" /></el-form-item>
        <el-form-item label="链接"><el-input v-model="materialDialog.form.url" /></el-form-item>
        <el-form-item label="文案"><el-input v-model="materialDialog.form.content" type="textarea" :rows="3" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="materialDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="saveMaterial">保存</el-button>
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
import { distributionApi } from '../../api'
import { dt, money } from '../../utils/format'

const tab = ref('distributors')
const levels = ref<any[]>([])
const distributors = ref<any[]>([])
const rules = ref<any[]>([])
const commissions = ref<any[]>([])
const settlements = ref<any[]>([])
const materials = ref<any[]>([])
const summary = ref<any>({})
const distQuery = reactive({ keyword: '' })
const commissionQuery = reactive({ status: '' })
const levelDialog = reactive({ visible: false, form: {} as any })
const distDialog = reactive({ visible: false, form: {} as any })
const ruleDialog = reactive({ visible: false, form: {} as any })
const materialDialog = reactive({ visible: false, form: {} as any })

async function loadAll() {
  levels.value = await distributionApi.levels() as any[]
  rules.value = await distributionApi.rules() as any[]
  materials.value = await distributionApi.materials() as any[]
  summary.value = await distributionApi.commissionSummary() as any
  await Promise.all([loadDistributors(), loadCommissions(), loadSettlements()])
}

async function loadDistributors() {
  const data: any = await distributionApi.distributors({ page: 1, size: 100, keyword: distQuery.keyword || undefined })
  distributors.value = data.list
}

async function loadCommissions() {
  const data: any = await distributionApi.commissions({ page: 1, size: 100, status: commissionQuery.status || undefined })
  commissions.value = data.list
}

async function loadSettlements() {
  const data: any = await distributionApi.settlements({ page: 1, size: 100 })
  settlements.value = data.list
}

function openLevel(row?: any) {
  levelDialog.form = row ? { ...row } : { levelName: '', discount: 95, commissionRate: 8, status: 'active' }
  levelDialog.visible = true
}

async function saveLevel() {
  await distributionApi.saveLevel(levelDialog.form)
  ElMessage.success('已保存')
  levelDialog.visible = false
  loadAll()
}

function openDistributor(row?: any) {
  distDialog.form = row ? { ...row } : {
    name: '', levelId: levels.value[0]?.id, phone: '', creditLimit: 10000, settleType: 'MONTH',
    account: '', password: '123456', status: 'active'
  }
  distDialog.visible = true
}

async function saveDistributor() {
  await distributionApi.saveDistributor(distDialog.form)
  ElMessage.success('已保存；渠道商账号可用于小程序登录')
  distDialog.visible = false
  loadAll()
}

function openRule() {
  ruleDialog.form = { scope: 'STORE', targetId: null, levelId: null, rate: 8, fixedAmount: 0 }
  ruleDialog.visible = true
}

async function saveRule() {
  await distributionApi.saveRule(ruleDialog.form)
  ElMessage.success('规则已保存')
  ruleDialog.visible = false
  rules.value = await distributionApi.rules() as any[]
}

async function removeRule(row: any) {
  await ElMessageBox.confirm('确认删除该佣金规则？', '删除确认', { type: 'warning' })
  await distributionApi.deleteRule(row.id)
  rules.value = await distributionApi.rules() as any[]
}

async function generateSettlements() {
  const count = await distributionApi.generateSettlements()
  ElMessage.success(`已生成 ${count} 张结算单`)
  loadAll()
}

async function paySettlement(row: any) {
  await ElMessageBox.confirm(`确认向「${row.distributorName}」打款 ¥${money(row.amount)}？`, '结算打款', { type: 'warning' })
  await distributionApi.paySettlement(row.id)
  ElMessage.success('已标记打款')
  loadSettlements()
}

function openMaterial() {
  materialDialog.form = { spuId: null, materialType: 'COPY', title: '', url: '', content: '', status: 'active' }
  materialDialog.visible = true
}

async function saveMaterial() {
  await distributionApi.saveMaterial(materialDialog.form)
  ElMessage.success('素材已保存')
  materialDialog.visible = false
  materials.value = await distributionApi.materials() as any[]
}

async function removeMaterial(row: any) {
  await distributionApi.deleteMaterial(row.id)
  materials.value = await distributionApi.materials() as any[]
}

onMounted(loadAll)
</script>

<style scoped>
.material-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 12px; }
.material-card { border: 1px solid var(--line); border-radius: 6px; padding: 14px; display: flex; flex-direction: column; gap: 6px; }
.material-type { font-size: 11px; color: var(--brand); background: var(--brand-soft); padding: 2px 6px; border-radius: 4px; width: fit-content; }
.material-title { font-weight: 600; font-size: 13px; }
.material-content { color: var(--muted); font-size: 12px; line-height: 1.6; overflow: hidden; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; }
</style>
