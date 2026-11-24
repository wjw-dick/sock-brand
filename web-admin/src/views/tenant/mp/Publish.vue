﻿﻿﻿<template>
  <div class="page">
    <PageHeader title="图文发表记录" sub="时间 + 状态筛选；标题/时间/状态/失败原因/msg_id；失败可重试，成功不可撤回">
      <template #actions>
        <el-button @click="load"><el-icon><Refresh /></el-icon>刷新</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <div class="toolbar">
        <el-select v-model="query.status" placeholder="状态" clearable style="width: 130px">
          <el-option label="成功" value="SUCCESS" />
          <el-option label="失败" value="FAIL" />
        </el-select>
        <el-date-picker v-model="query.start" type="date" value-format="YYYY-MM-DD" placeholder="开始" style="width: 140px" />
        <el-date-picker v-model="query.end" type="date" value-format="YYYY-MM-DD" placeholder="结束" style="width: 140px" />
        <el-button type="primary" @click="load">查询</el-button>
      </div>
      <el-table :data="rows" stripe border>
        <el-table-column prop="articleTitle" label="标题" min-width="260" />
        <el-table-column prop="msgId" label="msg_id" width="220" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 'SUCCESS' ? 'success' : 'danger'" size="small">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="failReason" label="失败原因" min-width="200" />
        <el-table-column label="发表时间" width="170">
          <template #default="{ row }">{{ dt(row.publishAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="110">
          <template #default="{ row }">
            <el-button v-if="row.status === 'FAIL'" text type="primary" size="small" @click="retry(row)">重试</el-button>
            <span v-else class="muted">不可撤回</span>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
                       layout="total, prev, pager, next" @change="load" />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeader from '../../../components/PageHeader.vue'
import { mpApi } from '../../../api'
import { dt } from '../../../utils/format'

const rows = ref<any[]>([])
const total = ref(0)
const query = reactive({ page: 1, size: 20, status: '', start: '', end: '' })

async function load() {
  const data: any = await mpApi.publishRecords({
    page: query.page, size: query.size, status: query.status || undefined,
    start: query.start || undefined, end: query.end || undefined
  })
  rows.value = data.list
  total.value = data.total
}

async function retry(row: any) {
  await mpApi.retryPublish(row.id)
  ElMessage.success('已重试并标记成功（演示环境模拟）')
  load()
}

onMounted(load)
</script>

<style scoped>
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
</style>

