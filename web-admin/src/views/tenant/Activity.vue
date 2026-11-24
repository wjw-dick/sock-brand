<template>
  <div class="page">
    <PageHeader title="营销活动" sub="限时折扣、第二件半价、组合套餐、满赠、拼团；价格与库存校验由后端执行">
      <template #actions>
        <el-button type="primary" @click="openActivity()">新建活动</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <el-table :data="activities" stripe border>
        <el-table-column prop="name" label="活动名称" min-width="200" />
        <el-table-column label="类型" width="130">
          <template #default="{ row }">{{ typeLabel(row.type) }}</template>
        </el-table-column>
        <el-table-column prop="rules" label="规则 JSON" min-width="220" show-overflow-tooltip />
        <el-table-column label="开始" width="170">
          <template #default="{ row }">{{ dt(row.startAt) }}</template>
        </el-table-column>
        <el-table-column label="结束" width="170">
          <template #default="{ row }">{{ dt(row.endAt) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }"><StatusTag :value="row.status" /></template>
        </el-table-column>
        <el-table-column label="操作" width="150">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="openActivity(row)">编辑</el-button>
            <el-button text type="danger" size="small" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialog.visible" :title="dialog.form.id ? '编辑活动' : '新建活动'" width="560px">
      <el-form :model="dialog.form" label-width="100px">
        <el-form-item label="活动名称"><el-input v-model="dialog.form.name" /></el-form-item>
        <el-form-item label="活动类型">
          <el-select v-model="dialog.form.type" style="width: 100%">
            <el-option label="限时折扣" value="DISCOUNT" />
            <el-option label="第二件半价" value="SECOND_HALF" />
            <el-option label="组合套餐" value="BUNDLE" />
            <el-option label="满赠" value="GIFT" />
            <el-option label="拼团" value="GROUP" />
          </el-select>
        </el-form-item>
        <el-form-item label="规则 JSON">
          <JsonEditor v-model="dialog.form.rules" :rows="6" />
        </el-form-item>
        <el-form-item label="开始时间">
          <el-date-picker v-model="dialog.form.startAt" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" />
        </el-form-item>
        <el-form-item label="结束时间">
          <el-date-picker v-model="dialog.form.endAt" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" />
        </el-form-item>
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
import JsonEditor from '../../components/JsonEditor.vue'
import { memberApi } from '../../api'
import { dt } from '../../utils/format'

const activities = ref<any[]>([])
const dialog = reactive({ visible: false, form: {} as any })

function typeLabel(t: string) {
  return { DISCOUNT: '限时折扣', SECOND_HALF: '第二件半价', BUNDLE: '组合套餐', GIFT: '满赠', GROUP: '拼团' }[t] || t
}

async function load() {
  activities.value = await memberApi.activities() as any[]
}

function openActivity(row?: any) {
  dialog.form = row ? { ...row } : {
    name: '', type: 'DISCOUNT', rules: '{"discountRate":0.9,"scope":"ALL"}',
    startAt: new Date().toISOString().slice(0, 19),
    endAt: new Date(Date.now() + 14 * 86400000).toISOString().slice(0, 19), status: 'active'
  }
  dialog.visible = true
}

async function save() {
  await memberApi.saveActivity(dialog.form)
  ElMessage.success('已保存')
  dialog.visible = false
  load()
}

async function remove(row: any) {
  await ElMessageBox.confirm(`确认删除活动「${row.name}」？`, '删除确认', { type: 'warning' })
  await memberApi.deleteActivity(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>
