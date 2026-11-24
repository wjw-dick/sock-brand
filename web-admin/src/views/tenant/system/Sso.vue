﻿﻿﻿<template>
  <div class="page">
    <PageHeader title="SSO 配置" sub="CAS / OAuth2 / OIDC / SAML2；Service 必须 https 且与站点一致，故障自动降级账号密码">
      <template #actions>
        <el-button @click="test">测试配置</el-button>
        <el-button type="primary" @click="save">保存并重载</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <el-form :model="form" label-width="150px" style="max-width: 760px">
        <el-form-item label="启用 SSO"><el-switch v-model="enabled" /></el-form-item>
        <el-form-item label="协议">
          <el-radio-group v-model="form.protocol">
            <el-radio-button value="CAS">CAS</el-radio-button>
            <el-radio-button value="OAUTH2">OAuth2</el-radio-button>
            <el-radio-button value="OIDC">OIDC</el-radio-button>
            <el-radio-button value="SAML2">SAML2</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="IdP 根地址"><el-input v-model="form.rootUrl" placeholder="https://sso.example.com" /></el-form-item>
        <el-form-item label="Service 回调"><el-input v-model="form.serviceUrl" placeholder="https://demo.sockbrand.com/api/v1/auth/sso/callback" /></el-form-item>
        <el-form-item label="Client ID"><el-input v-model="form.clientId" /></el-form-item>
        <el-form-item label="Client Secret"><el-input v-model="form.clientSecret" placeholder="留空不修改" show-password /></el-form-item>
        <el-form-item label="账号映射">
          <el-input v-model="form.accountMapping" type="textarea" :rows="4" placeholder="sso_username=sys_user.username" />
          <div class="form-tip">映射未命中时拒绝登录；SSO 只负责认证，权限仍走 RBAC。</div>
        </el-form-item>
      </el-form>
    </div>

    <div class="card hint-banner">
      Service 回调必须为 https 且域名与站点根地址一致。IdP 故障时自动降级为账号密码登录，不影响租户管理员进入后台。
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeader from '../../../components/PageHeader.vue'
import { systemApi } from '../../../api'

const form = reactive<any>({ protocol: 'OIDC', rootUrl: '', serviceUrl: '', clientId: '', clientSecret: '', accountMapping: '' })
const enabled = ref(false)

async function load() {
  const data: any = await systemApi.ssoConfig()
  Object.assign(form, data)
  enabled.value = data.enabled === 1
}

async function save() {
  await systemApi.saveSso({ ...form, enabled: enabled.value })
  ElMessage.success('SSO 配置已保存并重载')
  load()
}

async function test() {
  const result: any = await systemApi.testSso()
  ElMessage[result.ok ? 'success' : 'warning'](result.message)
}

onMounted(load)
</script>

