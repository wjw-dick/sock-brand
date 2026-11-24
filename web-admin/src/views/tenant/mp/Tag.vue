﻿﻿﻿<template>
  <div class="page">
    <PageHeader title="标签管理" sub="新增推微信、同步、删除；名称唯一，上限有提示">
      <template #actions>
        <el-button @click="sync" :loading="syncing">同步微信标签</el-button>
        <el-button type="primary" @click="open()">新增标签</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <div class="toolbar">
        <el-select v-model="appId" placeholder="选择公众号" style="width: 240px" @change="load">
          <el-option v-for="a in accounts" :key="a.appId" :label="a.name" :value="a.appId" />
        </el-select>
      </div>
      <el-table :data="rows" stripe border>
        <el-table-column prop="tagId" label="标签编号" width="140" />
        <el-table-column prop="name" label="标签名称" min-width="200" />
        <el-table-column prop="fanCount" label="粉丝数" width="110" />
        <el-table-column label="创建时间" width="170">
          <template #default="{ row }">{{ dt(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="120">
          <template #default="{ row }">
            <el-button text type="danger" size="small" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialog.visible" title="新增标签" width="420px">
      <el-form label-width="90px">
        <el-form-item label="标签名称"><el-input v-model="dialog.name" /></el-form-item>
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
import { mpApi } from '../../../api'
import { dt } from '../../../utils/format'

const accounts = ref<any[]>([])
const appId = ref('')
const rows = ref<any[]>([])
const syncing = ref(false)
const dialog = reactive({ visible: false, name: '' })

async function load() {
  rows.value = await mpApi.tags(appId.value) as any[]
}

function open() {
  dialog.name = ''
  dialog.visible = true
}

async function save() {
  await mpApi.saveTag({ appId: appId.value, name: dialog.name })
  ElMessage.success('已新增；演示环境模拟推送微信')
  dialog.visible = false
  load()
}

async function sync() {
  syncing.value = true
  try {
    const result: any = await mpApi.syncTags(appId.value)
    ElMessage.success(`同步完成，共 ${result.synced} 个标签`)
    load()
  } finally {
    syncing.value = false
  }
}

async function remove(row: any) {
  await ElMessageBox.confirm(`确认删除标签「${row.name}」？`, '删除确认', { type: 'warning' })
  await mpApi.deleteTag(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(async () => {
  accounts.value = await mpApi.accounts() as any[]
  appId.value = accounts.value.find((a: any) => a.accountType === 'MP')?.appId || accounts.value[0]?.appId || ''
  load()
})
</script>

