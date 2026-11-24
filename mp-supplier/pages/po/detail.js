const api = require('../../utils/api')
const { money, date, poStatus } = require('../../utils/format')

Page({
  data: {
    id: 0,
    loading: true,
    po: null,
    items: [],
    statusText: '',
    total: '0.00',
    showReject: false,
    reason: ''
  },

  onLoad(options) {
    this.setData({ id: Number(options.id || 0) })
    this.load()
  },

  load() {
    this.setData({ loading: true })
    return api.supplier.poPage({ page: 1, size: 200 })
      .then((data) => {
        const row = (data.list || []).find((r) => Number((r.po || {}).id) === Number(this.data.id))
        if (!row) {
          this.setData({ loading: false })
          return
        }
        const po = row.po || {}
        this.setData({
          po,
          statusText: poStatus(po.status),
          total: money(po.totalAmount),
          items: (row.items || []).map((i) => ({
            id: i.id,
            itemName: i.itemName,
            spec: i.spec,
            qty: i.qty,
            unitPrice: money(i.unitPrice),
            amount: money(i.amount)
          })),
          loading: false
        })
      })
      .catch(() => this.setData({ loading: false }))
  },

  accept() {
    api.supplier.accept(this.data.id)
      .then(() => {
        wx.showToast({ title: '已接单', icon: 'success' })
        this.load()
      })
      .catch(() => {})
  },

  openReject() {
    this.setData({ showReject: true, reason: '' })
  },

  closeReject() {
    this.setData({ showReject: false })
  },

  onReason(e) {
    this.setData({ reason: e.detail.value })
  },

  submitReject() {
    if (!this.data.reason) {
      wx.showToast({ title: '请填写拒单原因', icon: 'none' })
      return
    }
    api.supplier.reject(this.data.id, this.data.reason)
      .then(() => {
        wx.showToast({ title: '已拒单', icon: 'success' })
        this.setData({ showReject: false })
        this.load()
      })
      .catch(() => {})
  },

  ship() {
    wx.showModal({
      title: '确认发货',
      content: '确认本供货单已备货并发出？',
      success: (res) => {
        if (res.confirm) {
          api.supplier.ship(this.data.id)
            .then(() => {
              wx.showToast({ title: '已发货', icon: 'success' })
              this.load()
            })
            .catch(() => {})
        }
      }
    })
  },

  noop() {}
})
