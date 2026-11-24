const api = require('../../utils/api')
const { money, date } = require('../../utils/format')

Page({
  data: {
    coupons: [],
    loading: true
  },

  onShow() {
    api.member.coupons()
      .then((list) => {
        this.setData({
          coupons: (list || []).map((c) => ({
            id: c.id,
            name: c.template ? c.template.name : '品牌优惠券',
            amount: money(c.template ? c.template.discountAmount : 0),
            threshold: money(c.template ? c.template.thresholdAmount : 0),
            endAt: date(c.template ? c.template.endAt : null),
            statusText: c.status === 'UNUSED' ? '未使用' : c.status === 'USED' ? '已使用' : '已过期',
            usable: c.status === 'UNUSED'
          })),
          loading: false
        })
      })
      .catch(() => this.setData({ loading: false }))
  },

  goShopping() {
    wx.switchTab({ url: '/pages/index/index' })
  }
})
