﻿﻿﻿<template>
  <div class="page">
    <PageHeader title="消息管理" sub="流水与原始报文详情；errCode / errMsg 原样落库，保留期可配">
      <template #actions>
        <el-button @click="load"><el-icon><Refresh /></el-icon>刷新</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <div class="toolbar">
        <el-select v-model="appId" placeholder="账号" clearable style="width: 220px">
          <el-option v-for="a in accounts" :key="a.appId" :label="a.name" :value="a.appId" />
        </el-select>
        <el-input v-model="query.msgType" placeholder="消息类型 / 事件" clearable style="width: 180px" />
        <el-input v-model="query.openId" placeholder="openid" clearable style="width: 200px" />
        <el-button type="primary" @click="load">查询</el-button>
      </div>
      <el-table :data="rows" stripe border size="small">
        <el-table-column prop="appId" label="AppID" width="170" />
        <el-table-column prop="openId" label="openid" width="200" show-overflow-tooltip />
        <el-table-column prop="msgType" label="类型" width="120" />
        <el-table-column label="方向" width="80">
          <template #default="{ row }">{{ row.direction === 'IN' ? '接收' : '发送' }}</template>
        </el-table-column>
        <el-table-column prop="errCode" label="errCode" width="90" />
        <el-table-column prop="errMsg" label="errMsg" width="140" />
        <el-table-column label="时间" width="170">
          <template #default="{ row }">{{ dt(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="90">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="show(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
                       layout="total, prev, pager, next" @change="load" />
      </div>
    </div>

    <el-drawer v-model="detail.visible" title="原始报文" size="620px">
      <div v-if="detail.data">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="AppID">{{ detail.data.appId }}</el-descriptions-item>
          <el-descriptions-item label="类型">{{ detail.data.msgType }}</el-descriptions-item>
          <el-descriptions-item label="openid">{{ detail.data.openId }}</el-descriptions-item>
          <el-descriptions-item label="errCode">{{ detail.data.errCode }}</el-descriptions-item>
        </el-descriptions>
        <div class="section-title">原始内容</div>
        <div class="code-block">{{ detail.data.content }}</div>
        <div v-if="detail.data.errMsg" class="alert-line">errMsg：{{ detail.data.errMsg }}</div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import PageHeader from '../../../components/PageHeader.vue'
import { mpApi } from '../../../api'
import { dt } from '../../../utils/format'

const accounts = ref<any[]>([])
const rows = ref<any[]>([])
const total = ref(0)
const appId = ref('')
const query = reactive({ page: 1, size: 20, msgType: '', openId: '' })
const detail = reactive({ visible: false, data: null as any })

async function load() {
  const data: any = await mpApi.messages({
    page: query.page, size: query.size, appId: appId.value || undefined,
    msgType: query.msgType || undefined, openId: query.openId || undefined
  })
  rows.value = data.list
  total.value = data.total
}

function show(row: any) {
  detail.data = row
  detail.visible = true
}

onMounted(async () => {
  accounts.value = await mpApi.accounts() as any[]
  load()
})
</script>

<style scoped>
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
</style>

