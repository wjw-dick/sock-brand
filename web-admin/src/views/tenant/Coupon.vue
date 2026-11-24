<template>
  <div class="page">
    <PageHeader title="优惠券" sub="满减 / 折扣 / 商品券 / 运费券 / 新人券；发放与核销规则可配">
      <template #actions>
        <el-button @click="load"><el-icon><Refresh /></el-icon>刷新</el-button>
        <el-button type="primary" @click="openTemplate()">新建优惠券</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <el-table :data="templates" stripe border>
        <el-table-column prop="name" label="名称" min-width="170" />
        <el-table-column label="类型" width="110">
          <template #default="{ row }">{{ typeLabel(row.type) }}</template>
        </el-table-column>
        <el-table-column label="门槛" width="110">
          <template #default="{ row }">满 {{ money(row.thresholdAmount) }}</template>
        </el-table-column>
        <el-table-column label="优惠" width="140">
          <template #default="{ row }">
            <span v-if="row.type === 'DISCOUNT'">{{ (Number(row.discountRate) * 10).toFixed(1) }} 折</span>
            <span v-else-if="row.type === 'FREIGHT'">包邮</span>
            <span v-else>减 ¥{{ money(row.discountAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="发放 / 总量" width="130">
          <template #default="{ row }">{{ row.received }} / {{ row.total }}</template>
        </el-table-column>
        <el-table-column label="有效期" min-width="220">
          <template #default="{ row }">{{ dt(row.startAt) }} ~ {{ dt(row.endAt) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }"><StatusTag :value="row.status" /></template>
        </el-table-column>
        <el-table-column label="操作" width="200">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="openTemplate(row)">编辑</el-button>
            <el-button text type="success" size="small" @click="openIssue(row)">发放</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="templateDialog.visible" :title="templateDialog.form.id ? '编辑优惠券' : '新建优惠券'" width="560px">
      <el-form :model="templateDialog.form" label-width="110px">
        <el-form-item label="名称"><el-input v-model="templateDialog.form.name" /></el-form-item>
        <el-form-item label="类型">
          <el-select v-model="templateDialog.form.type" style="width: 100%">
            <el-option label="满减" value="FULL_REDUCTION" />
            <el-option label="折扣" value="DISCOUNT" />
            <el-option label="商品券" value="PRODUCT" />
            <el-option label="运费券" value="FREIGHT" />
            <el-option label="新人券" value="NEWCOMER" />
          </el-select>
        </el-form-item>
        <el-form-item label="使用门槛"><el-input-number v-model="templateDialog.form.thresholdAmount" :min="0" :precision="2" /></el-form-item>
        <el-form-item v-if="templateDialog.form.type === 'DISCOUNT'" label="折扣率">
          <el-input-number v-model="templateDialog.form.discountRate" :min="0.1" :max="1" :step="0.05" :precision="2" />
          <span class="muted" style="margin-left: 8px">0.9 表示 9 折</span>
        </el-form-item>
        <el-form-item v-else label="优惠金额"><el-input-number v-model="templateDialog.form.discountAmount" :min="0" :precision="2" /></el-form-item>
        <el-form-item label="发放总量"><el-input-number v-model="templateDialog.form.total" :min="0" /></el-form-item>
        <el-form-item label="开始时间">
          <el-date-picker v-model="templateDialog.form.startAt" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" />
        </el-form-item>
        <el-form-item label="结束时间">
          <el-date-picker v-model="templateDialog.form.endAt" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="templateDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="saveTemplate">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="issueDialog.visible" title="发放优惠券" width="480px">
      <el-form label-width="100px">
        <el-form-item label="优惠券">{{ issueDialog.name }}</el-form-item>
        <el-form-item label="会员 ID">
          <el-input v-model="issueDialog.memberIds" placeholder="英文逗号分隔；留空发给全部会员" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="issueDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="doIssue">确认发放</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeader from '../../components/PageHeader.vue'
import StatusTag from '../../components/StatusTag.vue'
import { memberApi } from '../../api'
import { dt, money } from '../../utils/format'

const templates = ref<any[]>([])
const templateDialog = reactive({ visible: false, form: {} as any })
const issueDialog = reactive({ visible: false, templateId: 0, name: '', memberIds: '' })

function typeLabel(t: string) {
  return { FULL_REDUCTION: '满减', DISCOUNT: '折扣', PRODUCT: '商品券', FREIGHT: '运费券', NEWCOMER: '新人券' }[t] || t
}

async function load() {
  templates.value = await memberApi.couponTemplates() as any[]
}

function openTemplate(row?: any) {
  templateDialog.form = row ? { ...row } : {
    name: '', type: 'FULL_REDUCTION', thresholdAmount: 59, discountAmount: 10, discountRate: 0.9,
    total: 1000, startAt: new Date().toISOString().slice(0, 19), endAt: new Date(Date.now() + 30 * 86400000).toISOString().slice(0, 19),
    status: 'active'
  }
  templateDialog.visible = true
}

async function saveTemplate() {
  await memberApi.saveCouponTemplate(templateDialog.form)
  ElMessage.success('已保存')
  templateDialog.visible = false
  load()
}

function openIssue(row: any) {
  issueDialog.templateId = row.id
  issueDialog.name = row.name
  issueDialog.memberIds = ''
  issueDialog.visible = true
}

async function doIssue() {
  const memberIds = issueDialog.memberIds.split(',').map((s) => s.trim()).filter(Boolean).map(Number)
  const count = await memberApi.issueCoupons({ templateId: issueDialog.templateId, memberIds })
  ElMessage.success(`已发放 ${count} 张`)
  issueDialog.visible = false
  load()
}

onMounted(load)
</script>
