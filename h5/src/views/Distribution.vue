<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import TabBar from '../components/TabBar.vue'
import { pic } from '../utils/format'
import { toast } from '../utils/toast'

const route = useRoute()
const router = useRouter()
const inviteCode = computed(() => String(route.query.inviteCode || localStorage.getItem('sock_h5_invite') || ''))
const submitted = ref(false)

const form = reactive({
  name: '',
  phone: '',
  city: '',
  wechat: '',
  channel: '朋友圈 / 社群'
})

const levels = [
  {
    name: '银牌伙伴',
    commission: '8%',
    threshold: '累计 20 单',
    perks: ['一件代发价', '专属素材包', '7 天结算']
  },
  {
    name: '金牌伙伴',
    commission: '12%',
    threshold: '累计 100 单',
    perks: ['更高佣金比例', '优先发货', '专属客服']
  },
  {
    name: '城市合伙人',
    commission: '16%',
    threshold: '季度 500 单',
    perks: ['区域保护', '定制礼盒', '线下活动支持']
  }
]

const steps = [
  { title: '提交合作申请', desc: '留下联系方式，运营 1 个工作日内联系。' },
  { title: '开通渠道账号', desc: '获得专属邀请码、素材库与代发价。' },
  { title: '分享或报单', desc: '客户下单后由工厂直接拣货打包发出。' },
  { title: '佣金自动结算', desc: '订单完成进入待结算，按账期提现。' }
]

function submit() {
  if (!form.name || !form.phone) {
    toast('请填写称呼与手机号')
    return
  }
  submitted.value = true
  toast('已提交，运营将联系', 'success')
}
</script>

<template>
  <div class="page">
    <header class="topbar">
      <router-link to="/" class="back">← 首页</router-link>
      <div class="logo" style="font-size: 17px">分销合作</div>
      <div class="spacer"></div>
    </header>

    <section style="margin: 12px 20px 0; border-radius: 24px; overflow: hidden; position: relative; height: 340px">
      <img
        :src="pic('premium socks wholesale flat lay with kraft packaging, warm beige studio, brand partnership editorial', 'landscape_4_3')"
        alt="分销合作"
        style="width: 100%; height: 100%; object-fit: cover"
      />
      <div style="position: absolute; inset: 0; background: linear-gradient(180deg, rgba(24,19,14,0.06), rgba(24,19,14,0.72))"></div>
      <div style="position: absolute; left: 22px; right: 22px; bottom: 24px; color: #fff9f1">
        <div class="eyebrow small" style="letter-spacing: 3px; opacity: 0.8">PARTNER WITH PEACOCK</div>
        <h1 class="serif" style="margin: 8px 0 8px; font-size: 28px; line-height: 1.35">把一双好袜<br />变成一份长久生意</h1>
        <p class="small" style="margin: 0; opacity: 0.85">工厂直供 · 一件代发 · 0 库存起步</p>
      </div>
    </section>

    <div class="page-inner">
      <div class="notice" style="margin-bottom: 18px">
        <span>渠道归因</span>
        <span>{{ inviteCode ? `${inviteCode} · 通过你的专属链接下单，系统自动归因到你的渠道账号。` : '从渠道商分享的链接进入会携带专属邀请码，下单自动归因；申请通过后由运营分配邀请码。' }}</span>
      </div>

      <section class="section">
        <div class="section-head">
          <div>
            <h2 class="section-title">等级权益</h2>
            <div class="section-sub">PARTNER TIERS</div>
          </div>
        </div>
        <div class="card" style="padding: 6px 16px; margin-bottom: 10px" v-for="level in levels" :key="level.name">
          <div style="display: flex; align-items: center; justify-content: space-between; padding: 10px 0 6px">
            <div>
              <div class="serif" style="font-size: 18px">{{ level.name }}</div>
              <div class="small muted">{{ level.threshold }}</div>
            </div>
            <div class="serif" style="font-size: 26px">{{ level.commission }}</div>
          </div>
          <div class="chip-row" style="padding-bottom: 12px">
            <span v-for="perk in level.perks" :key="perk" class="tag warm">{{ perk }}</span>
          </div>
        </div>
        <div class="small muted" style="margin: 8px 2px 0">
          佣金比例、服务费与结算账期以后台配置为准，页面展示为当前活动政策。
        </div>
      </section>

      <section class="section">
        <div class="section-head">
          <div>
            <h2 class="section-title">代发流程</h2>
            <div class="section-sub">DROP SHIPPING</div>
          </div>
        </div>
        <div class="card card-pad">
          <div v-for="(step, index) in steps" :key="step.title" style="display: flex; gap: 12px; padding: 10px 0">
            <div
              class="serif"
              style="width: 28px; height: 28px; flex: none; border-radius: 50%; background: var(--brand-soft); color: var(--brand); display: flex; align-items: center; justify-content: center; font-size: 13px"
            >
              {{ index + 1 }}
            </div>
            <div>
              <div style="font-size: 14px; font-weight: 500">{{ step.title }}</div>
              <div class="small muted" style="margin-top: 2px">{{ step.desc }}</div>
            </div>
          </div>
        </div>
      </section>

      <section class="section" id="apply">
        <div class="section-head">
          <div>
            <h2 class="section-title">申请成为伙伴</h2>
            <div class="section-sub">JOIN US</div>
          </div>
        </div>
        <div v-if="submitted" class="card card-pad" style="text-align: center">
          <div class="serif" style="font-size: 22px; margin-bottom: 6px">已提交，运营将联系</div>
          <p class="small muted" style="margin: 0">
            我们会在 1 个工作日内通过电话或微信与你沟通，请保持联系方式畅通。
          </p>
        </div>
        <div v-else class="card card-pad">
          <div class="form-row">
            <div class="field"><label>称呼 *</label><input v-model="form.name" placeholder="怎么称呼你" /></div>
            <div class="field"><label>手机号 *</label><input v-model="form.phone" inputmode="numeric" placeholder="11 位手机号" /></div>
          </div>
          <div class="form-row">
            <div class="field"><label>所在城市</label><input v-model="form.city" placeholder="如 杭州" /></div>
            <div class="field"><label>微信号</label><input v-model="form.wechat" placeholder="方便添加沟通" /></div>
          </div>
          <div class="field">
            <label>主要渠道</label>
            <div class="chip-row">
              <button
                v-for="ch in ['朋友圈 / 社群', '小红书', '抖音', '线下门店']"
                :key="ch"
                type="button"
                class="chip"
                :class="{ active: form.channel === ch }"
                @click="form.channel = ch"
              >
                {{ ch }}
              </button>
            </div>
          </div>
          <button class="btn btn-primary btn-block" type="button" style="margin-top: 8px" @click="submit">提交申请</button>
          <p class="small muted" style="margin: 12px 0 0; text-align: center">
            提交即表示同意由运营顾问联系你，我们不会对外披露你的信息。
          </p>
        </div>
      </section>

      <button class="btn btn-ghost btn-block" type="button" style="margin: 24px 0 10px" @click="router.push('/')">
        先去看看产品
      </button>
    </div>

    <TabBar />
  </div>
</template>
