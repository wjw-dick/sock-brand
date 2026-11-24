const api = require('../../utils/api')
const { money, date, pickStatus } = require('../../utils/format')

Page({
  data: {
    orderId: 0,
    orderInput: '',
    order: null,
    items: [],
    weight: '',
    companies: ['顺丰', '中通', '圆通', '韵达'],
    companyIndex: 0,
    expressNo: '',
    packed: false,
    shipped: false,
    statusText: '',
    payableText: '0.00',
    loading: false
  },

  onLoad(options) {
    const orderId = Number(options.orderId || 0)
    if (orderId) {
      this.setData({ orderId, orderInput: String(orderId) })
      this.loadOrder()
    }
  },

  onOrderId(e) {
    this.setData({ orderInput: e.detail.value })
  },

  queryOrder() {
    const orderId = Number(this.data.orderInput)
    if (!orderId) {
      wx.showToast({ title: '请输入订单 ID', icon: 'none' })
      return
    }
    this.setData({ orderId })
    this.loadOrder()
  },

  loadOrder() {
    this.setData({ loading: true })
    api.order.detail(this.data.orderId)
      .then((order) => {
        const items = (order.items || []).map((i) => ({
          id: i.id,
          name: i.spuName,
          spec: (i.colorName || '-') + ' / ' + (i.sizeName || '-'),
          qty: i.qty
        }))
        this.setData({
          order,
          items,
          statusText: pickStatus(order.status),
          payableText: money(order.payableAmount),
          packed: order.status === 'PACKED' || order.status === 'SHIPPED' || order.status === 'FINISHED',
          shipped: order.status === 'SHIPPED' || order.status === 'FINISHED',
          loading: false
        })
      })
      .catch(() => this.setData({ loading: false }))
  },

  onWeight(e) {
    this.setData({ weight: e.detail.value })
  },

  onExpressNo(e) {
    this.setData({ expressNo: e.detail.value })
  },

  pickCompany(e) {
    this.setData({ companyIndex: Number(e.currentTarget.dataset.index) })
  },

  pack() {
    if (this.data.shipped) {
      wx.showToast({ title: '该订单已发货', icon: 'none' })
      return
    }
    if (!this.data.weight) {
      wx.showToast({ title: '请输入包裹重量', icon: 'none' })
      return
    }
    api.fulfill.pack(this.data.orderId, {
      weight: this.data.weight,
      expressCompany: this.data.companies[this.data.companyIndex],
      expressNo: this.data.expressNo
    })
      .then(() => {
        this.setData({ packed: true })
        wx.showToast({ title: '打包完成', icon: 'success' })
        this.loadOrder()
      })
      .catch(() => {})
  },

  ship() {
    if (this.data.shipped) {
      wx.showToast({ title: '该订单已发货', icon: 'none' })
      return
    }
    wx.showModal({
      title: '确认发货',
      content: '发货后将回传快递单号，确定继续？',
      success: (res) => {
        if (!res.confirm) {
          return
        }
        api.fulfill.ship(this.data.orderId, {
          expressCompany: this.data.companies[this.data.companyIndex],
          expressNo: this.data.expressNo
        })
          .then(() => {
            this.setData({ shipped: true, packed: true })
            wx.showToast({ title: '发货成功', icon: 'success' })
            setTimeout(() => wx.reLaunch({ url: '/pages/workbench/workbench' }), 800)
          })
          .catch(() => {})
      }
    })
  },

  goWorkbench() {
    wx.reLaunch({ url: '/pages/workbench/workbench' })
  }
})
