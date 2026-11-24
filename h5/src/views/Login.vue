<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { authApi } from '../api'
import { TOKEN_KEY } from '../api/http'
import { pic } from '../utils/format'
import { toast } from '../utils/toast'

const route = useRoute()
const router = useRouter()
const assetBase = import.meta.env.BASE_URL
const loading = ref(false)
const form = reactive({ phone: '13800138000', code: '123456' })

async function login() {
  if (!form.phone) {
    toast('请输入手机号')
    return
  }
  loading.value = true
  try {
    const res: any = await authApi.memberLogin({
      tenantCode: 'demo',
      phone: form.phone,
      code: form.code || '123456'
    })
    if (res?.token) {
      localStorage.setItem(TOKEN_KEY, res.token)
    }
    toast('登录成功', 'success')
    const redirect = String(route.query.redirect || '/mine')
    router.replace(redirect.startsWith('/') ? redirect : '/mine')
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="page no-tab" style="padding-bottom: 40px">
    <section style="padding: 26px 20px 0">
      <img class="login-brand" :src="assetBase + 'brand-logo.png'" alt="孔雀鸟" />
      <h1 class="serif" style="font-size: 30px; line-height: 1.35; margin: 26px 0 8px">欢迎回来</h1>
      <p class="small muted" style="margin: 0 0 22px">
        登录后可同步小程序与 App 的订单、积分和优惠券。演示环境验证码固定为 123456。
      </p>
      <div style="border-radius: 22px; overflow: hidden; height: 190px; margin-bottom: 22px">
        <img
          :src="pic('warm cream sock gift packaging with dried flowers, quiet luxury brand still life, soft window light', 'landscape_4_3')"
          alt="孔雀鸟"
          style="width: 100%; height: 100%; object-fit: cover"
        />
      </div>

      <div class="card card-pad">
        <div class="field">
          <label>手机号</label>
          <input v-model="form.phone" inputmode="numeric" maxlength="11" placeholder="请输入手机号" @keyup.enter="login" />
        </div>
        <div class="field">
          <label>验证码</label>
          <input v-model="form.code" inputmode="numeric" maxlength="6" placeholder="123456" @keyup.enter="login" />
        </div>
        <button class="btn btn-primary btn-block" type="button" :disabled="loading" @click="login">
          {{ loading ? '登录中…' : '登录 / 注册' }}
        </button>
        <button class="btn btn-block" type="button" style="margin-top: 8px; color: var(--muted); font-size: 12px" @click="router.back()">
          暂不登录，继续浏览
        </button>
      </div>

      <p class="small muted" style="margin-top: 20px; text-align: center; line-height: 1.8">
        登录即表示同意《会员服务协议》与《隐私政策》。<br />
        手机号仅用于订单与售后联系，存储时加密处理。
      </p>
    </section>
  </div>
</template>
