<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import ProductCard from '../components/ProductCard.vue'
import { mallApi } from '../api'
import { activityRulesText, activityType, day, pic } from '../utils/format'

const route = useRoute()
const router = useRouter()
const loading = ref(true)
const home = ref<any>({})
const activity = ref<any>(null)

const related = computed(() => (home.value?.newProducts || []).slice(0, 4))

const heroImage = computed(
  () =>
    home.value?.banners?.[0]?.imageUrl ||
    pic('warm autumn sock collection campaign, folded wool socks with dried flowers, editorial still life', 'landscape_4_3')
)

const steps = computed(() => {
  const type = activity.value?.type
  if (type === 'GROUP') {
    return ['选择款式与尺码', '邀请好友成团', '成团后工厂直发', '收货后积分到账']
  }
  if (type === 'FULL_GIFT') {
    return ['活动商品加购', '满足满赠门槛', '赠品随单发出', '签收后查看物流']
  }
  return ['领取活动权益', '选择颜色与尺码', '下单享活动价', '48 小时内发出']
})

onMounted(async () => {
  try {
    home.value = await mallApi.home()
    const id = Number(route.params.id)
    activity.value = (home.value?.activities || []).find((a: any) => Number(a.id) === id) || null
    if (!activity.value) {
      activity.value = {
        id,
        name: '品牌限定活动',
        type: 'DISCOUNT',
        rules: '活动权益与小程序、App 同规则同价，具体以订单结算页为准。',
        startAt: null,
        endAt: null
      }
    }
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="page no-tab" style="padding-bottom: 110px">
    <header class="topbar">
      <button class="back" type="button" @click="router.back()">← 返回</button>
      <div class="logo" style="font-size: 17px">活动详情</div>
      <div class="spacer"></div>
    </header>

    <div v-if="loading" style="padding: 20px">
      <div class="skeleton" style="height: 240px"></div>
    </div>

    <template v-else>
      <section style="margin: 12px 20px 0; border-radius: 24px; overflow: hidden; position: relative; height: 250px">
        <img :src="heroImage" alt="活动主图" style="width: 100%; height: 100%; object-fit: cover" />
        <div style="position: absolute; inset: 0; background: linear-gradient(180deg, rgba(24,19,14,0.05), rgba(24,19,14,0.62))"></div>
        <div style="position: absolute; left: 20px; right: 20px; bottom: 20px; color: #fff9f1">
          <span class="tag" style="background: rgba(255, 249, 241, 0.18); color: #fff9f1">{{ activityType(activity.type) }}</span>
          <h1 class="serif" style="margin: 10px 0 6px; font-size: 26px">{{ activity.name }}</h1>
          <div class="small" style="opacity: 0.85">{{ day(activity.startAt) }} — {{ day(activity.endAt) }}</div>
        </div>
      </section>

      <div class="page-inner">
        <div class="card card-pad">
          <div class="section-sub" style="letter-spacing: 2px">ACTIVITY RULES</div>
          <p style="margin: 8px 0 0; font-size: 14px; line-height: 1.9; color: var(--ink-2)">
            {{ activityRulesText(activity.rules) }}
          </p>
        </div>

        <section class="section">
          <div class="section-head">
            <div>
              <h2 class="section-title">参与方式</h2>
              <div class="section-sub">HOW IT WORKS</div>
            </div>
          </div>
          <div class="card card-pad">
            <div v-for="(step, index) in steps" :key="step" style="display: flex; gap: 12px; padding: 9px 0">
              <div
                class="serif"
                style="width: 26px; height: 26px; border-radius: 50%; background: var(--warm-soft); color: #8a5c2e; display: flex; align-items: center; justify-content: center; font-size: 13px; flex: none"
              >
                {{ index + 1 }}
              </div>
              <div style="font-size: 14px; line-height: 26px">{{ step }}</div>
            </div>
          </div>
        </section>

        <section class="section">
          <div class="section-head">
            <div>
              <h2 class="section-title">活动选款</h2>
              <div class="section-sub">EDITOR'S PICK</div>
            </div>
          </div>
          <div class="grid-2">
            <ProductCard v-for="item in related" :key="item.id" :product="item" />
          </div>
        </section>

        <div class="notice" style="margin-top: 22px">
          <span>说明</span>
          <span>促销价均关联原价与生效区间，不虚构原价；抗菌、防臭等卖点以检测报告编号为准。</span>
        </div>
      </div>
    </template>

    <div class="sticky-bar">
      <router-link to="/" class="btn btn-primary">进入商城选款</router-link>
    </div>
  </div>
</template>
