const api = require('../../utils/api')
const { money, date, settlementStatus } = require('../../utils/format')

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
    return api.channel.settlementPage({ page: 1, size: 50 })
      .then((data) => {
        this.setData({
          list: (data.list || []).map((s) => ({
            id: s.id,
            settlementNo: s.settlementNo,
            period: s.period,
            amount: money(s.amount),
            status: s.status,
            statusText: settlementStatus(s.status),
            confirmedAt: date(s.confirmedAt),
            createdAt: date(s.createdAt)
          })),
          loading: false
        })
      })
      .catch(() => this.setData({ loading: false }))
  },

  confirm(e) {
    const id = Number(e.currentTarget.dataset.id)
    wx.showModal({
      title: '确认对账',
      content: '确认该期佣金与结算金额一致？确认后进入打款流程。',
      success: (res) => {
        if (res.confirm) {
          api.channel.confirmSettlement(id)
            .then(() => {
              wx.showToast({ title: '已确认', icon: 'success' })
              this.load()
            })
            .catch(() => {})
        }
      }
    })
  }
})
