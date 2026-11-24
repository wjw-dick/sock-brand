﻿﻿﻿<template>
  <div class="page">
    <PageHeader title="素材管理" sub="图片 / 语音 / 视频；格式大小校验、视频必须带 thumb、永久/临时、删除不可恢复">
      <template #actions>
        <el-button @click="load"><el-icon><Refresh /></el-icon>刷新</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <div class="toolbar">
        <el-select v-model="appId" placeholder="公众号" style="width: 240px" @change="load">
          <el-option v-for="a in accounts" :key="a.appId" :label="a.name" :value="a.appId" />
        </el-select>
        <el-radio-group v-model="type" @change="load">
          <el-radio-button value="IMAGE">图片</el-radio-button>
          <el-radio-button value="VOICE">语音</el-radio-button>
          <el-radio-button value="VIDEO">视频</el-radio-button>
        </el-radio-group>
        <el-checkbox v-model="permanent">永久素材</el-checkbox>
        <div class="grow" />
        <el-upload :show-file-list="false" :http-request="upload" :accept="accept">
          <el-button type="primary"><el-icon><Upload /></el-icon>上传素材</el-button>
        </el-upload>
      </div>

      <div v-if="type === 'VIDEO'" class="hint-banner" style="margin-bottom: 14px">
        上传视频必须提供封面 thumb；删除素材不可恢复，请确认后操作。
      </div>

      <div class="material-grid">
        <div v-for="m in rows" :key="m.id" class="material-card">
          <el-image v-if="type === 'IMAGE'" :src="m.url" fit="cover" class="material-img" :preview-src-list="[m.url]" preview-teleported />
          <div v-else class="material-file">
            <el-icon><component :is="type === 'VIDEO' ? 'VideoCamera' : 'Microphone'" /></el-icon>
            <span>{{ m.materialType }}</span>
          </div>
          <div class="material-body">
            <div class="material-name">{{ m.name }}</div>
            <div class="material-meta">{{ m.permanent === 1 ? '永久' : '临时' }} · {{ Math.ceil(Number(m.sizeBytes || 0) / 1024) }} KB</div>
            <el-button text type="danger" size="small" @click="remove(m)">删除</el-button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '../../../components/PageHeader.vue'
import { mpApi } from '../../../api'

const accounts = ref<any[]>([])
const appId = ref('')
const type = ref('IMAGE')
const permanent = ref(true)
const rows = ref<any[]>([])
const accept = computed(() => type.value === 'IMAGE' ? 'image/*' : type.value === 'VOICE' ? 'audio/*' : 'video/*')

async function load() {
  rows.value = await mpApi.materials({ appId: appId.value, materialType: type.value }) as any[]
}

async function upload(options: any) {
  if (type.value === 'VIDEO') {
    const { value } = await ElMessageBox.prompt('视频必须提供封面图 URL', '视频封面 thumb')
    if (!value) {
      ElMessage.warning('未提供 thumb，已取消上传')
      return
    }
    await mpApi.uploadMaterial(options.file, appId.value, type.value, permanent.value, value)
  } else {
    await mpApi.uploadMaterial(options.file, appId.value, type.value, permanent.value)
  }
  ElMessage.success('上传成功')
  load()
}

async function remove(row: any) {
  await ElMessageBox.confirm('删除后不可恢复，确认删除该素材？', '删除确认', { type: 'warning' })
  await mpApi.deleteMaterial(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(async () => {
  accounts.value = await mpApi.accounts() as any[]
  appId.value = accounts.value.find((a: any) => a.accountType === 'MP')?.appId || ''
  load()
})
</script>

<style scoped>
.material-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px; }
.material-card { border: 1px solid var(--line); border-radius: 6px; overflow: hidden; }
.material-img { width: 100%; height: 140px; }
.material-file { height: 140px; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 8px; color: var(--brand); background: #f4fbfa; font-size: 13px; }
.material-file .el-icon { font-size: 30px; }
.material-body { padding: 10px; display: flex; flex-direction: column; gap: 4px; }
.material-name { font-size: 13px; font-weight: 600; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.material-meta { color: var(--muted); font-size: 11px; }
@media (max-width: 1100px) { .material-grid { grid-template-columns: repeat(2, 1fr); } }
</style>

