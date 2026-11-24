const api = require('../../utils/api')
const { pic, imgUrl } = require('../../utils/image')
const { hasToken } = require('../../utils/request')
const { money } = require('../../utils/format')

Page({
  data: {
    mode: 'sku',
    skuId: 0,
    spuId: 0,
    qty: 1,
    items: [],
    addresses: [],
    addressIndex: -1,
    coupons: [],
    couponIndex: -1,
    couponText: '不使用优惠券',
    usePoints: false,
    points: 0,
    remark: '',
    totalText: '0.00',
    submitting: false,
    showCoupons: false
  },

  onLoad(options) {
    const sku = wx.getStorageSync('checkout_sku') || {}
    this.setData({
      mode: options.mode || 'sku',
      skuId: Number(options.skuId || sku.skuId || 0),
      spuId: Number(options.spuId || sku.spuId || 0),
      qty: Number(options.qty || sku.qty || 1)
    })
  },

  onShow() {
    if (!hasToken()) {
      wx.navigateTo({ url: '/pages/login/login' })
      return
    }
    this.loadAddresses()
    this.loadItems()
    this.loadCoupons()
  },

  loadAddresses() {
    api.member.addresses()
      .then((list) => {
        const addresses = list || []
        let index = addresses.findIndex((a) => Number(a.isDefault) === 1)
        if (index < 0 && addresses.length) {
          index = 0
        }
        this.setData({ addresses, addressIndex: index })
      })
      .catch(() => {})
  },

  loadItems() {
    if (this.data.mode === 'cart') {
      const ids = wx.getStorageSync('checkout_cart_ids') || []
      api.member.cart()
        .then((list) => {
          const items = (list || [])
            .filter((c) => !ids.length || ids.indexOf(c.skuId) >= 0)
            .map((c) => ({
              skuId: c.skuId,
              name: c.spuName,
              image: imgUrl(c.imageUrl, pic('folded cotton socks on warm linen')),
              spec: c.skuCode,
              price: c.retailPrice,
              priceText: money(c.retailPrice),
              qty: c.qty
            }))
          this.setData({ items })
          this.calc()
        })
        .catch(() => {})
      return
    }

    const cached = wx.getStorageSync('checkout_sku') || {}
    if (cached.skuId) {
      this.setData({
        items: [{
          skuId: cached.skuId,
          name: cached.name,
          image: imgUrl(cached.image, pic('folded cotton socks on warm linen')),
          spec: cached.spec || '',
          price: cached.price,
          priceText: money(cached.price),
          qty: Number(this.data.qty)
        }]
      })
      this.calc()
      return
    }

    if (!this.data.spuId) {
      return
    }
    api.mall.product(this.data.spuId)
      .then((p) => {
        const sku = (p.skus || []).find((s) => Number(s.id) === Number(this.data.skuId)) || (p.skus || [])[0]
        if (!sku) {
          return
        }
        const fallback = pic('folded cotton socks on warm linen')
        const images = (p.images || []).map((i) => imgUrl(i.url, fallback)).filter(Boolean)
        this.setData({
          items: [{
            skuId: sku.id,
            name: p.name,
            image: images[0] || fallback,
            spec: sku.colorName + ' · ' + sku.sizeName,
            price: sku.retailPrice,
            priceText: money(sku.retailPrice),
            qty: Number(this.data.qty)
          }]
        })
        this.calc()
      })
      .catch(() => {})
  },

  loadCoupons() {
    api.member.profile()
      .then((p) => this.setData({ points: p.points || 0 }))
      .catch(() => {})
    api.member.coupons()
      .then((list) => {
        const coupons = (list || [])
          .filter((c) => c.status === 'UNUSED' && c.template)
          .map((c) => ({
            id: c.id,
            name: c.template.name,
            amount: money(c.template.discountAmount),
            threshold: money(c.template.thresholdAmount)
          }))
        this.setData({ coupons })
      })
      .catch(() => {})
  },

  calc() {
    const total = this.data.items.reduce((sum, i) => sum + Number(i.price || 0) * Number(i.qty || 0), 0)
    this.setData({ totalText: money(total) })
  },

  chooseAddress(e) {
    this.setData({ addressIndex: Number(e.currentTarget.dataset.index) })
  },

  addAddress() {
    wx.navigateTo({ url: '/pages/address/address' })
  },

  openCoupons() {
    this.setData({ showCoupons: true })
  },

  closeCoupons() {
    this.setData({ showCoupons: false })
  },

  pickCoupon(e) {
    const index = Number(e.currentTarget.dataset.index)
    const coupon = this.data.coupons[index]
    this.setData({
      couponIndex: index,
      couponText: coupon ? (coupon.name + ' · 减 ¥' + coupon.amount) : '不使用优惠券',
      showCoupons: false
    })
  },

  clearCoupon() {
    this.setData({ couponIndex: -1, couponText: '不使用优惠券', showCoupons: false })
  },

  togglePoints() {
    this.setData({ usePoints: !this.data.usePoints })
  },

  onRemark(e) {
    this.setData({ remark: e.detail.value })
  },

  submit() {
    if (this.data.submitting) {
      return
    }
    const addr = this.data.addresses[this.data.addressIndex]
    if (!addr) {
      wx.showToast({ title: '请先添加收货地址', icon: 'none' })
      return
    }
    if (!this.data.items.length) {
      wx.showToast({ title: '没有可结算的商品', icon: 'none' })
      return
    }
    const coupon = this.data.coupons[this.data.couponIndex]
    this.setData({ submitting: true })
    api.order.create({
      items: this.data.items.map((i) => ({ skuId: Number(i.skuId), qty: Number(i.qty) })),
      receiverName: addr.receiver,
      receiverPhone: addr.phone,
      receiverAddress: (addr.province || '') + (addr.city || '') + (addr.district || '') + (addr.detail || ''),
      province: addr.province,
      city: addr.city,
      district: addr.district,
      couponId: coupon ? coupon.id : undefined,
      usePoints: this.data.usePoints ? this.data.points : 0,
      remark: this.data.remark,
      inviteCode: wx.getStorageSync('sock_invite') || undefined
    })
      .then((order) => {
        const orderId = order.id || order.orderId
        wx.removeStorageSync('checkout_cart_ids')
        wx.removeStorageSync('checkout_sku')
        this.setData({ submitting: false })
        wx.showModal({
          title: '模拟微信支付',
          content: '演示环境将调用订单支付接口模拟支付成功，不会产生真实扣款。',
          confirmText: '确认支付',
          cancelText: '稍后支付',
          success: (res) => {
            if (res.confirm) {
              api.order.pay(orderId)
                .then(() => {
                  wx.showToast({ title: '支付成功', icon: 'success' })
                  setTimeout(() => {
                    wx.redirectTo({ url: '/pages/order/detail?id=' + orderId })
                  }, 500)
                })
                .catch(() => {
                  wx.redirectTo({ url: '/pages/order/detail?id=' + orderId })
                })
            } else {
              wx.redirectTo({ url: '/pages/order/list' })
            }
          }
        })
      })
      .catch(() => this.setData({ submitting: false }))
  },

  noop() {}
})
