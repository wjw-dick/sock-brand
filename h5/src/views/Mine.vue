<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import TabBar from '../components/TabBar.vue'
import { memberApi, orderApi } from '../api'
import { TOKEN_KEY } from '../api/http'
import { dateTime, money, orderStatus, parseTraces, pic, traceStatus, traceText, traceTime } from '../utils/format'
import { toast, confirmDialog } from '../utils/toast'

const route = useRoute()
const router = useRouter()

const logged = ref(Boolean(localStorage.getItem(TOKEN_KEY)))
const loading = ref(false)
const profile = ref<any>({})
const orders = ref<any[]>([])
const orderTab = ref('')
const panel = ref('')
const points = ref<any[]>([])
const coupons = ref<any[]>([])
const favorites = ref<any[]>([])
const addresses = ref<any[]>([])
const cart = ref<any[]>([])
const orderDetailVisible = ref(false)
const orderDetailLoading = ref(false)
const orderDetail = ref<any>(null)
const sizeForm = reactive({ footLength: '', shoeSize: '' })
const DEFAULT_REGION = { province: '浙江省', city: '绍兴市', district: '诸暨市' }
const addressForm = reactive({ receiver: '', phone: '', ...DEFAULT_REGION, detail: '' })

const orderTabs = [
  { value: '', label: '全部' },
  { value: 'PENDING_PAY', label: '待付款' },
  { value: 'SHIPPED', label: '待收货' },
  { value: 'FINISHED', label: '已完成' }
]

const entries = [
  { key: 'points', label: '积分', icon: '◈' },
  { key: 'coupons', label: '优惠券', icon: '▭' },
  { key: 'favorites', label: '收藏', icon: '♡' },
  { key: 'addresses', label: '地址', icon: '⌂' },
  { key: 'cart', label: '购物车', icon: '▤' },
  { key: 'size', label: '尺码档案', icon: '⌁' },
  { key: 'agreement', label: '会员协议', icon: '§' },
  { key: 'dist', label: '分销合作', icon: '↗' }
]

async function loadProfile() {
  try {
    profile.value = await memberApi.profile()
    sizeForm.footLength = profile.value.footLength ?? ''
    sizeForm.shoeSize = profile.value.shoeSize ?? ''
  } catch {
    logged.value = false
  }
}

async function loadOrders(status = orderTab.value) {
  loading.value = true
  try {
    const res: any = await orderApi.page({ page: 1, size: 10, status: status || undefined })
    orders.value = res?.list || []
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  if (!logged.value) {
    return
  }
  await Promise.all([loadProfile(), loadOrders()])
  const p = String(route.query.panel || '')
  if (p) {
    openPanel(p)
  }
})

async function changeTab(value: string) {
  orderTab.value = value
  await loadOrders(value)
}

async function openPanel(key: string) {
  if (key === 'dist') {
    router.push('/dist')
    return
  }
  if (key === 'agreement') {
    panel.value = 'agreement'
    return
  }
  panel.value = key
  try {
    if (key === 'points') {
      points.value = (await memberApi.points()) || []
    } else if (key === 'coupons') {
      coupons.value = (await memberApi.coupons()) || []
    } else if (key === 'favorites') {
      favorites.value = (await memberApi.favorites()) || []
    } else if (key === 'addresses') {
      addresses.value = (await memberApi.addresses()) || []
    } else if (key === 'cart') {
      cart.value = (await memberApi.cart()) || []
    }
  } catch {
    panel.value = ''
  }
}

async function payOrder(order: any) {
  await orderApi.pay(order.id)
  toast('支付成功', 'success')
  await loadOrders()
  if (orderDetailVisible.value && orderDetail.value?.id === order.id) {
    orderDetail.value = await orderApi.detail(order.id)
  }
}

async function cancelOrder(order: any) {
  if (!confirmDialog('确定取消该订单吗？')) {
    return
  }
  await orderApi.cancel(order.id)
  toast('订单已取消', 'success')
  await loadOrders()
}

async function confirmOrder(order: any) {
  await orderApi.confirm(order.id)
  toast('已确认收货', 'success')
  await loadOrders()
  if (orderDetailVisible.value && orderDetail.value?.id === order.id) {
    orderDetail.value = await orderApi.detail(order.id)
  }
}

