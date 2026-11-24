﻿﻿﻿<template>
  <div class="page">
    <PageHeader title="公众号账号" sub="公众号 + 4 个小程序凭证唯一入口；AppSecret/Token/AESKey 加密存储、掩码显示、留空不改">
      <template #actions>
        <el-button @click="load"><el-icon><Refresh /></el-icon>刷新</el-button>
        <el-button type="primary" @click="open()">新增账号</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <el-table :data="accounts" stripe border>
        <el-table-column prop="name" label="名称" min-width="170" />
        <el-table-column prop="appId" label="AppID" width="190" />
        <el-table-column label="类型" width="110">
          <template #default="{ row }">{{ row.accountType === 'MP' ? '公众号' : '小程序' }}</template>
        </el-table-column>
        <el-table-column prop="serverUrl" label="服务器地址" min-width="280" show-overflow-tooltip />
        <el-table-column label="接号检查" width="110">
          <template #default="{ row }">
            <el-tag :type="row.checkedFlag === 'NOT_OCCUPIED' ? 'success' : row.checkedFlag === 'OCCUPIED' ? 'danger' : 'warning'" size="small">
              {{ row.checkedFlag === 'NOT_OCCUPIED' ? '未被占用' : row.checkedFlag === 'OCCUPIED' ? '已被接管' : '待确认' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="接口配额" width="150">
          <template #default="{ row }">{{ row.quotaUsed }} / {{ row.quotaLimit }}</template>
        </el-table-column>
        <el-table-column label="操作" width="280" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="check(row)">接号检查</el-button>
            <el-button text type="primary" size="small" @click="open(row)">编辑</el-button>
            <el-button text size="small" @click="clearQuota(row)">清空配额</el-button>
            <el-button text type="danger" size="small" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <div class="card hint-banner">
      同一 AppID 的回调 URL、Token、AESKey、IP 白名单、access_token 配额、菜单与素材/模板库均为账号级共享，禁止双系统并行。
      接号四步：停旧回调 → 改 URL → 校验 Token → 重新发布菜单；前后各做粉丝与菜单快照。
    </div>

    <el-dialog v-model="dialog.visible" :title="dialog.form.id ? '编辑账号' : '新增账号'" width="680px">
      <el-form :model="dialog.form" label-width="130px">
        <el-form-item label="类型">
          <el-radio-group v-model="dialog.form.accountType">
            <el-radio-button value="MP">公众号</el-radio-button>
            <el-radio-button value="MINI">小程序</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="名称"><el-input v-model="dialog.form.name" /></el-form-item>
        <el-form-item label="AppID"><el-input v-model="dialog.form.appId" :disabled="!!dialog.form.id" /></el-form-item>
        <el-form-item label="AppSecret"><el-input v-model="dialog.form.appSecret" placeholder="留空不修改" show-password /></el-form-item>
        <template v-if="dialog.form.accountType === 'MP'">
          <el-form-item label="服务器地址">
            <el-input :model-value="dialog.form.serverUrl" readonly />
            <div class="form-tip">保存时按 AppID 自动生成 {host}/admin-api/mp/open/{appId}</div>
          </el-form-item>
          <el-form-item label="Token"><el-input v-model="dialog.form.token" placeholder="留空不修改" /></el-form-item>
          <el-form-item label="EncodingAESKey"><el-input v-model="dialog.form.aesKey" placeholder="留空不修改" /></el-form-item>
          <el-form-item label="网页授权域名"><el-input v-model="dialog.form.webAuthDomain" /></el-form-item>
          <el-form-item label="JS 安全域名"><el-input v-model="dialog.form.jsDomain" /></el-form-item>
        </template>
        <template v-else>
          <el-form-item label="request 域名"><el-input v-model="dialog.form.requestDomain" /></el-form-item>
          <el-form-item label="upload 域名"><el-input v-model="dialog.form.uploadDomain" /></el-form-item>
          <el-form-item label="download 域名"><el-input v-model="dialog.form.downloadDomain" /></el-form-item>
        </template>
        <el-form-item label="接号结论">
          <el-select v-model="dialog.form.checkedFlag" style="width: 100%">
            <el-option label="待确认" value="PENDING" />
            <el-option label="未被占用" value="NOT_OCCUPIED" />
            <el-option label="已被接管" value="OCCUPIED" />
          </el-select>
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
import { mpApi } from '../../../api'

const accounts = ref<any[]>([])
const dialog = reactive({ visible: false, form: {} as any })

async function load() {
  accounts.value = await mpApi.accounts() as any[]
}

function open(row?: any) {
  dialog.form = row ? { ...row, appSecret: '', token: '', aesKey: '' } : {
    accountType: 'MP', name: '', appId: '', appSecret: '', serverUrl: '',
    token: '', aesKey: '', webAuthDomain: '', jsDomain: '',
    requestDomain: '', uploadDomain: '', downloadDomain: '', checkedFlag: 'PENDING'
  }
  dialog.visible = true
}

async function save() {
  await mpApi.saveAccount(dialog.form)
  ElMessage.success('已保存；密钥字段留空表示不修改')
  dialog.visible = false
  load()
}

async function check(row: any) {
  const result: any = await mpApi.checkAccount(row.id)
  ElMessageBox.alert(result.message, '接号检查结论：' + result.checkedFlag)
  load()
}

async function clearQuota(row: any) {
  await ElMessageBox.confirm('清空 API 配额使用量？', '确认', { type: 'warning' })
  await mpApi.clearQuota(row.id)
  ElMessage.success('已清空')
  load()
}

async function remove(row: any) {
  await ElMessageBox.confirm(`确认删除账号「${row.name}」？`, '删除确认', { type: 'warning' })
  await mpApi.deleteAccount(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

