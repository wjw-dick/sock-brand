const api = require('../../utils/api')
const { money, date, commissionStatus } = require('../../utils/format')

Page({
  data: {
    summary: { pending: '0.00', withdrawable: '0.00', settled: '0.00', total: '0.00' },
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
    return Promise.all([
      api.channel.commissionSummary().catch(() => ({})),
      api.channel.commissionPage({ page: 1, size: 50 }).catch(() => ({ list: [] }))
    ]).then((res) => {
      const s = res[0] || {}
      const data = res[1] || {}
      this.setData({
        summary: {
          pending: money(s.pending),
          withdrawable: money(s.withdrawable),
          settled: money(s.settled),
          total: money(s.total)
        },
        list: (data.list || []).map((c) => ({
          id: c.id,
          orderNo: c.orderNo,
          amount: money(c.amount),
          status: c.status,
          statusText: commissionStatus(c.status),
          settleAt: date(c.settleAt),
          createdAt: date(c.createdAt)
        })),
        loading: false
      })
    })
  },

  goWithdraw() {
    wx.navigateTo({ url: '/pages/withdraw/withdraw' })
  },

  goSettlement() {
    wx.navigateTo({ url: '/pages/settlement/settlement' })
  }
})
