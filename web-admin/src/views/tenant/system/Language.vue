﻿﻿﻿<template>
  <div class="page">
    <PageHeader title="多语言" sub="默认简体中文 + English；商品名、详情、文章按语言独立录入，未填有红点">
      <template #actions>
        <el-button type="primary" @click="open()">新增语言</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <el-table :data="rows" stripe border>
        <el-table-column prop="langCode" label="语言编码" width="150" />
        <el-table-column prop="langName" label="语言名称" min-width="180" />
        <el-table-column label="默认" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.isDefault === 1" type="success" size="small">默认</el-tag>
            <span v-else class="muted">-</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">{{ row.enabled === 1 ? '启用' : '停用' }}</template>
        </el-table-column>
        <el-table-column prop="sort" label="排序" width="80" />
        <el-table-column label="操作" width="160">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="open(row)">编辑</el-button>
            <el-button text type="danger" size="small" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialog.visible" title="语言" width="460px">
      <el-form :model="dialog.form" label-width="90px">
        <el-form-item label="语言编码"><el-input v-model="dialog.form.langCode" placeholder="en / ja / ko" /></el-form-item>
        <el-form-item label="语言名称"><el-input v-model="dialog.form.langName" /></el-form-item>
        <el-form-item label="启用"><el-switch v-model="dialog.form.enabled" :active-value="1" :inactive-value="0" /></el-form-item>
        <el-form-item label="设为默认"><el-switch v-model="dialog.form.isDefault" :active-value="1" :inactive-value="0" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="dialog.form.sort" :min="0" /></el-form-item>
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
import PageHeader from '../../../components/PageHeader.vue'
import { systemApi } from '../../../api'

const rows = ref<any[]>([])
const dialog = reactive({ visible: false, form: {} as any })

async function load() {
  rows.value = await systemApi.languages() as any[]
}

function open(row?: any) {
  dialog.form = row ? { ...row } : { langCode: '', langName: '', enabled: 1, isDefault: 0, sort: 10 }
  dialog.visible = true
}

async function save() {
  await systemApi.saveLanguage(dialog.form)
  ElMessage.success('已保存')
  dialog.visible = false
  load()
}

async function remove(row: any) {
  await ElMessageBox.confirm(`确认删除语言「${row.langName}」？`, '删除确认', { type: 'warning' })
  await systemApi.deleteLanguage(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

