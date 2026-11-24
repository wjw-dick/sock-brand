<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import TabBar from '../components/TabBar.vue'
import ProductCard from '../components/ProductCard.vue'
import { mallApi } from '../api'
import { activityType, day, pic } from '../utils/format'

const router = useRouter()
const assetBase = import.meta.env.BASE_URL
const loading = ref(true)
const home = ref<any>({})
const inviteCode = ref(localStorage.getItem('sock_h5_invite') || '')

const heroImage = computed(
  () =>
    home.value?.banners?.[0]?.imageUrl ||
    pic('premium merino wool socks arranged on warm linen, morning sunlight, quiet luxury brand campaign', 'landscape_4_3')
)

const activities = computed(() => (home.value?.activities || []).slice(0, 3))
const products = computed(() => home.value?.newProducts || [])
const factory = computed(() => home.value?.factory || {})

const scenes = [
  {
    name: '通勤商务',
    en: 'Business',
    image: pic('elegant dark navy business socks neatly folded, leather shoes blurred behind, warm studio light', 'portrait_4_3'),
    keyword: '通勤'
  },
  {
    name: '运动跑步',
    en: 'Sport',
    image: pic('cushioned athletic crew socks on stone surface, warm neutral palette, dynamic soft light', 'portrait_4_3'),
    keyword: '运动'
  },
  {
    name: '儿童成长',
    en: 'Kids',
    image: pic('soft cotton kids socks in oatmeal and terracotta, tiny wooden toys, gentle daylight', 'portrait_4_3'),
    keyword: '婴童'
  },
  {
    name: '礼盒心意',
    en: 'Gift',
    image: pic('premium sock gift box with kraft paper and ribbon, warm beige background, editorial still life', 'portrait_4_3'),
    keyword: '礼盒'
  }
]

onMounted(async () => {
  try {
    home.value = await mallApi.home()
  } finally {
    loading.value = false
  }
})

function goScene(keyword: string) {
  router.push({ path: '/activity', query: { keyword } })
}
</script>

