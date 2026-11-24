<template>
  <div class="page">
    <PageHeader title="套餐与配额" sub="套餐 CRUD、六类配额与超限策略；单租户配额调整会写入平台审计">
      <template #actions>
        <el-button type="primary" @click="openCreate"><el-icon><Plus /></el-icon>新增套餐</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <el-table v-loading="loading" :data="rows" stripe border>
        <el-table-column prop="planName" label="套餐名称" width="130" />
        <el-table-column label="月费" width="120">
          <template #default="{ row }">¥ {{ money(row.priceMonthly) }}</template>
        </el-table-column>
        <el-table-column prop="seatLimit" label="席位" width="80" />
        <el-table-column prop="spuLimit" label="SPU" width="90" />
        <el-table-column prop="mpAccountLimit" label="公众号" width="80" />
        <el-table-column prop="storageQuotaGb" label="存储 GB" width="90" />
        <el-table-column prop="smsQuota" label="短信" width="90" />
        <el-table-column prop="apiQuota" label="API 额度" width="110" />
        <el-table-column prop="trialDays" label="试用天数" width="90" />
        <el-table-column prop="remark" label="说明" min-width="180" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }"><StatusTag :value="row.status" /></template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="edit(row)">编辑</el-button>
            <el-button text type="danger" size="small" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialog.visible" :title="dialog.form.id ? '编辑套餐' : '新增套餐'" width="620px">
      <el-form :model="dialog.form" label-width="120px">
        <el-form-item label="套餐名称" required><el-input v-model="dialog.form.planName" /></el-form-item>
        <el-form-item label="月费（元）"><el-input-number v-model="dialog.form.priceMonthly" :min="0" :precision="2" /></el-form-item>
        <div class="grid grid-2">
          <el-form-item label="席位数"><el-input-number v-model="dialog.form.seatLimit" :min="1" /></el-form-item>
          <el-form-item label="SPU 上限"><el-input-number v-model="dialog.form.spuLimit" :min="1" /></el-form-item>
          <el-form-item label="公众号数"><el-input-number v-model="dialog.form.mpAccountLimit" :min="1" /></el-form-item>
          <el-form-item label="存储 GB"><el-input-number v-model="dialog.form.storageQuotaGb" :min="1" /></el-form-item>
          <el-form-item label="短信条数"><el-input-number v-model="dialog.form.smsQuota" :min="0" /></el-form-item>
          <el-form-item label="API 额度"><el-input-number v-model="dialog.form.apiQuota" :min="0" /></el-form-item>
          <el-form-item label="试用天数"><el-input-number v-model="dialog.form.trialDays" :min="0" /></el-form-item>
          <el-form-item label="排序"><el-input-number v-model="dialog.form.sort" :min="0" /></el-form-item>
        </div>
        <el-form-item label="状态">
          <el-radio-group v-model="dialog.form.status">
            <el-radio-button value="active">启用</el-radio-button>
            <el-radio-button value="inactive">停用</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="说明"><el-input v-model="dialog.form.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog.visible = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '../../components/PageHeader.vue'
import StatusTag from '../../components/StatusTag.vue'
import { platformApi } from '../../api'
import { money } from '../../utils/format'

const loading = ref(false)
const rows = ref<any[]>([])
const dialog = reactive({ visible: false, form: {} as any })

async function load() {
  loading.value = true
  try {
    rows.value = await platformApi.plans() as any[]
  } finally {
    loading.value = false
  }
}

function openCreate() {
  dialog.form = {
    planName: '', priceMonthly: 2999, seatLimit: 20, spuLimit: 2000, mpAccountLimit: 5,
    storageQuotaGb: 60, smsQuota: 10000, apiQuota: 500000, trialDays: 14, sort: 10,
    status: 'active', remark: ''
  }
  dialog.visible = true
}

function edit(row: any) {
  dialog.form = { ...row }
  dialog.visible = true
}

async function save() {
  await platformApi.savePlan(dialog.form)
  ElMessage.success('已保存')
  dialog.visible = false
  load()
}

async function remove(row: any) {
  await ElMessageBox.confirm(`确认删除套餐「${row.planName}」？`, '删除确认', { type: 'warning' })
  await platformApi.deletePlan(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>
