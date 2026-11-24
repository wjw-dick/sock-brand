<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { orderApi } from '../api'
import { dateTime, money, orderStatus, pic } from '../utils/format'
import { toast } from '../utils/toast'

const route = useRoute()
const router = useRouter()
const loading = ref(true)
const paying = ref(false)
const order = ref<any>(null)

const orderId = computed(() => {
  const raw = route.query.orderId || route.query.id || route.query.out_trade_no
  if (!raw) {
    return ''
  }
  return String(Array.isArray(raw) ? raw[0] : raw)
})
const paid = computed(() => order.value?.payStatus === 'PAID')
const amount = computed(() => order.value?.payableAmount ?? order.value?.paidAmount ?? 0)

async function load() {
  if (!orderId.value) {
    loading.value = false
    return
  }
  try {
    order.value = await orderApi.detail(String(orderId.value))
  } finally {
    loading.value = false
  }
}

onMounted(load)

async function pay() {
  if (!orderId.value) {
    return
  }
  paying.value = true
  try {
    await orderApi.pay(orderId.value)
    toast('支付成功', 'success')
    await load()
  } finally {
    paying.value = false
  }
}

function backToOrder() {
  router.replace('/mine?panel=orders')
}
</script>

<template>
  <div class="page no-tab" style="padding-bottom: 40px">
    <header class="topbar">
      <router-link to="/" class="back">← 首页</router-link>
      <div class="logo" style="font-size: 17px">支付结果</div>
      <div class="spacer"></div>
    </header>

    <div v-if="loading" style="padding: 20px">
      <div class="skeleton" style="height: 220px"></div>
    </div>

    <template v-else>
      <section class="page-inner" style="text-align: center; padding-top: 34px">
        <div
          style="width: 74px; height: 74px; margin: 0 auto 16px; border-radius: 50%; display: flex; align-items: center; justify-content: center"
          :style="{ background: paid ? '#e8f1ea' : 'var(--warm-soft)' }"
        >
          <svg v-if="paid" viewBox="0 0 24 24" width="34" height="34" fill="none" stroke="#3e7a5c" stroke-width="1.8" stroke-linecap="round">
            <path d="M5 12.5 10 17l9-9" />
          </svg>
          <svg v-else viewBox="0 0 24 24" width="34" height="34" fill="none" stroke="#8a5c2e" stroke-width="1.6" stroke-linecap="round">
            <circle cx="12" cy="12" r="8.5" />
            <path d="M12 8v4.5l3 1.8" />
          </svg>
        </div>

        <h1 class="serif" style="font-size: 26px; margin: 0 0 6px">
          {{ !orderId ? '未找到订单' : paid ? '支付成功' : '等待支付' }}
        </h1>
        <p class="small muted" style="margin: 0 0 20px">
          {{ !orderId ? '请从订单详情或支付回跳链接重新进入。' : paid ? '我们已收到款项，工厂将尽快拣货发出。' : '演示环境可点击下方按钮模拟微信支付。' }}
        </p>

        <div v-if="order" class="price" style="font-size: 38px; margin-bottom: 22px">
          <span class="unit">¥</span>{{ money(amount) }}
        </div>

        <div v-if="order" class="card" style="text-align: left">
          <div class="list-row">
            <span class="small muted" style="width: 78px">订单编号</span>
            <span style="flex: 1; font-size: 13px; text-align: right">{{ order.orderNo }}</span>
          </div>
          <div class="list-row">
            <span class="small muted" style="width: 78px">订单状态</span>
            <span style="flex: 1; font-size: 13px; text-align: right">{{ orderStatus(order.status) }}</span>
          </div>
          <div class="list-row">
            <span class="small muted" style="width: 78px">下单时间</span>
            <span style="flex: 1; font-size: 13px; text-align: right">{{ dateTime(order.createdAt) }}</span>
          </div>
          <div class="list-row" v-if="order.receiverName">
            <span class="small muted" style="width: 78px">收货信息</span>
            <span style="flex: 1; font-size: 13px; text-align: right">
              {{ order.receiverName }} {{ order.receiverPhone }}<br />
              <span class="muted small">{{ order.receiverAddress }}</span>
            </span>
          </div>
        </div>

        <div v-if="order?.items?.length" class="card" style="margin-top: 12px; text-align: left">
          <div v-for="item in order.items" :key="item.id" class="list-row">
            <img
              :src="item.imageUrl || pic('folded cotton socks product photo, warm neutral background')"
              alt="商品"
              style="width: 52px; height: 62px; object-fit: cover; border-radius: 8px"
            />
            <div style="flex: 1; min-width: 0">
              <div style="font-size: 13px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap">{{ item.spuName }}</div>
              <div class="small muted">{{ item.colorName }} · {{ item.sizeName }} × {{ item.qty }}</div>
            </div>
            <div class="small">¥{{ money(item.amount) }}</div>
          </div>
        </div>

        <div style="display: flex; gap: 10px; margin-top: 22px">
          <router-link to="/" class="btn btn-ghost" style="flex: 1">继续逛逛</router-link>
          <button v-if="order && !paid" class="btn btn-blue" type="button" style="flex: 1" :disabled="paying" @click="pay">
            {{ paying ? '支付中…' : '模拟微信支付' }}
          </button>
          <button v-else class="btn btn-primary" type="button" style="flex: 1" @click="backToOrder">查看订单</button>
        </div>

        <p class="small muted" style="margin-top: 22px; line-height: 1.8">
          微信内支付回跳需在公众号后台配置 JS 安全域名与支付授权目录；当前演示走模拟支付接口。
        </p>
      </section>
    </template>
  </div>
</template>
