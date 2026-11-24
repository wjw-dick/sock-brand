const api = require('../../utils/api')
const { pic, imgUrl } = require('../../utils/image')
const { money, date, orderStatus } = require('../../utils/format')

Page({
  data: {
    id: 0,
    loading: true,
    order: null,
    items: [],
    statusText: '',
    totalText: '0.00',
    discountText: '0.00',
    freightText: '0.00',
    payableText: '0.00',
    createdAt: ''
  },

  onLoad(options) {
    this.setData({ id: Number(options.id || 0) })
  },

  onShow() {
    if (this.data.id) {
      this.load()
    }
  },

  load() {
    this.setData({ loading: true })
    api.order.detail(this.data.id)
      .then((order) => {
        const items = (order.items || []).map((i) => ({
          id: i.id,
          name: i.spuName,
          image: imgUrl(i.imageUrl, pic('folded cotton socks on warm linen')),
          spec: (i.colorName || '-') + ' · ' + (i.sizeName || '-'),
          qty: i.qty,
          priceText: money(i.price),
          spuId: i.spuId
        }))
        this.setData({
          order,
          items,
          statusText: orderStatus(order.status),
          totalText: money(order.totalAmount),
          discountText: money(order.discountAmount),
          freightText: money(order.freightAmount),
          payableText: money(order.payableAmount),
          createdAt: date(order.createdAt),
          loading: false
        })
      })
      .catch(() => this.setData({ loading: false }))
  },

  pay() {
    wx.showModal({
      title: '模拟微信支付',
      content: '演示环境将调用订单支付接口模拟支付成功。',
      success: (res) => {
        if (res.confirm) {
          api.order.pay(this.data.id)
            .then(() => {
              wx.showToast({ title: '支付成功', icon: 'success' })
              this.load()
            })
            .catch(() => {})
        }
      }
    })
  },

  cancel() {
    wx.showModal({
      title: '取消订单',
      content: '确定取消该订单吗？',
      success: (res) => {
        if (res.confirm) {
          api.order.cancel(this.data.id)
            .then(() => {
              wx.showToast({ title: '订单已取消', icon: 'none' })
              this.load()
            })
            .catch(() => {})
        }
      }
    })
  },

  confirm() {
    wx.showModal({
      title: '确认收货',
      content: '确认已收到商品？',
      success: (res) => {
        if (res.confirm) {
          api.order.confirm(this.data.id)
            .then(() => {
              wx.showToast({ title: '已确认收货', icon: 'success' })
              this.load()
            })
            .catch(() => {})
        }
      }
    })
  },

  goLogistics() {
    wx.navigateTo({ url: '/pages/logistics/logistics?id=' + this.data.id })
  },

  goAftersale() {
    wx.navigateTo({ url: '/pages/aftersale/aftersale?id=' + this.data.id })
  },

  goProduct(e) {
    wx.navigateTo({ url: '/pages/product/detail?id=' + e.currentTarget.dataset.spuId })
  }
})