async function openOrderDetail(order: any) {
  orderDetailVisible.value = true
  orderDetailLoading.value = true
  orderDetail.value = null
  try {
    orderDetail.value = await orderApi.detail(order.id)
  } catch {
    toast('订单详情加载失败')
    orderDetailVisible.value = false
  } finally {
    orderDetailLoading.value = false
  }
}

function closeOrderDetail() {
  orderDetailVisible.value = false
  orderDetail.value = null
}

function couponValue(template: any): string {
  if (!template) return '优惠券'
  if (template.type === 'DISCOUNT') {
    const rate = Number(template.discountRate)
    if (rate > 0) return `${Number((rate * 10).toFixed(1))} 折`
  }
  if (template.type === 'FREIGHT') return '包邮'
  return `¥${money(template.discountAmount)}`
}

function couponThreshold(template: any): string {
  const threshold = Number(template?.thresholdAmount || 0)
  return threshold > 0 ? `满 ¥${money(threshold)} 可用` : '无门槛'
}

async function saveSize() {
  await memberApi.updateProfile({ footLength: sizeForm.footLength, shoeSize: sizeForm.shoeSize })
  toast('尺码档案已保存', 'success')
  await loadProfile()
  panel.value = ''
}

async function saveAddress() {
  if (!addressForm.receiver || !addressForm.phone || !addressForm.detail) {
    toast('请填写收货人、手机号与详细地址')
    return
  }
  await memberApi.saveAddress({ ...addressForm, isDefault: addresses.value.length === 0 })
  addresses.value = (await memberApi.addresses()) || []
  Object.assign(addressForm, { receiver: '', phone: '', ...DEFAULT_REGION, detail: '' })
  toast('地址已保存', 'success')
}

async function removeAddress(addr: any) {
  if (!confirmDialog('删除该地址？')) {
    return
  }
  await memberApi.deleteAddress(Number(addr.id))
  addresses.value = (await memberApi.addresses()) || []
}

async function changeCartQty(item: any, delta: number) {
  const next = Number(item.qty) + delta
  if (next <= 0) {
    await memberApi.removeCart(Number(item.id))
  } else {
    await memberApi.updateCart(Number(item.id), next)
  }
  cart.value = (await memberApi.cart()) || []
}

async function checkoutCart() {
  if (!cart.value.length) {
    return
  }
  const list = (await memberApi.addresses()) || []
  const addr = list.find((a: any) => Number(a.isDefault) === 1) || list[0]
  if (!addr) {
    toast('请先在地址中新增收货地址')
    panel.value = 'addresses'
    addresses.value = list
    return
  }
  const res: any = await orderApi.create({
    items: cart.value.map((c: any) => ({ skuId: Number(c.skuId), qty: Number(c.qty) })),
    receiverName: addr.receiver,
    receiverPhone: addr.phone,
    receiverAddress: `${addr.province || ''}${addr.city || ''}${addr.district || ''}${addr.detail || ''}`,
    province: addr.province,
    city: addr.city,
    district: addr.district,
    inviteCode: localStorage.getItem('sock_h5_invite') || undefined
  })
  const orderId = res?.id || res?.orderId
  if (orderId) {
    router.push(`/pay-result?orderId=${orderId}`)
  }
}

async function removeFavorite(item: any) {
  await memberApi.removeFavorite(Number(item.spuId))
  favorites.value = (await memberApi.favorites()) || []
}

function logout() {
  if (!confirmDialog('退出当前会员账号？')) {
    return
  }
  localStorage.removeItem(TOKEN_KEY)
  logged.value = false
  profile.value = {}
  orders.value = []
  router.replace('/login')
}
</script>

