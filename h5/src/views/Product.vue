<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { mallApi, memberApi, orderApi } from '../api'
import { TOKEN_KEY } from '../api/http'
import { money, pic } from '../utils/format'
import { toast } from '../utils/toast'

const route = useRoute()
const router = useRouter()

const loading = ref(true)
const product = ref<any>(null)
const activeImage = ref('')
const colorId = ref<number | null>(null)
const sizeId = ref<number | null>(null)
const qty = ref(1)
const favorite = ref(false)
const sheet = ref<'size' | 'buy' | 'cart' | ''>('')

const sizeForm = reactive({ footLength: '', shoeSize: '' })
const sizeResult = ref<any>(null)

const addresses = ref<any[]>([])
const addressId = ref<number | null>(null)
const addressForm = reactive({ receiver: '', phone: '', province: '', city: '', district: '', detail: '' })
const showAddressForm = ref(false)
const submitting = ref(false)

const logged = computed(() => Boolean(localStorage.getItem(TOKEN_KEY)))
const images = computed(() => {
  const list = (product.value?.images || []).map((i: any) => i.url).filter(Boolean)
  return list.length ? list : [pic('premium combed cotton socks folded on warm linen, minimal studio, soft shadow')]
})
const colors = computed(() => product.value?.colors || [])
const sizes = computed(() => product.value?.sizes || [])
const skus = computed(() => product.value?.skus || [])

const activeSku = computed(() => {
  if (colorId.value == null || sizeId.value == null) {
    return null
  }
  return skus.value.find((s: any) => Number(s.colorId) === colorId.value && Number(s.sizeId) === sizeId.value) || null
})

const currentPrice = computed(() => {
  if (activeSku.value?.retailPrice) {
    return activeSku.value.retailPrice
  }
  return skus.value.reduce((min: number, s: any) => {
    const p = Number(s.retailPrice || 0)
    return p > 0 && p < min ? p : min
  }, Number(skus.value[0]?.retailPrice || 0))
})

const selectedAddress = computed(() => addresses.value.find((a: any) => Number(a.id) === addressId.value) || null)

const fiberText = computed(() => {
  const list = product.value?.fibers || []
  if (!list.length) {
    return product.value?.material || '以商品吊牌标注为准'
  }
  return list.map((f: any) => `${f.fiberName} ${Number(f.percent)}%`).join(' / ')
})

const careText = computed(() => product.value?.careMethod || '30℃ 以下轻柔手洗，避免高温烘干与漂白，深浅色分开洗涤。')
const colorDiff = computed(
  () =>
    product.value?.colorDiffNotice ||
    '受拍摄光线与屏幕显色影响，实物颜色可能与图片存在轻微差异，属正常色差范围。'
)

async function load() {
  loading.value = true
  try {
    const id = Number(route.params.id || route.query.spuId)
    if (!id) {
      toast('缺少商品编号')
      router.replace('/')
      return
    }
    product.value = await mallApi.product(id)
    activeImage.value = images.value[0]
    if (colors.value.length) {
      colorId.value = Number(colors.value[0].id)
    }
    loadPreference()
  } finally {
    loading.value = false
  }
}

async function loadPreference() {
  if (!logged.value) {
    return
  }
  try {
    const favs = await memberApi.favorites()
    favorite.value = (favs || []).some((f: any) => Number(f.spuId) === Number(product.value?.id))
  } catch {
    // 收藏态失败不阻断浏览
  }
}

onMounted(load)

function chooseColor(id: number) {
  colorId.value = id
  const matched = (product.value?.images || []).find((i: any) => Number(i.colorId) === id)
  if (matched?.url) {
    activeImage.value = matched.url
  }
  sizeId.value = null
}

function sizeAvailable(size: any) {
  return skus.value.some(
    (s: any) => Number(s.sizeId) === Number(size.id) && Number(s.colorId) === colorId.value && Number(s.available) > 0
  )
}

function requireLogin() {
  if (logged.value) {
    return true
  }
  router.push(`/login?redirect=${encodeURIComponent(route.fullPath)}`)
  return false
}

function openSizeHelper() {
  sheet.value = 'size'
}

