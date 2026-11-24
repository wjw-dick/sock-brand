const api = require('../../utils/api')
const { pic } = require('../../utils/image')
const { money } = require('../../utils/format')

Page({
  data: {
    item: null,
    skuId: '',
    qty: 1,
    form: {
      receiver: '',
      phone: '',
      province: '',
      city: '',
      district: '',
      detail: '',
      remark: ''
    },
    submitting: false,
    creditText: ''
  },

  onShow() {
    const item = wx.getStorageSync('channel_order_item')
    if (item && item.skuId) {
      this.setData({ item, qty: Number(item.qty || 1) })
    }
    api.channel.profile()
      .then((data) => {
        this.setData({ creditText: money(data.availableCredit) })
      })
      .catch(() => {})
  },

  onQty(e) {
    this.setData({ qty: Number(e.detail.value) || 1 })
  },

  minus() {
    this.setData({ qty: Math.max(1, this.data.qty - 1) })
  },

  plus() {
    this.setData({ qty: this.data.qty + 1 })
  },

  onSkuId(e) {
    this.setData({ skuId: e.detail.value })
  },

  onInput(e) {
    const key = e.currentTarget.dataset.key
    this.setData({ ['form.' + key]: e.detail.value })
  },

  submit() {
    if (this.data.submitting) {
      return
    }
    const f = this.data.form
    if (!f.receiver || !f.phone || !f.detail) {
      wx.showToast({ title: '请填写客户收货人、手机号与详细地址', icon: 'none' })
      return
    }
    const skuId = this.data.item ? this.data.item.skuId : Number(this.data.skuId)
    if (!skuId) {
      wx.showToast({ title: '请选择商品或填写 SKU ID', icon: 'none' })
      return
    }
    this.setData({ submitting: true })
    api.channel.createOrder({
      items: [{ skuId: Number(skuId), qty: this.data.qty }],
      receiverName: f.receiver,
      receiverPhone: f.phone,
      receiverAddress: (f.province || '') + (f.city || '') + (f.district || '') + (f.detail || ''),
      province: f.province,
      city: f.city,
      district: f.district,
      remark: f.remark,
      source: 'CHANNEL'
    })
      .then((order) => {
        wx.removeStorageSync('channel_order_item')
        const orderId = order.id || order.orderId
        wx.showModal({
          title: '报单成功',
          content: '订单号 ' + (order.orderNo || '') + '，应付 ¥' + money(order.payableAmount) + '，由工厂直接发出。',
          showCancel: false,
          success: () => {
            wx.redirectTo({ url: '/pages/order/detail?id=' + orderId })
          }
        })
      })
      .catch(() => this.setData({ submitting: false }))
  }
})