<template>
  <div class="page">
    <header class="topbar">
      <div class="logo" style="font-size: 17px">会员中心</div>
      <router-link to="/" class="small muted">去逛逛</router-link>
    </header>

    <div class="page-inner">
      <div v-if="!logged" class="card card-pad" style="text-align: center; padding: 30px 20px">
        <div class="serif" style="font-size: 22px; margin-bottom: 6px">登录会员账号</div>
        <p class="small muted" style="margin: 0 0 18px">同步订单、积分、优惠券与尺码档案</p>
        <button class="btn btn-primary" type="button" @click="router.push('/login?redirect=/mine')">立即登录</button>
      </div>

      <template v-else>
        <div class="card card-pad" style="background: #26221e; color: #f7efe4; border: none">
          <div style="display: flex; align-items: center; gap: 14px">
            <img
              :src="profile.avatar || pic('warm portrait of a friendly customer, soft natural light, beige background', 'square_hd')"
              alt="头像"
              style="width: 58px; height: 58px; border-radius: 50%; object-fit: cover"
            />
            <div style="flex: 1; min-width: 0">
              <div class="serif" style="font-size: 20px">{{ profile.nickname || '孔雀鸟会员' }}</div>
              <div class="small" style="opacity: 0.7">{{ profile.phone || '138****8000' }} · {{ profile.level || 'NORMAL' }}</div>
            </div>
            <span class="tag" style="background: rgba(255,255,255,0.12); color: #f7efe4">VIP</span>
          </div>
          <div style="display: flex; margin-top: 20px">
            <button type="button" style="flex: 1; color: inherit" @click="openPanel('points')">
              <div class="serif" style="font-size: 22px">{{ profile.points ?? 0 }}</div>
              <div class="small" style="opacity: 0.66">积分</div>
            </button>
            <button type="button" style="flex: 1; color: inherit" @click="openPanel('coupons')">
              <div class="serif" style="font-size: 22px">{{ profile.couponCount ?? 0 }}</div>
              <div class="small" style="opacity: 0.66">优惠券</div>
            </button>
            <button type="button" style="flex: 1; color: inherit" @click="openPanel('favorites')">
              <div class="serif" style="font-size: 22px">{{ profile.favoriteCount ?? 0 }}</div>
              <div class="small" style="opacity: 0.66">收藏</div>
            </button>
          </div>
        </div>

        <section class="section" style="margin-top: 18px">
          <div class="card">
            <div style="display: flex; padding: 12px 8px; border-bottom: 1px solid var(--line)">
              <button
                v-for="tab in orderTabs"
                :key="tab.value"
                type="button"
                style="flex: 1; font-size: 12px; padding: 4px 0"
                :style="{ color: orderTab === tab.value ? 'var(--ink)' : 'var(--muted)', fontWeight: orderTab === tab.value ? 600 : 400 }"
                @click="changeTab(tab.value)"
              >
                {{ tab.label }}
              </button>
            </div>

            <div v-if="loading" style="padding: 12px">
              <div class="skeleton" style="height: 80px"></div>
            </div>
            <div v-else-if="!orders.length" class="empty" style="padding: 28px 16px">
              <div class="empty-title">还没有订单</div>
              <div>去挑一双适合今天的袜子吧。</div>
            </div>
            <div v-else>
              <div v-for="order in orders" :key="order.id" style="padding: 14px 16px; border-bottom: 1px solid var(--line)">
                <div style="display: flex; justify-content: space-between; margin-bottom: 8px">
                  <button class="small muted" type="button" style="background: none; padding: 0" @click="openOrderDetail(order)">
                    {{ order.orderNo }}
                  </button>
                  <span class="small" style="color: var(--warm)">{{ orderStatus(order.status) }}</span>
                </div>
                <div style="display: flex; gap: 8px; overflow: hidden">
                  <img
                    v-for="item in (order.items || []).slice(0, 3)"
                    :key="item.id"
                    :src="item.imageUrl || pic('folded cotton socks on warm linen')"
                    alt="商品"
                    style="width: 52px; height: 62px; object-fit: cover; border-radius: 8px"
                  />
                  <div style="flex: 1; text-align: right">
                    <div class="price" style="font-size: 18px">¥{{ money(order.payableAmount) }}</div>
                    <div class="small muted">共 {{ order.itemCount || 0 }} 件</div>
                  </div>
                </div>
                <div style="display: flex; justify-content: flex-end; gap: 8px; margin-top: 10px; flex-wrap: wrap">
                  <button class="chip" type="button" @click="openOrderDetail(order)">订单详情</button>
                  <button v-if="order.status === 'SHIPPED'" class="chip" type="button" @click="openOrderDetail(order)">查看物流</button>
                  <button v-if="order.status === 'PENDING_PAY'" class="chip" type="button" @click="cancelOrder(order)">取消</button>
                  <button v-if="order.status === 'PENDING_PAY'" class="chip active" type="button" @click="payOrder(order)">去支付</button>
                  <button v-if="order.status === 'SHIPPED'" class="chip active" type="button" @click="confirmOrder(order)">确认收货</button>
                  <button v-if="order.status === 'FINISHED'" class="chip" type="button" @click="router.push('/product/' + order.items?.[0]?.spuId)">再买一次</button>
                </div>
              </div>
            </div>
          </div>
        </section>

        <section class="section">
          <div class="card card-pad">
            <div class="entry-grid">
              <button v-for="entry in entries" :key="entry.key" type="button" class="entry" @click="openPanel(entry.key)">
                <span class="ico" :class="{ blue: entry.key === 'cart' }">{{ entry.icon }}</span>
                <span>{{ entry.label }}</span>
              </button>
            </div>
          </div>
        </section>

        <section class="section">
          <div class="card">
            <div class="list-row">
              <span class="small muted">客服时间</span>
              <span style="flex: 1; text-align: right; font-size: 13px">09:00 — 21:00</span>
            </div>
            <div class="list-row">
              <span class="small muted">售后说明</span>
              <span style="flex: 1; text-align: right; font-size: 13px">7 天无理由 · 质量问题包邮退换</span>
            </div>
            <button class="list-row" type="button" style="width: 100%; background: none" @click="logout">
              <span class="small" style="color: var(--danger); width: 100%; text-align: center">退出登录</span>
            </button>
          </div>
        </section>
      </template>
    </div>

    <div v-if="orderDetailVisible" class="sheet-mask" @click.self="closeOrderDetail">
      <div class="sheet">
        <div class="sheet-head">
          <h3>订单详情</h3>
          <button class="sheet-close" type="button" @click="closeOrderDetail">关闭</button>
        </div>

        <div v-if="orderDetailLoading" style="padding: 12px 0">
          <div class="skeleton" style="height: 90px"></div>
        </div>
        <template v-else-if="orderDetail">
          <div class="list-row" style="padding-left: 0; padding-right: 0">
            <div style="flex: 1">
              <div class="small muted">{{ orderDetail.orderNo }}</div>
              <div class="small muted">{{ dateTime(orderDetail.createdAt) }}</div>
            </div>
            <span class="tag">{{ orderStatus(orderDetail.status) }}</span>
          </div>

          <div class="divider"></div>
          <div v-for="item in orderDetail.items || []" :key="item.id" style="display: flex; gap: 10px; padding: 8px 0">
            <img
              :src="item.imageUrl || pic('folded cotton socks on warm linen')"
              alt="商品"
              style="width: 52px; height: 62px; object-fit: cover; border-radius: 8px"
            />
            <div style="flex: 1; min-width: 0">
              <div style="font-size: 13px">{{ item.spuName || item.name || '商品' }}</div>
              <div class="small muted">{{ item.skuCode || item.spec || '' }} · × {{ item.qty || 1 }}</div>
            </div>
            <div class="small">¥{{ money(item.price ?? item.amount) }}</div>
          </div>

          <div class="divider"></div>
          <div class="list-row" style="padding-left: 0; padding-right: 0">
            <span class="small muted">应付</span>
            <span style="flex: 1; text-align: right">¥{{ money(orderDetail.payableAmount) }}</span>
          </div>
          <div class="list-row" style="padding-left: 0; padding-right: 0">
            <span class="small muted">已付</span>
            <span style="flex: 1; text-align: right">¥{{ money(orderDetail.paidAmount) }}</span>
          </div>
          <div class="list-row" style="padding-left: 0; padding-right: 0; align-items: flex-start">
            <span class="small muted">收货信息</span>
            <span style="flex: 1; text-align: right; font-size: 13px">
              {{ orderDetail.receiverName }} {{ orderDetail.receiverPhone }}<br />
              {{ orderDetail.receiverAddress }}
            </span>
          </div>

          <div class="divider"></div>
          <div class="small muted" style="margin-bottom: 8px">物流信息</div>
          <template v-if="orderDetail.shipment">
            <div class="list-row" style="padding-left: 0; padding-right: 0">
              <span class="small muted">{{ orderDetail.shipment.expressCompany || '快递' }}</span>
              <span style="flex: 1; text-align: right; font-size: 13px">{{ orderDetail.shipment.expressNo || '—' }}</span>
            </div>
            <div
              v-for="(trace, index) in parseTraces(orderDetail.shipment.traces)"
              :key="index"
              style="padding: 8px 0; border-top: 1px solid var(--line)"
            >
              <div class="small muted">{{ traceTime(trace) }}</div>
              <div style="font-size: 13px">
                <span v-if="traceStatus(trace)" class="tag" style="margin-right: 6px">{{ traceStatus(trace) }}</span>
                {{ traceText(trace) }}
              </div>
            </div>
            <div v-if="!parseTraces(orderDetail.shipment.traces).length" class="small muted" style="padding: 6px 0">
              暂无物流轨迹
            </div>
          </template>
          <div v-else class="empty" style="padding: 18px 0">暂无物流信息，请联系客服</div>

          <div style="display: flex; gap: 8px; margin-top: 14px">
            <button
              v-if="orderDetail.status === 'PENDING_PAY'"
              class="btn btn-primary"
              type="button"
              style="flex: 1"
              @click="payOrder(orderDetail)"
            >
              去支付
            </button>
            <button
              v-if="orderDetail.status === 'SHIPPED'"
              class="btn btn-primary"
              type="button"
              style="flex: 1"
              @click="confirmOrder(orderDetail)"
            >
              确认收货
            </button>
          </div>
        </template>
      </div>
    </div>

    <div v-if="panel" class="sheet-mask" @click.self="panel = ''">
      <div class="sheet">
        <div class="sheet-head">
          <h3>
            {{
              panel === 'points'
                ? '积分明细'
                : panel === 'coupons'
                  ? '我的优惠券'
                  : panel === 'favorites'
                    ? '我的收藏'
                    : panel === 'addresses'
                      ? '收货地址'
                      : panel === 'cart'
                        ? '购物车'
                        : panel === 'size'
                          ? '尺码档案'
                          : '会员服务协议'
            }}
          </h3>
          <button class="sheet-close" type="button" @click="panel = ''">关闭</button>
        </div>

        <template v-if="panel === 'points'">
          <div v-for="log in points" :key="log.id" class="list-row" style="padding-left: 0; padding-right: 0">
            <div style="flex: 1">
              <div style="font-size: 13px">{{ log.remark || log.type }}</div>
              <div class="small muted">{{ dateTime(log.createdAt) }}</div>
            </div>
            <div class="serif" :style="{ color: Number(log.points) > 0 ? 'var(--success)' : 'var(--danger)' }">
              {{ Number(log.points) > 0 ? '+' : '' }}{{ log.points }}
            </div>
          </div>
          <div v-if="!points.length" class="empty" style="padding: 24px 0">暂无积分记录</div>
        </template>

        <template v-if="panel === 'coupons'">
          <div v-for="coupon in coupons" :key="coupon.id" class="card card-pad" style="margin-bottom: 10px; box-shadow: none">
            <div style="display: flex; justify-content: space-between; align-items: center">
              <div>
                <div class="serif" style="font-size: 18px">{{ coupon.template?.name || '品牌优惠券' }}</div>
                <div class="small muted" style="margin-top: 4px">
                  {{ couponThreshold(coupon.template) }} · 至 {{ dateTime(coupon.template?.endAt) }}
                </div>
              </div>
              <div class="serif" style="font-size: 24px">{{ couponValue(coupon.template) }}</div>
            </div>
            <div class="small" style="margin-top: 8px; color: var(--warm)">
              {{ coupon.status === 'UNUSED' ? '未使用' : coupon.status === 'USED' ? '已使用' : '已过期' }}
            </div>
          </div>
          <div v-if="!coupons.length" class="empty" style="padding: 24px 0">暂无可用优惠券</div>
        </template>

        <template v-if="panel === 'favorites'">
          <div v-for="item in favorites" :key="item.id" class="list-row" style="padding-left: 0; padding-right: 0">
            <div style="flex: 1">
              <div style="font-size: 13px">{{ item.name }}</div>
              <div class="small muted">{{ item.spuNo }} · ¥{{ money(item.priceLow) }}</div>
            </div>
            <button class="chip" type="button" @click="router.push('/product/' + item.spuId)">查看</button>
            <button class="chip" type="button" @click="removeFavorite(item)">移除</button>
          </div>
          <div v-if="!favorites.length" class="empty" style="padding: 24px 0">还没有收藏</div>
        </template>

        <template v-if="panel === 'addresses'">
          <div v-for="addr in addresses" :key="addr.id" class="card card-pad" style="margin-bottom: 10px; box-shadow: none">
            <div style="display: flex; justify-content: space-between">
              <div style="font-size: 14px">{{ addr.receiver }} <span class="small muted">{{ addr.phone }}</span></div>
              <button class="small" type="button" style="color: var(--danger)" @click="removeAddress(addr)">删除</button>
            </div>
            <div class="small muted" style="margin-top: 4px">
              {{ addr.province }}{{ addr.city }}{{ addr.district }}{{ addr.detail }}
            </div>
          </div>
          <div class="divider"></div>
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
          <button class="btn btn-primary btn-block" type="button" @click="saveAddress">保存地址</button>
        </template>

        <template v-if="panel === 'cart'">
          <div v-for="item in cart" :key="item.id" class="list-row" style="padding-left: 0; padding-right: 0">
            <img
              :src="item.imageUrl || pic('folded cotton socks on warm linen')"
              alt="商品"
              style="width: 56px; height: 68px; object-fit: cover; border-radius: 8px"
            />
            <div style="flex: 1; min-width: 0">
              <div style="font-size: 13px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap">{{ item.spuName }}</div>
              <div class="small muted">{{ item.skuCode }} · ¥{{ money(item.retailPrice) }}</div>
            </div>
            <div style="display: flex; align-items: center; gap: 6px">
              <button class="chip" type="button" @click="changeCartQty(item, -1)">−</button>
              <span class="small">{{ item.qty }}</span>
              <button class="chip" type="button" @click="changeCartQty(item, 1)">＋</button>
            </div>
          </div>
          <div v-if="!cart.length" class="empty" style="padding: 24px 0">购物车是空的</div>
          <button v-else class="btn btn-primary btn-block" type="button" style="margin-top: 12px" @click="checkoutCart">去结算</button>
        </template>

        <template v-if="panel === 'size'">
          <p class="small muted" style="margin-top: 0">
            记住脚长与鞋码，下次选码更准确。数据仅用于尺码推荐，可随时修改。
          </p>
          <div class="form-row">
            <div class="field"><label>脚长 cm</label><input v-model="sizeForm.footLength" type="number" placeholder="如 24.5" /></div>
            <div class="field"><label>日常鞋码</label><input v-model="sizeForm.shoeSize" type="number" placeholder="如 39" /></div>
          </div>
          <button class="btn btn-primary btn-block" type="button" @click="saveSize">保存档案</button>
        </template>

        <template v-if="panel === 'agreement'">
          <div class="small" style="line-height: 2; color: var(--ink-2)">
            <p>一、会员服务：孔雀鸟为注册会员提供商品选购、订单管理、积分与优惠券等权益，会员信息按隐私政策加密存储。</p>
            <p>二、订单与支付：订单提交后请在 30 分钟内完成支付；演示环境使用模拟支付，不产生真实扣款。</p>
            <p>三、退换货：自签收之日起 7 天内支持无理由退换（不影响二次销售）；质量问题由品牌承担来回运费。</p>
            <p>四、积分规则：积分可在结算时抵扣，具体抵扣比例以结算页展示为准；退货后积分按规则退回。</p>
            <p>五、合规说明：商品纤维含量、安全类别、执行标准以吊牌与详情页标识为准，功效宣称均有检测报告编号。</p>
          </div>
        </template>
      </div>
    </div>

    <TabBar />
  </div>
</template>
