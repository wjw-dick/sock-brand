﻿﻿﻿<template>
  <div class="page">
    <PageHeader title="对象存储" sub="本地 / AWS S3 / 阿里云 OSS / 腾讯云 COS / MinIO 五驱动可切；连接测试通过才可保存">
      <template #actions>
        <el-button @click="load"><el-icon><Refresh /></el-icon>刷新</el-button>
      </template>
    </PageHeader>

    <div class="driver-cards">
      <div v-for="d in drivers" :key="d.code" class="driver-card" :class="{ selected: driver === d.code }" @click="selectDriver(d.code)">
        <div class="driver-icon"><el-icon><component :is="d.icon" /></el-icon></div>
        <div class="driver-name">{{ d.name }}</div>
        <div class="driver-desc">{{ d.desc }}</div>
      </div>
    </div>

    <div class="card" style="margin-top: 16px">
      <div class="card-title">{{ currentDriver?.name }} 配置</div>
      <el-form :model="form" label-width="140px" style="max-width: 780px">
        <template v-if="driver === 'local'">
          <el-alert type="info" :closable="false" title="本地存储无需额外配置，文件写入服务端 data/storage 目录，路径带 tenants/{tenantId}/ 前缀。" />
        </template>
        <template v-else>
          <el-form-item label="Endpoint"><el-input v-model="form.endpoint" placeholder="https://minio.example.com" /></el-form-item>
          <el-form-item label="Region"><el-input v-model="form.region" placeholder="us-east-1" /></el-form-item>
          <el-form-item label="Bucket"><el-input v-model="form.bucket" /></el-form-item>
          <el-form-item label="AccessKey"><el-input v-model="form.accessKey" placeholder="留空不修改" /></el-form-item>
          <el-form-item label="SecretKey"><el-input v-model="form.secretKey" placeholder="留空不修改" show-password /></el-form-item>
          <el-form-item label="公开访问域名"><el-input v-model="form.publicBase" placeholder="https://cdn.example.com" /></el-form-item>
        </template>
        <el-form-item>
          <el-button @click="test">连接测试</el-button>
          <el-button type="primary" :disabled="!tested" @click="save">保存并应用</el-button>
          <span v-if="tested" class="ok">连接测试通过</span>
        </el-form-item>
      </el-form>
    </div>

    <div class="card">
      <div class="card-title">最近上传文件</div>
      <el-table :data="files" size="small" stripe>
        <el-table-column prop="path" label="存储路径" min-width="260" />
        <el-table-column prop="driver" label="驱动" width="100" />
        <el-table-column prop="contentType" label="类型" width="140" />
        <el-table-column label="大小" width="110">
          <template #default="{ row }">{{ Math.ceil(Number(row.sizeBytes || 0) / 1024) }} KB</template>
        </el-table-column>
        <el-table-column label="操作" width="120">
          <template #default="{ row }">
            <el-button text type="danger" size="small" @click="removeFile(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '../../../components/PageHeader.vue'
import { systemApi } from '../../../api'

const drivers = [
  { code: 'local', name: '本地磁盘', desc: '零依赖，适合单机部署', icon: 'Folder' },
  { code: 'minio', name: 'MinIO', desc: 'S3 兼容，私有化首选', icon: 'Box' },
  { code: 's3', name: 'AWS S3', desc: '海外与全球加速', icon: 'Cloudy' },
  { code: 'oss', name: '阿里云 OSS', desc: '国内 CDN 与图片处理', icon: 'Sunny' },
  { code: 'cos', name: '腾讯云 COS', desc: '微信生态与回源加速', icon: 'Cloudy' }
]

const driver = ref('local')
const form = reactive<any>({})
const tested = ref(false)
const files = ref<any[]>([])
const currentDriver = computed(() => drivers.find((d) => d.code === driver.value))

async function load() {
  const data: any = await systemApi.storageConfig()
  driver.value = data.driver || 'local'
  Object.assign(form, data.config || {})
  tested.value = driver.value === 'local'
  files.value = await systemApi.storageFiles(30) as any[]
}

function selectDriver(code: string) {
  if (driver.value !== code) {
    driver.value = code
    tested.value = code === 'local'
    if (code !== 'local') {
      form.endpoint = ''
      form.bucket = ''
      form.accessKey = ''
      form.secretKey = ''
      form.publicBase = ''
    }
  }
}

async function test() {
  const result: any = await systemApi.testStorage({ driver: driver.value, config: form })
  tested.value = true
  ElMessage.success(result.message || '连接成功')
}

async function save() {
  await ElMessageBox.confirm('切换存储驱动后，历史文件仍按原路径访问；确认保存并实时生效？', '切换确认', { type: 'warning' })
  await systemApi.saveStorage({ driver: driver.value, config: form })
  ElMessage.success('已保存并应用')
  load()
}

async function removeFile(row: any) {
  await systemApi.deleteFile(row.path)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.driver-cards { display: grid; grid-template-columns: repeat(5, 1fr); gap: 12px; }
.driver-card { border: 1px solid var(--line); border-radius: 8px; padding: 16px; cursor: pointer; transition: .15s; background: #fff; }
.driver-card:hover { border-color: #b8cdf2; }
.driver-card.selected { border-color: var(--brand); box-shadow: 0 0 0 3px rgba(15,107,115,.08); background: #f4fbfa; }
.driver-icon { width: 36px; height: 36px; border-radius: 9px; background: var(--brand-soft); color: var(--brand); display: grid; place-items: center; font-size: 18px; margin-bottom: 10px; }
.driver-name { font-weight: 650; }
.driver-desc { color: var(--muted); font-size: 12px; margin-top: 4px; line-height: 1.6; }
.ok { color: var(--success); font-size: 12px; margin-left: 12px; }
@media (max-width: 1100px) { .driver-cards { grid-template-columns: repeat(2, 1fr); } }
</style>

