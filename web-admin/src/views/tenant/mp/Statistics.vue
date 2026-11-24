﻿﻿﻿<template>
  <div class="page">
    <PageHeader title="公众号数据统计" sub="用户增减 / 累计用户 / 消息概况 / 接口分析，近 7 / 15 / 30 天">
      <template #actions>
        <el-button @click="load"><el-icon><Refresh /></el-icon>刷新</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <div class="toolbar">
        <el-select v-model="appId" placeholder="选择公众号" style="width: 240px" @change="load">
          <el-option v-for="a in accounts" :key="a.appId" :label="a.name + '（' + a.appId + '）'" :value="a.appId" />
        </el-select>
        <el-radio-group v-model="days" @change="load">
          <el-radio-button :value="7">近 7 天</el-radio-button>
          <el-radio-button :value="15">近 15 天</el-radio-button>
          <el-radio-button :value="30">近 30 天</el-radio-button>
        </el-radio-group>
        <div class="grow" />
        <span class="muted">粉丝总数 {{ data.fanTotal || 0 }}</span>
      </div>
    </div>

    <div class="grid grid-2" style="margin-top: 16px">
      <div class="card">
        <div class="card-title">用户增减</div>
        <ChartBox :option="newUsersOption" :height="240" />
      </div>
      <div class="card">
        <div class="card-title">累计用户</div>
        <ChartBox :option="totalUsersOption" :height="240" />
      </div>
      <div class="card">
        <div class="card-title">消息概况</div>
        <ChartBox :option="msgOption" :height="240" />
      </div>
      <div class="card">
        <div class="card-title">接口分析</div>
        <ChartBox :option="apiOption" :height="240" />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import PageHeader from '../../../components/PageHeader.vue'
import ChartBox from '../../../components/ChartBox.vue'
import { mpApi } from '../../../api'

const accounts = ref<any[]>([])
const appId = ref('')
const days = ref(7)
const data = ref<any>({})

const dates = computed(() => data.value.dates || [])

function lineOption(values: number[], color = '#0f6b73') {
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 16, right: 16, top: 20, bottom: 20, containLabel: true },
    xAxis: { type: 'category', data: dates.value.map((d: string) => d.slice(5)) },
    yAxis: { type: 'value', splitLine: { lineStyle: { color: '#eef1f7' } } },
    series: [{ type: 'line', smooth: true, data: values, symbolSize: 6, lineStyle: { color, width: 2.5 }, itemStyle: { color }, areaStyle: { opacity: .08 } }]
  }
}

function barOption(values: number[], color = '#0f6b73') {
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 16, right: 16, top: 20, bottom: 20, containLabel: true },
    xAxis: { type: 'category', data: dates.value.map((d: string) => d.slice(5)) },
    yAxis: { type: 'value', splitLine: { lineStyle: { color: '#eef1f7' } } },
    series: [{ type: 'bar', data: values, itemStyle: { color, borderRadius: [3, 3, 0, 0] }, barMaxWidth: 20 }]
  }
}

const newUsersOption = computed(() => barOption(data.value.newUsers || [], '#12a150'))
const totalUsersOption = computed(() => lineOption(data.value.totalUsers || [], '#0f6b73'))
const msgOption = computed(() => barOption(data.value.msgCounts || [], '#d97706'))
const apiOption = computed(() => lineOption(data.value.apiCounts || [], '#7c3aed'))

async function load() {
  data.value = await mpApi.statistics({ appId: appId.value || undefined, days: days.value }) as any
}

onMounted(async () => {
  accounts.value = await mpApi.accounts() as any[]
  const mp = accounts.value.find((a: any) => a.accountType === 'MP')
  appId.value = mp?.appId || accounts.value[0]?.appId || ''
  load()
})
</script>

