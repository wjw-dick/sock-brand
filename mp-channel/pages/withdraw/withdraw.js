const api = require('../../utils/api')
const { money, date, withdrawStatus } = require('../../utils/format')

Page({
  data: {
    withdrawable: '0.00',
    amount: '',
    list: [],
    loading: true,
    submitting: false
  },

  onShow() {
    this.load()
  },

  onPullDownRefresh() {
    this.load().then(() => wx.stopPullDownRefresh())
  },

  load() {
    this.setData({ loading: true })
    return Promise.all([
      api.channel.commissionSummary().catch(() => ({})),
      api.channel.withdrawList().catch(() => [])
    ]).then((res) => {
      this.setData({
        withdrawable: money(res[0] && res[0].withdrawable),
        list: (res[1] || []).map((w) => ({
          id: w.id,
          withdrawNo: w.withdrawNo,
          amount: money(w.amount),
          statusText: withdrawStatus(w.status),
          status: w.status,
          createdAt: date(w.createdAt)
        })),
        loading: false
      })
    })
  },

  onAmount(e) {
    this.setData({ amount: e.detail.value })
  },

  all() {
    this.setData({ amount: this.data.withdrawable })
  },

  submit() {
    const amount = Number(this.data.amount)
    if (!amount || amount <= 0) {
      wx.showToast({ title: '请输入提现金额', icon: 'none' })
      return
    }
    if (amount > Number(this.data.withdrawable)) {
      wx.showToast({ title: '超出可提现金额', icon: 'none' })
      return
    }
    this.setData({ submitting: true })
    api.channel.withdraw({ amount })
      .then(() => {
        wx.showToast({ title: '提现申请已提交', icon: 'success' })
        this.setData({ amount: '', submitting: false })
        this.load()
      })
      .catch(() => this.setData({ submitting: false }))
  }
})
