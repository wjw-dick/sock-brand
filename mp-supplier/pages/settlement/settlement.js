const api = require('../../utils/api')
const { money, date, settleStatus } = require('../../utils/format')

const INVOICE = {
  NONE: '未申请',
  REQUESTED: '已申请开票',
  ISSUED: '已开票',
  RECEIVED: '已收票'
}

Page({
  data: {
    list: [],
    loading: true
  },

  onShow() {
    this.load()
  },

  onPullDownRefresh() {
    this.load().then(() => wx.stopPullDownRefresh())
  },

  load() {
    this.setData({ loading: true })
    return api.supplier.settlementPage({ page: 1, size: 50 })
      .then((data) => {
        this.setData({
          list: (data.list || []).map((s) => ({
            id: s.id,
            settlementNo: s.settlementNo,
            amount: money(s.amount),
            status: s.status,
            statusText: settleStatus(s.status),
            invoiceStatus: s.invoiceStatus || 'NONE',
            invoiceText: INVOICE[s.invoiceStatus] || s.invoiceStatus || '未申请',
            paidAt: date(s.paidAt),
            createdAt: date(s.createdAt)
          })),
          loading: false
        })
      })
      .catch(() => this.setData({ loading: false }))
  },

  requestInvoice(e) {
    const id = Number(e.currentTarget.dataset.id)
    wx.showModal({
      title: '申请开票',
      content: '确认按结算金额申请开具增值税发票？',
      success: (res) => {
        if (res.confirm) {
          api.supplier.invoiceRequest(id)
            .then(() => {
              wx.showToast({ title: '开票申请已提交', icon: 'success' })
              this.load()
            })
            .catch(() => {})
        }
      }
    })
  }
})