async function recommendSize() {
  if (!sizeForm.footLength && !sizeForm.shoeSize) {
    toast('请填写脚长或鞋码')
    return
  }
  const res = await mallApi.sizeRecommend({
    footLength: sizeForm.footLength ? Number(sizeForm.footLength) : undefined,
    shoeSize: sizeForm.shoeSize ? Number(sizeForm.shoeSize) : undefined
  })
  sizeResult.value = res
  const name = res?.recommended?.sizeName
  const matched = sizes.value.find((s: any) => s.sizeName === name)
  if (matched) {
    sizeId.value = Number(matched.id)
  }
}

async function toggleFavorite() {
  if (!requireLogin()) {
    return
  }
  const id = Number(product.value?.id)
  if (favorite.value) {
    await memberApi.removeFavorite(id)
    favorite.value = false
    toast('已取消收藏')
  } else {
    await memberApi.addFavorite(id)
    favorite.value = true
    toast('已加入收藏', 'success')
  }
}

async function addToCart() {
  if (!requireLogin()) {
    return
  }
  if (!activeSku.value) {
    toast('请先选择颜色与尺码')
    return
  }
  if (Number(activeSku.value.available) <= 0) {
    toast('该尺码暂时无货，可看看相邻尺码')
    return
  }
  await memberApi.addCart(Number(activeSku.value.id), qty.value)
  toast('已加入购物车', 'success')
}

async function openBuy() {
  if (!requireLogin()) {
    return
  }
  if (!activeSku.value) {
    toast('请先选择颜色与尺码')
    return
  }
  if (Number(activeSku.value.available) <= 0) {
    toast('该尺码暂时无货，可看看相邻尺码')
    return
  }
  sheet.value = 'buy'
  try {
    addresses.value = (await memberApi.addresses()) || []
    const def = addresses.value.find((a: any) => Number(a.isDefault) === 1) || addresses.value[0]
    addressId.value = def ? Number(def.id) : null
  } catch {
    addresses.value = []
  }
}

async function saveAddress() {
  if (!addressForm.receiver || !addressForm.phone || !addressForm.detail) {
    toast('请填写收货人、手机号与详细地址')
    return
  }
  const saved = await memberApi.saveAddress({ ...addressForm, isDefault: addresses.value.length === 0 })
  addresses.value = (await memberApi.addresses()) || []
  addressId.value = Number(saved.id)
  showAddressForm.value = false
  toast('地址已保存', 'success')
}

async function submitOrder() {
  if (!selectedAddress.value) {
    toast('请先选择收货地址')
    return
  }
  if (!activeSku.value) {
    return
  }
  submitting.value = true
  try {
    const addr = selectedAddress.value
    const res: any = await orderApi.create({
      items: [{ skuId: Number(activeSku.value.id), qty: qty.value }],
      receiverName: addr.receiver,
      receiverPhone: addr.phone,
      receiverAddress: `${addr.province || ''}${addr.city || ''}${addr.district || ''}${addr.detail || ''}`,
      province: addr.province,
      city: addr.city,
      district: addr.district,
      inviteCode: localStorage.getItem('sock_h5_invite') || undefined
    })
    const orderId = res?.id || res?.orderId
    if (!orderId) {
      toast('下单成功，请在「我的」查看订单')
      router.replace('/mine')
      return
    }
    router.replace(`/pay-result?orderId=${orderId}`)
  } finally {
    submitting.value = false
  }
}

const shareUrl = computed(() => {
  const invite = localStorage.getItem('sock_h5_invite')
  const query = invite ? `&inviteCode=${encodeURIComponent(invite)}` : ''
  return `${window.location.origin}${window.location.pathname}#/product?spuId=${product.value?.id}${query}`
})

async function copyShare() {
  try {
    await navigator.clipboard.writeText(shareUrl.value)
    toast('分享链接已复制', 'success')
  } catch {
    toast(shareUrl.value)
  }
}

async function openMiniProgram() {
  const wx = (window as any).wx
  if (wx?.miniProgram?.navigateTo) {
    wx.miniProgram.navigateTo({ url: `/pages/product/detail?id=${product.value?.id}` })
    return
  }
  try {
    await navigator.clipboard.writeText(shareUrl.value)
    toast('商品链接已复制，可在微信中粘贴打开', 'success')
  } catch {
    toast(shareUrl.value)
  }
}
</script>

