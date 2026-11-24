const api = require('../../utils/api')
const { money, date, reconStatus } = require('../../utils/format')

Page({
  data: {
    list: [],
    loading: true,
    showDispute: false,
    disputeId: 0,
    reason: ''
  },

  onShow() {
    this.load()
  },

  onPullDownRefresh() {
    this.load().then(() => wx.stopPullDownRefresh())
  },

  load() {
    this.setData({ loading: true })
    return api.supplier.reconciliationPage({ page: 1, size: 50 })
      .then((data) => {
        this.setData({
          list: (data.list || []).map((r) => ({
            id: r.id,
            reconciliationNo: r.reconciliationNo,
            period: r.period,
            amount: money(r.amount),
            status: r.status,
            statusText: reconStatus(r.status),
            disputeReason: r.disputeReason,
            createdAt: date(r.createdAt)
          })),
          loading: false
        })
      })
      .catch(() => this.setData({ loading: false }))
  },

  openDispute(e) {
    this.setData({ showDispute: true, disputeId: Number(e.currentTarget.dataset.id), reason: '' })
  },

  closeDispute() {
    this.setData({ showDispute: false })
  },

  onReason(e) {
    this.setData({ reason: e.detail.value })
  },

  submitDispute() {
    if (!this.data.reason) {
      wx.showToast({ title: '请填写差异说明', icon: 'none' })
      return
    }
    api.supplier.dispute(this.data.disputeId, this.data.reason)
      .then(() => {
        wx.showToast({ title: '申诉已提交', icon: 'success' })
        this.setData({ showDispute: false })
        this.load()
      })
      .catch(() => {})
  },

  noop() {}
})
