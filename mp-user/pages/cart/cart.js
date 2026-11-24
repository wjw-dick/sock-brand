const api = require('../../utils/api')
const { pic, imgUrl } = require('../../utils/image')
const { hasToken } = require('../../utils/request')
const { money } = require('../../utils/format')

Page({
  data: {
    logged: false,
    loading: false,
    items: [],
    totalText: '0.00',
    selectedCount: 0
  },

  onShow() {
    if (!hasToken()) {
      this.setData({ logged: false, items: [], totalText: '0.00', selectedCount: 0 })
      return
    }
    this.setData({ logged: true })
    this.load()
  },

  onPullDownRefresh() {
    if (hasToken()) {
      this.load().then(() => wx.stopPullDownRefresh())
    } else {
      wx.stopPullDownRefresh()
    }
  },

  load() {
    this.setData({ loading: true })
    return api.member.cart()
      .then((list) => {
        const items = (list || []).map((c) => ({
          id: c.id,
          skuId: c.skuId,
          spuId: c.spuId,
          spuName: c.spuName,
          skuCode: c.skuCode,
          imageUrl: imgUrl(c.imageUrl, pic('folded cotton socks on warm linen, minimal product photo')),
          price: c.retailPrice,
          priceText: money(c.retailPrice),
          qty: c.qty,
          available: c.available,
          selected: true
        }))
        this.setData({ items, loading: false })
        this.calc()
      })
      .catch(() => this.setData({ loading: false }))
  },

  calc() {
    const selected = this.data.items.filter((i) => i.selected)
    const total = selected.reduce((sum, i) => sum + Number(i.price || 0) * Number(i.qty || 0), 0)
    this.setData({
      totalText: money(total),
      selectedCount: selected.reduce((n, i) => n + Number(i.qty || 0), 0)
    })
  },

  toggle(e) {
    const index = Number(e.currentTarget.dataset.index)
    this.setData({ ['items[' + index + '].selected']: !this.data.items[index].selected })
    this.calc()
  },

  toggleAll() {
    const all = this.data.items.every((i) => i.selected)
    const items = this.data.items.map((i) => Object.assign({}, i, { selected: !all }))
    this.setData({ items })
    this.calc()
  },

  changeQty(e) {
    const index = Number(e.currentTarget.dataset.index)
    const delta = Number(e.currentTarget.dataset.delta)
    const item = this.data.items[index]
    const next = Number(item.qty) + delta
    if (next <= 0) {
      this.removeItem(e)
      return
    }
    api.member.updateCart(item.id, { qty: next })
      .then(() => this.load())
      .catch(() => {})
  },

  removeItem(e) {
    const index = Number(e.currentTarget.dataset.index)
    const item = this.data.items[index]
    wx.showModal({
      title: '移除商品',
      content: '确定从购物车移除这件商品吗？',
      success: (res) => {
        if (res.confirm) {
          api.member.removeCart(item.id)
            .then(() => this.load())
            .catch(() => {})
        }
      }
    })
  },

  goDetail(e) {
    wx.navigateTo({ url: '/pages/product/detail?id=' + e.currentTarget.dataset.spuId })
  },

  goLogin() {
    wx.navigateTo({ url: '/pages/login/login' })
  },

  goShopping() {
    wx.switchTab({ url: '/pages/index/index' })
  },

  checkout() {
    if (!this.data.items.some((i) => i.selected)) {
      wx.showToast({ title: '请先选择商品', icon: 'none' })
      return
    }
    wx.setStorageSync('checkout_cart_ids', this.data.items.filter((i) => i.selected).map((i) => i.skuId))
    wx.navigateTo({ url: '/pages/checkout/checkout?mode=cart' })
  }
})
