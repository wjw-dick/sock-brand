<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import TabBar from '../components/TabBar.vue'
import ProductCard from '../components/ProductCard.vue'
import { mallApi, memberApi } from '../api'
import { TOKEN_KEY } from '../api/http'
import { activityRulesText, activityType, day } from '../utils/format'

const route = useRoute()
const loading = ref(true)
const home = ref<any>({})
const keyword = ref('')

const products = computed(() => {
  const list = home.value?.newProducts || []
  const kw = String(route.query.keyword || '')
  if (!kw) {
    return list
  }
  const filtered = list.filter((p: any) => `${p.name}${p.material}${p.craft}${p.scene}`.includes(kw))
  return filtered
})

const activities = computed(() => home.value?.activities || [])

onMounted(async () => {
  try {
    home.value = await mallApi.home()
    if (localStorage.getItem(TOKEN_KEY)) {
      try {
        const mine = await memberApi.activities()
        if (Array.isArray(mine) && mine.length) {
          home.value.activities = mine
        }
      } catch {
        // 活动列表降级为公开数据
      }
    }
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="page">
    <header class="topbar">
      <router-link to="/" class="back">← 首页</router-link>
      <div class="logo" style="font-size: 17px">活动与选款</div>
      <div class="spacer"></div>
    </header>

    <div class="page-inner">
      <div class="notice" style="margin-bottom: 18px">
        <span>同价同规则</span>
        <span>活动与小程序、App 共用库存与会员权益，下单后可在「我的」查看订单。</span>
      </div>

      <section v-if="activities.length" style="margin-bottom: 26px">
        <div class="section-head">
          <div>
            <h2 class="section-title">品牌活动</h2>
            <div class="section-sub">LIMITED MOMENTS</div>
          </div>
        </div>
        <router-link
          v-for="act in activities"
          :key="act.id"
          :to="`/activity/${act.id}`"
          class="card"
          style="display: block; padding: 18px; margin-bottom: 10px"
        >
          <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px">
            <span class="tag warm">{{ activityType(act.type) }}</span>
            <span class="small muted">{{ day(act.startAt) }} — {{ day(act.endAt) }}</span>
          </div>
          <div class="serif" style="font-size: 19px; margin-bottom: 4px">{{ act.name }}</div>
          <div class="small muted" style="display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden">
            {{ activityRulesText(act.rules) }}
          </div>
        </router-link>
      </section>

      <section>
        <div class="section-head">
          <div>
            <h2 class="section-title">{{ route.query.keyword ? `${route.query.keyword}系列` : '全部好袜' }}</h2>
            <div class="section-sub">SELECTED SOCKS</div>
          </div>
        </div>
        <div v-if="loading" class="grid-2">
          <div class="skeleton" style="height: 250px"></div>
          <div class="skeleton" style="height: 250px"></div>
        </div>
        <div v-else-if="products.length" class="grid-2">
          <ProductCard v-for="item in products" :key="item.id" :product="item" />
        </div>
        <div v-else class="empty">
          <div class="empty-title">暂无匹配款式</div>
          <div>该场景暂时没有商品，看看全部好袜。</div>
          <router-link to="/activity" class="chip" style="margin-top: 10px; display: inline-block">查看全部商品</router-link>
        </div>
      </section>
    </div>

    <TabBar />
  </div>
</template>
