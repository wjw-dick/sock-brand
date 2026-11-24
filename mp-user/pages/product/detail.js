const api = require('../../utils/api')
const { pic, imgUrl } = require('../../utils/image')
const { hasToken } = require('../../utils/request')
const { money } = require('../../utils/format')

Page({
  data: {
    loading: true,
    spuId: 0,
    product: null,
    images: [],
    activeImage: '',
    colors: [],
    sizes: [],
    skus: [],
    colorId: null,
    sizeId: null,
    activeSku: null,
    qty: 1,
    favorite: false,
    showSize: false,
    footLength: '',
    shoeSize: '',
    sizeResult: null,
    fiberText: '',
    defaultPrice: '0.00'
  },

  onLoad(options) {
    const spuId = Number(options.id || options.spuId || 0)
    if (options.inviteCode) {
      wx.setStorageSync('sock_invite', options.inviteCode)
    }
    this.setData({ spuId })
    this.load()
  },

  load() {
    this.setData({ loading: true })
    api.mall.product(this.data.spuId)
      .then((data) => {
        const fallback = pic('premium combed cotton socks folded on warm linen, minimal studio, soft shadow')
        const images = (data.images || []).map((i) => i.url).filter(Boolean).map((url) => imgUrl(url, fallback))
        const fibers = (data.fibers || []).map((f) => f.fiberName + ' ' + Number(f.percent) + '%').join(' / ')
        const colors = (data.colors || []).map((c) => ({ id: c.id, colorName: c.colorName, rgb: c.rgb || '#d8c9b8' }))
        const sizes = data.sizes || []
        const skus = data.skus || []
        const firstColor = colors.length ? Number(colors[0].id) : null
        const prices = skus.map((s) => Number(s.retailPrice || 0)).filter((p) => p > 0)
        const defaultPrice = prices.length ? money(Math.min.apply(null, prices)) : '0.00'
        wx.setNavigationBarTitle({ title: data.name || '商品详情' })
        this.setData({
          product: data,
          images: images.length ? images : [fallback],
          activeImage: images.length ? images[0] : fallback,
          colors,
          sizes,
          skus,
          colorId: firstColor,
          fiberText: fibers || data.material || '以商品吊牌标注为准',
          defaultPrice,
          sizeId: null,
          loading: false
        })
        this.refreshSku()
        this.checkFavorite()
      })
      .catch(() => this.setData({ loading: false }))
  },

  checkFavorite() {
    if (!hasToken()) {
      return
    }
    api.member.favorites()
      .then((list) => {
        const favorite = (list || []).some((f) => Number(f.spuId) === Number(this.data.spuId))
        this.setData({ favorite })
      })
      .catch(() => {})
  },

  refreshSku() {
    const { skus, colorId, sizeId } = this.data
    const activeSku = skus.find((s) => Number(s.colorId) === Number(colorId) && Number(s.sizeId) === Number(sizeId)) || null
    this.setData({ activeSku })
  },

  sizeAvailable(size) {
    const { skus, colorId } = this.data
    return skus.some((s) => Number(s.sizeId) === Number(size.id) && Number(s.colorId) === Number(colorId) && Number(s.available) > 0)
  },

  onSwiper(e) {
    this.setData({ activeImage: this.data.images[e.detail.current] })
  },

  chooseThumb(e) {
    this.setData({ activeImage: e.currentTarget.dataset.url })
  },

  chooseColor(e) {
    const colorId = Number(e.currentTarget.dataset.id)
    const product = this.data.product || {}
    const matched = (product.images || []).find((i) => Number(i.colorId) === colorId)
    this.setData({ colorId, sizeId: null, activeSku: null })
    if (matched && matched.url) {
      this.setData({ activeImage: imgUrl(matched.url) })
    }
  },

  chooseSize(e) {
    const index = Number(e.currentTarget.dataset.index)
    const size = this.data.sizes[index]
    if (!this.sizeAvailable(size)) {
      wx.showToast({ title: '该尺码无货，可尝试相邻尺码', icon: 'none' })
      return
    }
    this.setData({ sizeId: Number(size.id) })
    this.refreshSku()
  },

  minus() {
    this.setData({ qty: Math.max(1, this.data.qty - 1) })
  },

  plus() {
    this.setData({ qty: this.data.qty + 1 })
  },

  openSize() {
    this.setData({ showSize: true })
  },

  closeSize() {
    this.setData({ showSize: false })
  },

  onFoot(e) {
    this.setData({ footLength: e.detail.value })
  },

  onShoe(e) {
    this.setData({ shoeSize: e.detail.value })
  },

  recommend() {
    if (!this.data.footLength && !this.data.shoeSize) {
      wx.showToast({ title: '请填写脚长或鞋码', icon: 'none' })
      return
    }
    api.mall.sizeRecommend({
      footLength: this.data.footLength ? Number(this.data.footLength) : undefined,
      shoeSize: this.data.shoeSize ? Number(this.data.shoeSize) : undefined
    })
      .then((res) => {
        this.setData({ sizeResult: res })
        const name = res && res.recommended ? res.recommended.sizeName : ''
        const index = this.data.sizes.findIndex((s) => s.sizeName === name)
        if (index >= 0) {
          const size = this.data.sizes[index]
          if (this.sizeAvailable(size)) {
            this.setData({ sizeId: Number(size.id) })
            this.refreshSku()
          }
        }
      })
      .catch(() => {})
  },

  requireLogin() {
    if (hasToken()) {
      return true
    }
    wx.navigateTo({ url: '/pages/login/login?redirect=' + encodeURIComponent('/pages/product/detail?id=' + this.data.spuId) })
    return false
  },

  addCart() {
    if (!this.requireLogin()) {
      return
    }
    if (!this.ensureSku()) {
      return
    }
    api.member.addCart({ skuId: Number(this.data.activeSku.id), qty: this.data.qty })
      .then(() => wx.showToast({ title: '已加入购物车', icon: 'success' }))
      .catch(() => {})
  },

  buyNow() {
    if (!this.requireLogin()) {
      return
    }
    if (!this.ensureSku()) {
      return
    }
    wx.setStorageSync('checkout_sku', {
      spuId: this.data.spuId,
      skuId: this.data.activeSku.id,
      qty: this.data.qty,
      name: this.data.product.name,
      image: this.data.images[0],
      spec: this.data.activeSku.colorName + ' · ' + this.data.activeSku.sizeName,
      price: this.data.activeSku.retailPrice
    })
    wx.navigateTo({
      url: '/pages/checkout/checkout?skuId=' + this.data.activeSku.id + '&spuId=' + this.data.spuId + '&qty=' + this.data.qty
    })
  },

  ensureSku() {
    const { activeSku } = this.data
    if (!activeSku) {
      wx.showToast({ title: '请先选择颜色与尺码', icon: 'none' })
      return false
    }
    if (Number(activeSku.available) <= 0) {
      wx.showToast({ title: '该尺码暂时无货', icon: 'none' })
      return false
    }
    return true
  },

  toggleFavorite() {
    if (!this.requireLogin()) {
      return
    }
    const id = this.data.spuId
    if (this.data.favorite) {
      api.member.removeFavorite(id)
        .then(() => this.setData({ favorite: false, 'product.favorite': false }))
        .catch(() => {})
    } else {
      api.member.addFavorite(id)
        .then(() => this.setData({ favorite: true }))
        .catch(() => {})
    }
  },

  onShareAppMessage() {
    const p = this.data.product || {}
    return {
      title: p.name || '孔雀鸟好袜',
      path: '/pages/product/detail?id=' + this.data.spuId + '&inviteCode=' + wx.getStorageSync('sock_invite')
    }
  },

  noop() {}
})
