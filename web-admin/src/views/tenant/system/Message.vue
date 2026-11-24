﻿﻿﻿<template>
  <div class="page">
    <PageHeader title="消息配置" sub="4 通道卡（公众号模板 / 小程序订阅 / App 推送 / 站内信）+ 短信 6 渠道单选；测试通过再保存">
      <template #actions>
        <el-button @click="load"><el-icon><Refresh /></el-icon>刷新</el-button>
      </template>
    </PageHeader>

    <div class="grid grid-4">
      <div v-for="ch in channelCards" :key="ch.code" class="card channel-card">
        <div class="channel-head">
          <div>
            <div class="channel-name">{{ ch.name }}</div>
            <div class="channel-code mono">{{ ch.code }}</div>
          </div>
          <el-switch v-model="ch.enabled" />
        </div>
        <div class="channel-desc">{{ ch.desc }}</div>
        <el-button size="small" @click="openConfig(ch)">配置</el-button>
      </div>
    </div>

    <div class="card" style="margin-top: 16px">
      <div class="card-title">短信渠道（单选，启用新自动停旧）</div>
      <el-radio-group v-model="smsChannel">
        <el-radio v-for="s in smsChannels" :key="s.code" :value="s.code" border style="margin: 4px">
          {{ s.name }}
        </el-radio>
      </el-radio-group>
      <div class="toolbar" style="margin-top: 12px">
        <el-button @click="openSmsConfig">配置短信渠道</el-button>
        <el-button @click="testSms">发送测试短信</el-button>
        <span class="muted">未启用渠道时验证码只写日志并提示，不阻断主流程。</span>
      </div>
    </div>

    <div class="card">
      <div class="card-title">
        <span>消息模板</span>
        <el-button type="primary" size="small" @click="openTemplate()">新增模板</el-button>
      </div>
      <el-table :data="templates" stripe border size="small">
        <el-table-column prop="node" label="触发节点" width="150" />
        <el-table-column prop="channel" label="通道" width="150" />
        <el-table-column prop="templateId" label="模板 ID" width="200" />
        <el-table-column prop="fieldMapping" label="字段映射" min-width="260" />
        <el-table-column prop="title" label="标题" min-width="160" />
        <el-table-column label="操作" width="120">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="openTemplate(row)">编辑</el-button>
            <el-button text type="danger" size="small" @click="removeTemplate(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="configDialog.visible" :title="'配置 ' + configDialog.name" width="560px">
      <el-form label-width="110px">
        <el-form-item label="启用"><el-switch v-model="configDialog.enabled" /></el-form-item>
        <el-form-item label="配置 JSON">
          <JsonEditor v-model="configDialog.json" :rows="8" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="configDialog.visible = false">取消</el-button>
        <el-button @click="testChannel">测试</el-button>
        <el-button type="primary" @click="saveChannel">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="templateDialog.visible" :title="templateDialog.form.id ? '编辑模板' : '新增模板'" width="600px">
      <el-form :model="templateDialog.form" label-width="100px">
        <el-form-item label="触发节点"><el-input v-model="templateDialog.form.node" placeholder="ORDER_SHIPPED" /></el-form-item>
        <el-form-item label="通道"><el-input v-model="templateDialog.form.channel" placeholder="MP_TEMPLATE" /></el-form-item>
        <el-form-item label="模板 ID"><el-input v-model="templateDialog.form.templateId" /></el-form-item>
        <el-form-item label="字段映射">
          <el-input v-model="templateDialog.form.fieldMapping" placeholder="thing1=xxx,time1=xxx,phrase2=xxx" />
          <div class="form-tip">格式校验：key=value，多个用英文逗号分隔。</div>
        </el-form-item>
        <el-form-item label="标题"><el-input v-model="templateDialog.form.title" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="templateDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="saveTemplate">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeader from '../../../components/PageHeader.vue'
import JsonEditor from '../../../components/JsonEditor.vue'
import { systemApi } from '../../../api'