<template>
  <div class="page">
    <header class="topbar">
      <div class="brand-lockup">
        <img class="brand-mark-sm" :src="assetBase + 'brand-mark.png'" alt="" />
        <span class="brand-word">孔雀鸟</span>
      </div>
      <router-link to="/mine" class="small muted">会员中心</router-link>
    </header>

    <section class="hero">
      <img :src="heroImage" alt="孔雀鸟品牌形象" />
      <div class="shade"></div>
      <div class="hero-copy">
        <div class="eyebrow">Since 2006 · Sock Manufacturer</div>
        <h1 class="serif">从袜机到脚尖<br />把舒适做进每一针</h1>
        <p>自有工厂 · 精梳棉与美利奴羊毛 · 无骨缝头，一双可以反复穿的好袜子。</p>
      </div>
    </section>

    <div class="page-inner">
      <div v-if="loading" class="grid-2" style="margin-top: 22px">
        <div class="skeleton" style="height: 190px"></div>
        <div class="skeleton" style="height: 190px"></div>
      </div>

      <template v-else>
        <section class="section">
          <div class="section-head">
            <div>
              <h2 class="section-title">按场景选</h2>
              <div class="section-sub">SCENE EDIT</div>
            </div>
          </div>
          <div class="grid-2">
            <button
              v-for="scene in scenes"
              :key="scene.name"
              type="button"
              class="card"
              style="padding: 0; overflow: hidden; text-align: left"
              @click="goScene(scene.keyword)"
            >
              <img :src="scene.image" :alt="scene.name" style="width: 100%; aspect-ratio: 4/3.4; object-fit: cover" />
              <div style="padding: 11px 14px 14px">
                <div class="serif" style="font-size: 17px">{{ scene.name }}</div>
                <div class="small muted" style="letter-spacing: 2px">{{ scene.en }}</div>
              </div>
            </button>
          </div>
        </section>

        <section v-if="activities.length" class="section">
          <div class="section-head">
            <div>
              <h2 class="section-title">正在发生</h2>
              <div class="section-sub">BRAND MOMENTS</div>
            </div>
            <router-link class="link-more" to="/activity">全部活动 →</router-link>
          </div>
          <router-link
            v-for="act in activities"
            :key="act.id"
            :to="`/activity/${act.id}`"
            class="card"
            style="display: flex; align-items: center; gap: 14px; padding: 16px; margin-bottom: 10px"
          >
            <div
              class="serif"
              style="width: 54px; height: 54px; border-radius: 16px; background: var(--warm-soft); display: flex; align-items: center; justify-content: center; font-size: 20px; color: #8a5c2e"
            >
              {{ activityType(act.type).slice(0, 2) }}
            </div>
            <div style="flex: 1; min-width: 0">
              <div style="font-size: 15px; font-weight: 500">{{ act.name }}</div>
              <div class="small muted" style="margin-top: 2px">
                {{ day(act.startAt) }} — {{ day(act.endAt) }}
              </div>
            </div>
            <span class="tag warm">{{ activityType(act.type) }}</span>
          </router-link>
        </section>

        <section class="section">
          <div class="section-head">
            <div>
              <h2 class="section-title">本季新织</h2>
              <div class="section-sub">NEW ARRIVALS</div>
            </div>
            <router-link class="link-more" to="/activity">更多 →</router-link>
          </div>
          <div class="grid-2">
            <ProductCard v-for="item in products" :key="item.id" :product="item" />
          </div>
        </section>

        <section class="section">
          <div class="card" style="overflow: hidden">
            <img
              :src="pic('sock knitting factory workshop with rows of circular knitting machines, warm industrial light, documentary photography', 'landscape_4_3')"
              alt="孔雀鸟工厂车间"
              style="width: 100%; aspect-ratio: 16/9; object-fit: cover"
            />
            <div class="card-pad">
              <div class="section-sub" style="letter-spacing: 2px">OUR FACTORY</div>
              <h2 class="section-title" style="margin: 6px 0 10px">{{ factory.name || '孔雀鸟自有袜厂' }}</h2>
              <p class="small muted" style="margin: 0 0 14px; line-height: 1.8">
                {{ factory.intro || '从纱线进厂到成品出库，全流程自有可控：织造、缝头、定型、染色、质检、包装。' }}
              </p>
              <div style="display: flex; gap: 22px; margin-bottom: 14px">
                <div>
                  <div class="serif" style="font-size: 24px">{{ factory.machineCount || 168 }}</div>
                  <div class="small muted">袜机台数</div>
                </div>
                <div>
                  <div class="serif" style="font-size: 24px">{{ factory.areaSqm || 6800 }}</div>
                  <div class="small muted">厂房面积 ㎡</div>
                </div>
                <div>
                  <div class="serif" style="font-size: 24px">{{ factory.monthlyCapacity || '260万' }}</div>
                  <div class="small muted">月产能 双</div>
                </div>
              </div>
              <div class="small muted">针数工艺：{{ factory.needleTypes || '144针 / 168针 / 200针' }}</div>
            </div>
          </div>
        </section>

        <section class="section" style="margin-bottom: 26px">
          <div class="card card-pad" style="background: #26221e; color: #f7efe4; border: none">
            <div class="section-sub" style="color: #c8b8a4; letter-spacing: 2px">DISTRIBUTION</div>
            <h2 class="serif" style="margin: 8px 0 8px; font-size: 22px">一件代发 · 品牌直供</h2>
            <p class="small" style="margin: 0 0 16px; opacity: 0.75; line-height: 1.8">
              0 库存起步，工厂直发，专属素材与佣金结算。{{ inviteCode ? `你的邀请码：${inviteCode}` : '' }}
            </p>
            <router-link to="/dist" class="btn btn-soft">了解分销政策</router-link>
          </div>
        </section>
      </template>
    </div>

    <TabBar />
  </div>
</template>
