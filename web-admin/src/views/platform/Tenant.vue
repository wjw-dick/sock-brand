<template>
  <div class="page">
    <PageHeader title="租户管理" sub="租户开通向导、生命周期五态、配额与到期预警">
      <template #actions>
        <el-button type="primary" @click="openWizard"><el-icon><Plus /></el-icon>开通租户</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <div class="toolbar">
        <el-input v-model="query.keyword" placeholder="租户编码 / 名称" clearable style="width: 220px" @keyup.enter="load" />
        <el-select v-model="query.status" placeholder="状态" clearable style="width: 130px">
          <el-option label="试用中" value="trial" />
          <el-option label="正常" value="active" />
          <el-option label="欠费" value="overdue" />
          <el-option label="停用" value="suspended" />
          <el-option label="到期" value="expired" />
        </el-select>
        <el-select v-model="query.planId" placeholder="套餐" clearable style="width: 150px">
          <el-option v-for="p in plans" :key="p.id" :label="p.planName" :value="p.id" />
        </el-select>
        <el-checkbox v-model="query.expiring" @change="load">30 天内到期</el-checkbox>
        <el-button type="primary" @click="load">查询</el-button>
        <div class="grow" />
        <span class="muted">共 {{ total }} 个租户</span>
      </div>

      <el-table v-loading="loading" :data="rows" stripe border>
        <el-table-column prop="tenantCode" label="租户编码" width="130" fixed />
        <el-table-column prop="tenantName" label="租户名称" min-width="160" fixed />
        <el-table-column prop="planName" label="套餐" width="100" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }"><StatusTag :value="row.status" /></template>
        </el-table-column>
        <el-table-column label="席位" width="150">
          <template #default="{ row }">
            <el-progress :percentage="percent(row.quota?.seatUsed, row.quota?.seatLimit)"
                         :stroke-width="8" :show-text="false" />
            <span class="muted">{{ row.quota?.seatUsed }} / {{ row.quota?.seatLimit }}</span>
          </template>
        </el-table-column>
        <el-table-column label="SPU" width="150">
          <template #default="{ row }">
            <el-progress :percentage="percent(row.quota?.spuUsed, row.quota?.spuLimit)"
                         :stroke-width="8" :show-text="false" color="#12a150" />
            <span class="muted">{{ row.quota?.spuUsed }} / {{ row.quota?.spuLimit }}</span>
          </template>
        </el-table-column>
        <el-table-column label="存储" width="150">
          <template #default="{ row }">
            <el-progress :percentage="Math.min(100, Math.round(Number(row.quota?.storageUsedMb || 0) / 1024 / (row.quota?.storageLimitGb || 1) * 100))"
                         :stroke-width="8" :show-text="false" color="#d97706" />
            <span class="muted">{{ row.quota?.storageUsedMb || 0 }} MB / {{ row.quota?.storageLimitGb }} GB</span>
          </template>
        </el-table-column>
        <el-table-column label="到期时间" width="165">
          <template #default="{ row }">{{ dt(row.expireAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="showDetail(row)">详情</el-button>
            <el-button text type="primary" size="small" @click="edit(row)">编辑</el-button>
            <el-dropdown trigger="click" @command="(cmd: string) => act(row, cmd)">
              <el-button text size="small">更多<el-icon><ArrowDown /></el-icon></el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item v-if="row.status !== 'suspended'" command="suspend">停用</el-dropdown-item>
                  <el-dropdown-item v-else command="resume">恢复</el-dropdown-item>
                  <el-dropdown-item command="renew">续期 12 个月</el-dropdown-item>
                  <el-dropdown-item command="overdue">标记欠费</el-dropdown-item>
                  <el-dropdown-item divided command="delete">删除并归档</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size"
                       :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next"
                       @change="load" />
      </div>
    </div>

    <!-- 开通向导 -->
    <el-dialog v-model="wizard.visible" title="租户开通向导" width="720px" destroy-on-close>
      <el-steps :active="wizard.step" align-center finish-status="success" style="margin-bottom: 24px">
        <el-step title="基本信息" />
        <el-step title="套餐与配额" />
        <el-step title="初始化与管理员" />
      </el-steps>
      <div v-show="wizard.step === 0">
        <el-form :model="wizard.form" label-width="110px">
          <el-form-item label="租户编码" required>
            <el-input v-model="wizard.form.tenantCode" placeholder="3-30 位小写字母/数字/短横线，如 peacock" />
          </el-form-item>
          <el-form-item label="租户名称" required><el-input v-model="wizard.form.tenantName" /></el-form-item>
          <el-form-item label="所属行业"><el-input v-model="wizard.form.industry" placeholder="纺织服装/袜业" /></el-form-item>
          <el-form-item label="联系人"><el-input v-model="wizard.form.contactName" /></el-form-item>
          <el-form-item label="联系电话"><el-input v-model="wizard.form.contactPhone" /></el-form-item>
        </el-form>
      </div>
      <div v-show="wizard.step === 1">
        <div class="plan-cards">
          <div v-for="p in plans" :key="p.id" class="plan-card" :class="{ selected: wizard.form.planId === p.id }"
               @click="wizard.form.planId = p.id">
            <div class="plan-name">{{ p.planName }}</div>
            <div class="plan-price">¥ {{ money(p.priceMonthly) }}<span>/月</span></div>
            <ul>
              <li>席位 {{ p.seatLimit }}</li>
              <li>SPU {{ p.spuLimit }}</li>
              <li>公众号 {{ p.mpAccountLimit }}</li>
              <li>存储 {{ p.storageQuotaGb }} GB</li>
            </ul>
          </div>
        </div>
        <el-form label-width="110px" style="margin-top: 18px">
          <el-form-item label="试用天数">
            <el-input-number v-model="wizard.form.trialDays" :min="0" :max="365" />
            <span class="form-tip" style="margin-left: 10px">0 表示直接转为正式租户</span>
          </el-form-item>
        </el-form>
        <div class="hint-banner">初始化将创建：默认 11 类业务角色、PC 菜单、小程序 tabBar、H5 与公众号菜单、系统参数、三仓、商品字典与工厂档案。</div>
      </div>
      <div v-show="wizard.step === 2">
        <el-form label-width="110px">
          <el-form-item label="管理员账号"><el-input v-model="wizard.form.adminAccount" /></el-form-item>
          <el-form-item label="管理员密码"><el-input v-model="wizard.form.adminPassword" type="password" show-password /></el-form-item>
          <el-form-item label="备注"><el-input v-model="wizard.form.remark" type="textarea" :rows="3" /></el-form-item>
        </el-form>
      </div>
      <template #footer>
        <el-button @click="wizard.visible = false">取消</el-button>
        <el-button v-if="wizard.step > 0" @click="wizard.step--">上一步</el-button>
        <el-button v-if="wizard.step < 2" type="primary" @click="nextStep">下一步</el-button>
        <el-button v-else type="primary" :loading="wizard.loading" @click="submitWizard">开通并初始化</el-button>
      </template>
    </el-dialog>

    <!-- 编辑 -->
    <el-dialog v-model="editDialog.visible" title="编辑租户" width="560px">
      <el-form :model="editDialog.form" label-width="110px">
        <el-form-item label="租户名称"><el-input v-model="editDialog.form.tenantName" /></el-form-item>
        <el-form-item label="联系人"><el-input v-model="editDialog.form.contactName" /></el-form-item>
        <el-form-item label="联系电话"><el-input v-model="editDialog.form.contactPhone" /></el-form-item>
        <el-form-item label="席位上限"><el-input-number v-model="editDialog.form.seatLimit" :min="1" /></el-form-item>
        <el-form-item label="SPU 上限"><el-input-number v-model="editDialog.form.spuLimit" :min="1" /></el-form-item>
        <el-form-item label="公众号上限"><el-input-number v-model="editDialog.form.mpAccountLimit" :min="1" /></el-form-item>
        <el-form-item label="存储上限 GB"><el-input-number v-model="editDialog.form.storageQuotaGb" :min="1" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="editDialog.form.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="submitEdit">保存</el-button>
      </template>
    </el-dialog>

    <!-- 详情 -->
    <el-drawer v-model="detail.visible" title="租户详情" size="560px">
      <div v-if="detail.data">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="租户编码">{{ detail.data.tenantCode }}</el-descriptions-item>
          <el-descriptions-item label="租户名称">{{ detail.data.tenantName }}</el-descriptions-item>
          <el-descriptions-item label="套餐">{{ detail.data.planName }}</el-descriptions-item>
          <el-descriptions-item label="状态"><StatusTag :value="detail.data.status" /></el-descriptions-item>
          <el-descriptions-item label="到期时间">{{ dt(detail.data.expireAt) }}</el-descriptions-item>
          <el-descriptions-item label="联系人">{{ detail.data.contactName }} {{ detail.data.contactPhone }}</el-descriptions-item>
        </el-descriptions>
        <div class="section-title">配额使用</div>
        <div class="quota-grid">
          <div v-for="q in quotaItems" :key="q.label" class="quota-item">
            <span class="muted">{{ q.label }}</span>
            <strong>{{ q.used }} / {{ q.limit }}</strong>
            <el-progress :percentage="percent(q.used, q.limit)" :stroke-width="6" :show-text="false" />
          </div>
        </div>
        <div class="section-title">最近账单</div>
        <el-table :data="detail.data.recentBills || []" size="small">
          <el-table-column prop="period" label="账期" width="90" />
          <el-table-column prop="item" label="计费项" />
          <el-table-column label="金额" width="110">
            <template #default="{ row }">¥ {{ money(row.amount) }}</template>
          </el-table-column>
          <el-table-column label="状态" width="90">
            <template #default="{ row }"><StatusTag :value="row.status" /></template>
          </el-table-column>
        </el-table>
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '../../components/PageHeader.vue'
import StatusTag from '../../components/StatusTag.vue'
import { platformApi } from '../../api'
import { dt, money, num, percent } from '../../utils/format'