const configs = ref<any[]>([])
const templates = ref<any[]>([])
const smsChannel = ref('')
const configDialog = reactive({ visible: false, channel: '', name: '', enabled: false, json: '{}' })
const templateDialog = reactive({ visible: false, form: {} as any })

const channelDefs = [
  { code: 'MP_TEMPLATE', name: '公众号模板消息', desc: '服务号模板消息，需在腾讯后台申请模板 ID' },
  { code: 'MINI_SUBSCRIBE', name: '小程序订阅消息', desc: '用户授权后发送订单与物流节点' },
  { code: 'APP_PUSH', name: 'App 推送', desc: '极光 / 个推，支持深链跳转' },
  { code: 'INBOX', name: '站内信', desc: '控制台与小程序的站内消息中心' }
]

const smsDefs = [
  { code: 'SMS_ALIYUN', name: '阿里云' },
  { code: 'SMS_TENCENT', name: '腾讯云' },
  { code: 'SMS_HUAWEI', name: '华为云' },
  { code: 'SMS_JD', name: '京东云' },
  { code: 'SMS_AWS', name: 'Amazon SNS' },
  { code: 'SMS_LOCAL', name: '本地日志' }
]

const channelCards = computed(() => channelDefs.map((d) => {
  const hit = configs.value.find((c) => c.channel === d.code)
  return { ...d, enabled: hit?.enabled === 1, config: hit?.config || {} }
}))

const smsChannels = smsDefs

async function load() {
  configs.value = await systemApi.msgConfigs() as any[]
  templates.value = await systemApi.msgTemplates() as any[]
  const enabledSms = configs.value.find((c) => c.channel?.startsWith('SMS_') && c.enabled === 1)
  smsChannel.value = enabledSms?.channel || 'SMS_LOCAL'
}

function openConfig(ch: any) {
  configDialog.channel = ch.code
  configDialog.name = ch.name
  configDialog.enabled = ch.enabled
  configDialog.json = JSON.stringify(ch.config || {}, null, 2)
  configDialog.visible = true
}

function openSmsConfig() {
  const hit = configs.value.find((c) => c.channel === smsChannel.value)
  configDialog.channel = smsChannel.value
  configDialog.name = smsDefs.find((s) => s.code === smsChannel.value)?.name || smsChannel.value
  configDialog.enabled = hit?.enabled === 1
  configDialog.json = JSON.stringify(hit?.config || {}, null, 2)
  configDialog.visible = true
}

async function saveChannel() {
  let config = {}
  try {
    config = JSON.parse(configDialog.json || '{}')
  } catch {
    ElMessage.error('配置 JSON 格式不正确')
    return
  }
  await systemApi.saveMsgConfig({ channel: configDialog.channel, enabled: configDialog.enabled, config })
  ElMessage.success('已保存')
  configDialog.visible = false
  load()
}

async function testChannel() {
  const result: any = await systemApi.testMsg({ channel: configDialog.channel, target: 'demo-user' })
  ElMessage.success(result.message || '测试消息已提交')
}

async function testSms() {
  const result: any = await systemApi.testMsg({ channel: smsChannel.value, target: '13800138000' })
  ElMessage.success(result.message || '测试短信已提交')
}

function openTemplate(row?: any) {
  templateDialog.form = row ? { ...row } : { node: '', channel: 'MP_TEMPLATE', templateId: '', fieldMapping: '', title: '', status: 'active' }
  templateDialog.visible = true
}

async function saveTemplate() {
  await systemApi.saveMsgTemplate(templateDialog.form)
  ElMessage.success('已保存')
  templateDialog.visible = false
  load()
}

async function removeTemplate(row: any) {
  await systemApi.deleteMsgTemplate(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.channel-card { display: flex; flex-direction: column; gap: 10px; }
.channel-head { display: flex; justify-content: space-between; align-items: flex-start; }
.channel-name { font-weight: 650; }
.channel-code { font-size: 11px; color: var(--muted); }
.channel-desc { color: var(--muted); font-size: 12px; line-height: 1.7; flex: 1; }
</style>

