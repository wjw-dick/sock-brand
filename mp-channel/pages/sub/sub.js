const api = require('../../utils/api')
const { money, date } = require('../../utils/format')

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
    return api.channel.subList()
      .then((list) => {
        this.setData({
          list: (list || []).map((d) => ({
            id: d.id,
            name: d.name || '下级伙伴',
            distributorNo: d.distributorNo,
            phone: d.phone,
            inviteCode: d.inviteCode,
            status: d.status,
            creditLimit: money(d.creditLimit),
            usedCredit: money(d.usedCredit),
            createdAt: date(d.createdAt)
          })),
          loading: false
        })
      })
      .catch(() => this.setData({ loading: false }))
  },

  copyInvite(e) {
    const index = Number(e.currentTarget.dataset.index)
    const item = this.data.list[index]
    if (!item.inviteCode) {
      return
    }
    wx.setClipboardData({
      data: item.inviteCode,
      success: () => wx.showToast({ title: '已复制', icon: 'success' })
    })
  }
})