const loading = ref(false)
const rows = ref<any[]>([])
const total = ref(0)
const plans = ref<any[]>([])
const query = reactive({ page: 1, size: 20, keyword: '', status: '', planId: null as any, expiring: false })

const wizard = reactive({
  visible: false,
  step: 0,
  loading: false,
  form: {
    tenantCode: '', tenantName: '', industry: '', contactName: '', contactPhone: '',
    planId: null as any, trialDays: 14, adminAccount: 'admin', adminPassword: 'admin123', remark: ''
  }
})

const editDialog = reactive({ visible: false, id: 0, form: {} as any })
const detail = reactive({ visible: false, data: null as any })

const quotaItems = computed(() => {
  const q = detail.value.data?.quota || {}
  return [
    { label: '席位', used: q.seatUsed, limit: q.seatLimit },
    { label: 'SPU', used: q.spuUsed, limit: q.spuLimit },
    { label: '公众号', used: q.mpUsed, limit: q.mpLimit },
    { label: '存储 MB', used: Math.round(q.storageUsedMb || 0), limit: (q.storageLimitGb || 0) * 1024 }
  ]
})

async function load() {
  loading.value = true
  try {
    const data: any = await platformApi.tenants({
      page: query.page, size: query.size, keyword: query.keyword || undefined,
      status: query.status || undefined, planId: query.planId || undefined,
      expiringDays: query.expiring ? 30 : undefined
    })
    rows.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function openWizard() {
  wizard.step = 0
  wizard.visible = true
  wizard.form = {
    tenantCode: '', tenantName: '', industry: '纺织服装/袜业', contactName: '', contactPhone: '',
    planId: plans.value[1]?.id || plans.value[0]?.id, trialDays: 14,
    adminAccount: 'admin', adminPassword: 'admin123', remark: ''
  }
}

function nextStep() {
  if (wizard.step === 0) {
    if (!wizard.form.tenantCode || !wizard.form.tenantName) {
      ElMessage.warning('请填写租户编码与名称')
      return
    }
    if (!/^[a-z0-9-]{3,30}$/.test(wizard.form.tenantCode)) {
      ElMessage.warning('租户编码需为 3-30 位小写字母/数字/短横线')
      return
    }
  }
  if (wizard.step === 1 && !wizard.form.planId) {
    ElMessage.warning('请选择套餐')
    return
  }
  wizard.step++
}

async function submitWizard() {
  wizard.loading = true
  try {
    await platformApi.openTenant(wizard.form)
    ElMessage.success('租户已开通并完成初始化')
    wizard.visible = false
    load()
  } finally {
    wizard.loading = false
  }
}

function edit(row: any) {
  editDialog.id = row.id
  editDialog.form = {
    tenantName: row.tenantName, contactName: row.contactName, contactPhone: row.contactPhone,
    seatLimit: row.seatLimit, spuLimit: row.spuLimit, mpAccountLimit: row.mpAccountLimit,
    storageQuotaGb: row.storageQuotaGb, remark: row.remark
  }
  editDialog.visible = true
}

async function submitEdit() {
  await platformApi.updateTenant(editDialog.id, editDialog.form)
  ElMessage.success('已保存；本次配额调整已写入平台审计')
  editDialog.visible = false
  load()
}

async function showDetail(row: any) {
  detail.data = await platformApi.tenant(row.id)
  detail.visible = true
}

async function act(row: any, cmd: string) {
  if (cmd === 'delete') {
    await ElMessageBox.confirm(
      `删除租户「${row.tenantName}」后，租户将无法登录，业务数据进入归档状态。该操作需二次确认。`,
      '危险操作确认', { type: 'warning', confirmButtonText: '确认删除并归档', confirmButtonClass: 'el-button--danger' }
    )
  }
  if (cmd === 'renew') {
    await ElMessageBox.confirm('确认续期 12 个月？', '续期确认', { type: 'info' })
    await platformApi.tenantAction(row.id, 'renew', 12)
  } else if (cmd === 'delete') {
    await platformApi.tenantAction(row.id, 'delete')
  } else if (['suspend', 'resume', 'overdue'].includes(cmd)) {
    await platformApi.tenantAction(row.id, cmd)
  }
  ElMessage.success('操作成功')
  load()
}

onMounted(async () => {
  plans.value = await platformApi.plans() as any[]
  load()
})
</script>

<style scoped>
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
.plan-cards { display: grid; grid-template-columns: repeat(3, 1fr); gap: 12px; }
.plan-card { border: 1px solid var(--line); border-radius: 8px; padding: 16px; cursor: pointer; transition: .15s; }
.plan-card:hover { border-color: #b8cdf2; }
.plan-card.selected { border-color: var(--brand); background: #f4fbfa; box-shadow: 0 0 0 3px rgba(15,107,115,.08); }
.plan-name { font-weight: 700; }
.plan-price { font-size: 22px; font-weight: 750; margin: 8px 0 10px; color: var(--brand); }
.plan-price span { font-size: 12px; color: var(--muted); font-weight: 400; }
.plan-card ul { padding-left: 16px; color: var(--ink-2); font-size: 12px; line-height: 1.9; margin: 0; }
.quota-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 14px; }
.quota-item { border: 1px solid var(--line); border-radius: 6px; padding: 12px; display: flex; flex-direction: column; gap: 6px; }
</style>
