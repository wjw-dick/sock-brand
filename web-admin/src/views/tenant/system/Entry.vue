﻿﻿﻿<template>
  <div class="page">
    <PageHeader title="多端入口" sub="小程序码、公众号二维码、H5 链接、App 下载、分销招募码">
      <template #actions>
        <el-button type="primary" @click="open()">新增入口</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <el-table :data="rows" stripe border>
        <el-table-column label="二维码 / 图标" width="110">
          <template #default="{ row }">
            <el-image v-if="row.qrUrl" :src="row.qrUrl" fit="cover" style="width: 58px; height: 58px; border-radius: 4px" />
            <div v-else class="muted">-</div>
          </template>
        </el-table-column>
        <el-table-column prop="entryType" label="类型" width="160" />
        <el-table-column prop="name" label="名称" width="180" />
        <el-table-column prop="url" label="链接" min-width="240" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }"><StatusTag :value="row.status" /></template>
        </el-table-column>
        <el-table-column label="过期时间" width="170">
          <template #default="{ row }">{{ dt(row.expireAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="150">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="open(row)">编辑</el-button>
            <el-button text type="danger" size="small" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialog.visible" title="多端入口" width="540px">
      <el-form :model="dialog.form" label-width="100px">
        <el-form-item label="类型">
          <el-select v-model="dialog.form.entryType" style="width: 100%">
            <el-option label="小程序码" value="MINI_CODE" />
            <el-option label="公众号二维码" value="MP_QR" />
            <el-option label="H5 链接" value="H5_LINK" />
            <el-option label="App 下载" value="APP_DOWNLOAD" />
            <el-option label="分销招募码" value="DIST_RECRUIT" />
          </el-select>
        </el-form-item>
        <el-form-item label="名称"><el-input v-model="dialog.form.name" /></el-form-item>
        <el-form-item label="链接"><el-input v-model="dialog.form.url" /></el-form-item>
        <el-form-item label="二维码图片">
          <ImageUploader v-model="dialog.form.qrUrl" biz-type="entry" />
        </el-form-item>
        <el-form-item label="过期时间">
          <el-date-picker v-model="dialog.form.expireAt" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" />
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
import PageHeader from '../../../components/PageHeader.vue'
import StatusTag from '../../../components/StatusTag.vue'
import ImageUploader from '../../../components/ImageUploader.vue'
import { systemApi } from '../../../api'
import { dt } from '../../../utils/format'

const rows = ref<any[]>([])
const dialog = reactive({ visible: false, form: {} as any })

async function load() {
  rows.value = await systemApi.entries() as any[]
}

function open(row?: any) {
  dialog.form = row ? { ...row } : { entryType: 'MINI_CODE', name: '', url: '', qrUrl: '', status: 'active', expireAt: '' }
  dialog.visible = true
}

async function save() {
  await systemApi.saveEntry(dialog.form)
  ElMessage.success('已保存')
  dialog.visible = false
  load()
}

async function remove(row: any) {
  await ElMessageBox.confirm(`确认删除入口「${row.name}」？`, '删除确认', { type: 'warning' })
  await systemApi.deleteEntry(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

