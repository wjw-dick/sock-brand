﻿﻿﻿<template>
  <div class="page">
    <PageHeader title="粉丝管理" sub="关注即落库、UnionID 去重、同步、打标签、复制 openid">
      <template #actions>
        <el-button @click="sync" :loading="syncing">同步粉丝</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <div class="toolbar">
        <el-select v-model="appId" placeholder="选择公众号" style="width: 240px" @change="load">
          <el-option v-for="a in accounts" :key="a.appId" :label="a.name" :value="a.appId" />
        </el-select>
        <el-input v-model="query.keyword" placeholder="昵称 / openid" clearable style="width: 220px" />
        <el-button type="primary" @click="load">查询</el-button>
        <div class="grow" />
        <span class="muted">共 {{ total }} 位粉丝</span>
      </div>
      <el-table :data="rows" stripe border>
        <el-table-column label="头像" width="70">
          <template #default="{ row }">
            <el-avatar :src="row.avatar" :size="34">{{ (row.nickname || '粉').slice(0, 1) }}</el-avatar>
          </template>
        </el-table-column>
        <el-table-column prop="nickname" label="昵称" width="140" />
        <el-table-column prop="openId" label="openid" width="220" show-overflow-tooltip />
        <el-table-column prop="unionId" label="UnionID" width="170" show-overflow-tooltip />
        <el-table-column label="性别" width="80">
          <template #default="{ row }">{{ row.gender === 1 ? '男' : row.gender === 2 ? '女' : '-' }}</template>
        </el-table-column>
        <el-table-column prop="region" label="地区" width="120" />
        <el-table-column prop="tags" label="标签 ID" width="110" />
        <el-table-column label="关注时间" width="170">
          <template #default="{ row }">{{ dt(row.subscribeTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="200">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="openTag(row)">打标签</el-button>
            <el-button text size="small" @click="copy(row.openId)">复制 openid</el-button>
            <el-button text size="small" @click="show(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
                       layout="total, prev, pager, next" @change="load" />
      </div>
    </div>

    <el-dialog v-model="tagDialog.visible" title="打标签" width="420px">
      <el-select v-model="tagDialog.tagId" style="width: 100%">
        <el-option v-for="t in tags" :key="t.id" :label="t.name" :value="t.id" />
      </el-select>
      <template #footer>
        <el-button @click="tagDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="saveTag">确认</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detail.visible" title="粉丝详情" size="480px">
      <div v-if="detail.data">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="昵称">{{ detail.data.nickname }}</el-descriptions-item>
          <el-descriptions-item label="openid">{{ detail.data.openId }}</el-descriptions-item>
          <el-descriptions-item label="UnionID">{{ detail.data.unionId }}</el-descriptions-item>
          <el-descriptions-item label="地区">{{ detail.data.region }}</el-descriptions-item>
          <el-descriptions-item label="备注">{{ detail.data.remark }}</el-descriptions-item>
          <el-descriptions-item label="关注时间">{{ dt(detail.data.subscribeTime) }}</el-descriptions-item>
        </el-descriptions>
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeader from '../../../components/PageHeader.vue'
import { mpApi } from '../../../api'
import { dt } from '../../../utils/format'

const accounts = ref<any[]>([])
const appId = ref('')
const rows = ref<any[]>([])
const tags = ref<any[]>([])
const total = ref(0)
const syncing = ref(false)
const query = reactive({ page: 1, size: 20, keyword: '' })
const tagDialog = reactive({ visible: false, fanId: 0, tagId: null as any })
const detail = reactive({ visible: false, data: null as any })

async function load() {
  const data: any = await mpApi.fans({ page: query.page, size: query.size, appId: appId.value, keyword: query.keyword || undefined })
  rows.value = data.list
  total.value = data.total
}

async function sync() {
  syncing.value = true
  try {
    const result: any = await mpApi.syncFans(appId.value)
    ElMessage.success(result.message || `新增 ${result.created} 位粉丝`)
    load()
  } finally {
    syncing.value = false
  }
}

function openTag(row: any) {
  tagDialog.fanId = row.id
  tagDialog.tagId = null
  tagDialog.visible = true
}

async function saveTag() {
  await mpApi.tagFan(tagDialog.fanId, tagDialog.tagId)
  ElMessage.success('已打标签')
  tagDialog.visible = false
  load()
}

function copy(text: string) {
  navigator.clipboard.writeText(text)
  ElMessage.success('已复制')
}

function show(row: any) {
  detail.data = row
  detail.visible = true
}

onMounted(async () => {
  accounts.value = await mpApi.accounts() as any[]
  appId.value = accounts.value.find((a: any) => a.accountType === 'MP')?.appId || accounts.value[0]?.appId || ''
  tags.value = await mpApi.tags(appId.value) as any[]
  load()
})
</script>

<style scoped>
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
</style>