<template>
  <div class="page no-tab" style="padding-bottom: 100px">
    <header class="topbar">
      <button class="back" type="button" @click="router.back()">← 返回</button>
      <div class="logo" style="font-size: 17px">单品详情</div>
      <button class="back" type="button" @click="copyShare">分享</button>
    </header>

    <div v-if="loading" style="padding: 16px 20px">
      <div class="skeleton" style="height: 380px"></div>
    </div>

    <template v-else-if="product">
      <section style="background: #efe6da">
        <img :src="activeImage" alt="商品主图" style="width: 100%; aspect-ratio: 4/5; object-fit: cover" />
      </section>

      <div v-if="images.length > 1" style="display: flex; gap: 8px; overflow-x: auto; padding: 10px 20px">
        <button
          v-for="img in images"
          :key="img"
          type="button"
          style="flex: none; padding: 0; border-radius: 10px; overflow: hidden; border: 1px solid transparent"
          :style="{ borderColor: activeImage === img ? 'var(--ink)' : 'transparent' }"
          @click="activeImage = img"
        >
          <img :src="img" alt="商品图" style="width: 64px; height: 80px; object-fit: cover" />
        </button>
      </div>

      <div class="page-inner">
        <div style="display: flex; gap: 8px; margin-bottom: 10px">
          <span class="tag warm">{{ product.scene || '日常通勤' }}</span>
          <span class="tag">{{ product.needleCount || '168 针' }}</span>
          <span v-if="product.certReportNo" class="tag">检测报告</span>
        </div>
        <h1 class="serif" style="margin: 0 0 6px; font-size: 24px; line-height: 1.4">{{ product.name }}</h1>
        <div class="small muted" style="margin-bottom: 12px">
          款号 {{ product.spuNo }} · {{ product.material }} · {{ product.spec }}
        </div>
        <div class="price" style="font-size: 30px">
          <span class="unit">¥</span>{{ money(currentPrice) }}
          <span class="small muted" style="margin-left: 8px; font-family: inherit">含税价 · 满 99 包邮</span>
        </div>

        <div class="divider"></div>

        <div style="margin-bottom: 18px">
          <div class="small muted" style="margin-bottom: 9px">颜色 · {{ colors.length }} 色</div>
          <div class="chip-row">
            <button
              v-for="color in colors"
              :key="color.id"
              type="button"
              class="chip"
              :class="{ active: Number(color.id) === colorId }"
              @click="chooseColor(Number(color.id))"
            >
              <span
                class="swatch"
                style="display: inline-block; vertical-align: -5px; margin-right: 6px; width: 16px; height: 16px"
                :style="{ background: color.rgb || '#d8c9b8' }"
              ></span>
              {{ color.colorName }}
            </button>
          </div>
        </div>

        <div style="margin-bottom: 16px">
          <div style="display: flex; align-items: center; justify-content: space-between; margin-bottom: 9px">
            <div class="small muted">尺码 · 点击查看可售</div>
            <button class="link-more" type="button" @click="openSizeHelper">尺码助手 →</button>
          </div>
          <div class="chip-row">
            <button
              v-for="size in sizes"
              :key="size.id"
              type="button"
              class="chip"
              :class="{ active: Number(size.id) === sizeId, disabled: !sizeAvailable(size) }"
              @click="sizeAvailable(size) && (sizeId = Number(size.id))"
            >
              {{ size.sizeName }}
            </button>
          </div>
          <div v-if="activeSku" class="small" style="margin-top: 8px; color: activeSku.available > 0 ? 'var(--success)' : 'var(--danger)'">
            {{ activeSku.available > 0 ? `现货 ${activeSku.available} 双` : '此尺码暂时缺货，可选择相邻尺码' }}
          </div>
        </div>

        <div class="notice">
          <span>承诺</span>
          <span>自有工厂直发 · 7 天无理由退换 · 一双一检，色号与尺码双人核对后出库。</span>
        </div>

        <section class="section">
          <div class="section-head">
            <div>
              <h2 class="section-title">产品标识</h2>
              <div class="section-sub">GB 5296.4 完整标注</div>
            </div>
          </div>
          <div class="card">
            <div class="list-row"><span class="small muted" style="width: 86px">纤维含量</span><span style="flex: 1; font-size: 13px">{{ fiberText }}</span></div>
            <div class="list-row"><span class="small muted" style="width: 86px">安全类别</span><span style="flex: 1; font-size: 13px">{{ product.safetyCategory || 'B 类（直接接触皮肤）' }}</span></div>
            <div class="list-row"><span class="small muted" style="width: 86px">执行标准</span><span style="flex: 1; font-size: 13px">{{ product.execStandard || 'FZ/T 73001' }}</span></div>
            <div class="list-row"><span class="small muted" style="width: 86px">质量等级</span><span style="flex: 1; font-size: 13px">{{ product.qualityGrade || '合格品' }}</span></div>
            <div class="list-row"><span class="small muted" style="width: 86px">制造者</span><span style="flex: 1; font-size: 13px">{{ product.manufacturer || '孔雀鸟袜业有限公司' }}</span></div>
            <div class="list-row"><span class="small muted" style="width: 86px">地址</span><span style="flex: 1; font-size: 13px">{{ product.manufacturerAddr || '浙江省诸暨市大唐袜业园区' }}</span></div>
          </div>
        </section>

        <section class="section">
          <div class="section-head">
            <div>
              <h2 class="section-title">洗护与色差</h2>
              <div class="section-sub">CARE &amp; COLOR</div>
            </div>
          </div>
          <div class="card card-pad">
            <div class="small muted" style="margin-bottom: 4px">洗护说明</div>
            <p style="margin: 0 0 14px; font-size: 13px; line-height: 1.9; color: var(--ink-2)">{{ careText }}</p>
            <div class="small muted" style="margin-bottom: 4px">色差说明</div>
            <p style="margin: 0; font-size: 13px; line-height: 1.9; color: var(--ink-2)">{{ colorDiff }}</p>
          </div>
        </section>

        <section v-if="product.description" class="section">
          <div class="section-head">
            <div>
              <h2 class="section-title">工艺叙事</h2>
              <div class="section-sub">CRAFT STORY</div>
            </div>
          </div>
          <div class="card card-pad">
            <p style="margin: 0; font-size: 13px; line-height: 1.95; color: var(--ink-2)">{{ product.description }}</p>
          </div>
        </section>

        <button class="btn btn-ghost btn-block" type="button" style="margin-top: 22px" @click="openMiniProgram">
          复制链接，在微信中打开
        </button>
      </div>
    </template>

    <div v-if="product" class="sticky-bar">
      <button type="button" class="entry" style="padding: 0 6px; flex: none" @click="toggleFavorite">
        <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="1.5">
          <path d="M12 20s-7-4.4-7-9a4 4 0 0 1 7-2.6A4 4 0 0 1 19 11c0 4.6-7 9-7 9z" :fill="favorite ? 'var(--danger)' : 'none'" />
        </svg>
        <span>{{ favorite ? '已收藏' : '收藏' }}</span>
      </button>
      <button class="btn btn-ghost" type="button" @click="addToCart">加入购物车</button>
      <button class="btn btn-primary" type="button" @click="openBuy">立即购买</button>
    </div>

    <div v-if="sheet" class="sheet-mask" @click.self="sheet = ''">
      <div class="sheet">
        <template v-if="sheet === 'size'">
          <div class="sheet-head">
            <h3>尺码助手</h3>
            <button class="sheet-close" type="button" @click="sheet = ''">关闭</button>
          </div>
          <p class="small muted" style="margin-top: 0">
            量脚长：赤脚站立，取脚跟到最长脚趾的直线距离；脚长介于两码之间建议选大一码。
          </p>
          <div class="form-row">
            <div class="field">
              <label>脚长 cm</label>
              <input v-model="sizeForm.footLength" type="number" inputmode="decimal" placeholder="如 24.5" />
            </div>
            <div class="field">
              <label>日常鞋码</label>
              <input v-model="sizeForm.shoeSize" type="number" inputmode="numeric" placeholder="如 39" />
            </div>
          </div>
          <button class="btn btn-primary btn-block" type="button" @click="recommendSize">获取推荐</button>
          <div v-if="sizeResult" class="card card-pad" style="margin-top: 14px; box-shadow: none">
            <div class="serif" style="font-size: 20px; margin-bottom: 4px">
              {{ sizeResult.recommended?.sizeName || '未匹配' }}
            </div>
            <div class="small muted">{{ sizeResult.tip }}</div>
            <div class="small muted" style="margin-top: 8px">
              婴童袜按年龄与脚长双维度推荐；36 个月及以下执行 GB 31701 A 类。
            </div>
          </div>
        </template>

        <template v-if="sheet === 'buy' && product">
          <div class="sheet-head">
            <h3>确认订单</h3>
            <button class="sheet-close" type="button" @click="sheet = ''">关闭</button>
          </div>
          <div style="display: flex; gap: 12px; margin-bottom: 16px">
            <img :src="images[0]" alt="商品" style="width: 72px; height: 90px; object-fit: cover; border-radius: 12px" />
            <div style="flex: 1">
              <div style="font-size: 14px">{{ product.name }}</div>
              <div class="small muted" style="margin-top: 2px">{{ activeSku?.colorName }} · {{ activeSku?.sizeName }}</div>
              <div class="price" style="margin-top: 6px; font-size: 20px">¥{{ money(currentPrice) }}</div>
            </div>
            <div style="display: flex; align-items: center; gap: 10px">
              <button type="button" class="chip" @click="qty = Math.max(1, qty - 1)">−</button>
              <span>{{ qty }}</span>
              <button type="button" class="chip" @click="qty += 1">＋</button>
            </div>
          </div>

          <div class="divider"></div>
          <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px">
            <div class="small muted">收货地址</div>
            <button class="link-more" type="button" @click="showAddressForm = !showAddressForm">新增地址</button>
          </div>
          <div v-if="addresses.length" style="margin-bottom: 10px">
            <button
              v-for="addr in addresses"
              :key="addr.id"
              type="button"
              class="card"
              style="display: block; width: 100%; text-align: left; padding: 12px; margin-bottom: 8px; box-shadow: none"
              :style="{ borderColor: Number(addr.id) === addressId ? 'var(--ink)' : 'var(--line)' }"
              @click="addressId = Number(addr.id)"
            >
              <div style="font-size: 14px">{{ addr.receiver }} <span class="muted small">{{ addr.phone }}</span></div>
              <div class="small muted" style="margin-top: 2px">{{ addr.province }}{{ addr.city }}{{ addr.district }}{{ addr.detail }}</div>
            </button>
          </div>
          <div v-else class="notice" style="margin-bottom: 10px">还没有收货地址，请先新增一个。</div>

          <div v-if="showAddressForm" class="card card-pad" style="margin-bottom: 12px; box-shadow: none">
            <div class="form-row">
              <div class="field"><label>收货人</label><input v-model="addressForm.receiver" placeholder="姓名" /></div>
              <div class="field"><label>手机号</label><input v-model="addressForm.phone" inputmode="numeric" placeholder="11 位手机号" /></div>
            </div>
            <div class="form-row">
              <div class="field"><label>省</label><input v-model="addressForm.province" placeholder="浙江省" /></div>
              <div class="field"><label>市</label><input v-model="addressForm.city" placeholder="绍兴市" /></div>
            </div>
            <div class="form-row">
              <div class="field"><label>区县</label><input v-model="addressForm.district" placeholder="诸暨市" /></div>
              <div class="field"><label>详细地址</label><input v-model="addressForm.detail" placeholder="街道门牌" /></div>
            </div>
            <button class="btn btn-soft btn-block" type="button" @click="saveAddress">保存地址</button>
          </div>

          <div class="notice" style="margin-bottom: 14px">
            <span>合计</span>
            <span>商品 ¥{{ money(Number(currentPrice) * qty) }}，运费与优惠（券/积分）在结算接口按规则计算。</span>
          </div>
          <button class="btn btn-primary btn-block" type="button" :disabled="submitting" @click="submitOrder">
            {{ submitting ? '正在提交…' : '提交订单' }}
          </button>
        </template>
      </div>
    </div>
  </div>
</template>
