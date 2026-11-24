<template>
  <div class="login-page">
    <div class="visual">
      <div class="visual-inner">
        <div class="logo-row">
          <div class="logo"><img :src="assetBase + 'brand-mark-white.png'" alt="孔雀鸟" /></div>
          <span>孔雀鸟 · 袜业品牌 SaaS</span>
        </div>
        <h1>从袜机车间到 10 端生意，<br />一套系统管到底。</h1>
        <p class="lead">
          多租户隔离 · SKU 矩阵 · 三渠道可售量 · 公众号运营 · 标识合规校验。<br />
          品牌零售、批发大货、一件代发，共享一套实物库存。
        </p>
        <div class="stats">
          <div><strong>128</strong><span>袜机 / 示例工厂</span></div>
          <div><strong>76</strong><span>演示 SKU</span></div>
          <div><strong>10</strong><span>业务端</span></div>
        </div>
        <div class="compliance">
          已内置 GB 5296.4 标识要素校验、GB 18401 安全类别、GB 31701 婴童袜规则
        </div>
      </div>
    </div>
    <div class="form-side">
      <div class="form-card">
        <h2>登录控制台</h2>
        <p class="sub">平台运营端与租户后台物理分离，权限互不越界。</p>
        <el-tabs v-model="mode" class="mode-tabs" @tab-change="onModeChange">
          <el-tab-pane label="租户后台" name="TENANT" />
          <el-tab-pane label="平台运营端" name="PLATFORM" />
        </el-tabs>
        <el-form :model="form" label-position="top" @submit.prevent="submit">
          <el-form-item v-if="mode === 'TENANT'" label="租户编码">
            <el-input v-model="form.tenantCode" placeholder="demo" size="large">
              <template #prefix><el-icon><OfficeBuilding /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item label="账号">
            <el-input v-model="form.account" placeholder="admin" size="large" autocomplete="username">
              <template #prefix><el-icon><User /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item label="密码">
            <el-input v-model="form.password" type="password" show-password placeholder="admin123" size="large"
                      autocomplete="current-password" @keyup.enter="submit">
              <template #prefix><el-icon><Lock /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-button type="primary" size="large" class="login-btn" :loading="loading" @click="submit">
            登录{{ mode === 'PLATFORM' ? '平台运营端' : '租户后台' }}
          </el-button>
        </el-form>
        <div class="demo-hint">
          <div>演示账号</div>
          <div v-if="mode === 'TENANT'">租户 <b>demo</b> · 管理员 <b>admin / admin123</b></div>
          <div v-else>平台超管 <b>admin / admin123</b></div>
          <div class="muted">员工账号：product / 123456（商品专员），channel / 123456（渠道商），supplier / 123456（供应商）</div>
        </div>
        <div class="foot">登录即代表同意《平台服务协议》与《隐私政策》</div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const auth = useAuthStore()
const assetBase = import.meta.env.BASE_URL
const mode = ref<'TENANT' | 'PLATFORM'>('TENANT')
const loading = ref(false)
const form = reactive({
  tenantCode: 'demo',
  account: 'admin',
  password: 'admin123'
})

function onModeChange() {
  form.account = 'admin'
  form.password = 'admin123'
}

async function submit() {
  if (!form.account || !form.password) {
    ElMessage.warning('请输入账号与密码')
    return
  }
  loading.value = true
  try {
    const data = await auth.login({
      account: form.account,
      password: form.password,
      userType: mode.value,
      tenantCode: mode.value === 'TENANT' ? form.tenantCode : undefined
    })
    ElMessage.success(`欢迎回来，${data.nickname || data.username}`)
    router.push(mode.value === 'PLATFORM' ? '/platform/dashboard' : '/tenant/dashboard')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page { min-height: 100vh; display: grid; grid-template-columns: minmax(0, 1.15fr) minmax(420px, .85fr); background: #fff; }
.visual { position: relative; background: radial-gradient(circle at 20% 10%, #0f5f66 0%, #0b2f35 48%, #06181c 100%); color: #fff; display: flex; align-items: center; padding: 64px; overflow: hidden; }
.visual::after { content: ''; position: absolute; width: 520px; height: 520px; border-radius: 50%; right: -180px; bottom: -180px; background: radial-gradient(circle, rgba(20,145,155,.30), transparent 70%); }
.visual-inner { position: relative; z-index: 1; max-width: 620px; }
.logo-row { display: flex; align-items: center; gap: 12px; font-size: 14px; color: #cfe5e4; letter-spacing: .4px; }
.logo { width: 42px; height: 42px; display: grid; place-items: center; }
.logo img { width: 100%; height: 100%; object-fit: contain; }
h1 { font-size: 42px; line-height: 1.25; letter-spacing: -1px; margin: 46px 0 22px; font-weight: 750; }
.lead { color: #a9c8c8; line-height: 1.9; font-size: 15px; }
.stats { display: flex; gap: 42px; margin: 48px 0 30px; }
.stats div { display: flex; flex-direction: column; }
.stats strong { font-size: 30px; font-weight: 750; letter-spacing: -0.5px; }
.stats span { font-size: 12px; color: #7fa3a5; margin-top: 4px; }
.compliance { border-left: 3px solid #c9a227; padding-left: 14px; color: #96b7b8; font-size: 12px; line-height: 1.8; }
.form-side { display: flex; align-items: center; justify-content: center; padding: 40px; background: #fbfcfe; }
.form-card { width: 100%; max-width: 390px; }
h2 { font-size: 26px; margin: 0 0 8px; letter-spacing: -0.4px; }
.sub { color: var(--muted); font-size: 13px; margin: 0 0 22px; line-height: 1.7; }
.mode-tabs { margin-bottom: 10px; }
.login-btn { width: 100%; margin-top: 4px; height: 44px; font-weight: 600; }
.demo-hint { margin-top: 22px; background: #f6f8fc; border: 1px dashed #dbe3f0; border-radius: 6px; padding: 12px 14px; font-size: 12px; line-height: 1.9; color: #5c6a80; }
.demo-hint b { color: var(--ink); }
.foot { margin-top: 24px; color: #a3adbe; font-size: 11px; text-align: center; }
@media (max-width: 980px) {
  .login-page { grid-template-columns: 1fr; }
  .visual { display: none; }
  .form-side { min-height: 100vh; }
}
</style>
