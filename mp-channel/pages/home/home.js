const api = require('../../utils/api')
const { hasToken, getUser, clearLogin } = require('../../utils/request')
const { money } = require('../../utils/format')

Page({
  data: {
    loading: true,
    user: {},
    distributor: {},
    level: {},
    availableCredit: '0.00',
    creditLimit: '0.00',
    commission: { pending: '0.00', withdrawable: '0.00', settled: '0.00', total: '0.00' },
    inviteCode: '',
    promotionUrl: '',
    qrcodeUrl: ''
  },

  onShow() {
    if (!hasToken()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.setData({ user: getUser() || {} })
    this.load()
  },

  onPullDownRefresh() {
    this.load().then(() => wx.stopPullDownRefresh())
  },

  load() {
    this.setData({ loading: true })
    return api.channel.profile()
      .then((data) => {
        const d = data.distributor || {}
        const c = data.commission || {}
        this.setData({
          distributor: d,
          level: data.level || {},
          availableCredit: money(data.availableCredit),
          creditLimit: money(d.creditLimit),
          commission: {
            pending: money(c.pending),
            withdrawable: money(c.withdrawable),
            settled: money(c.settled),
            total: money(c.total)
          },
          inviteCode: d.inviteCode || '',
          promotionUrl: data.promotionUrl || '',
          qrcodeUrl: data.qrcodeUrl || '',
          loading: false
        })
      })
      .catch(() => this.setData({ loading: false }))
  },

  copyInvite() {
    if (!this.data.inviteCode) {
      return
    }
    wx.setClipboardData({
      data: this.data.inviteCode,
      success: () => wx.showToast({ title: '邀请码已复制', icon: 'success' })
    })
  },

  previewQr() {
    if (this.data.qrcodeUrl) {
      wx.previewImage({ urls: [this.data.qrcodeUrl] })
    }
  },

  go(e) {
    const page = e.currentTarget.dataset.page
    if (!page) {
      return
    }
    wx.navigateTo({ url: page })
  },

  logout() {
    wx.showModal({
      title: '退出登录',
      content: '确定退出渠道账号吗？',
      success: (res) => {
        if (res.confirm) {
          clearLogin()
          wx.reLaunch({ url: '/pages/login/login' })
        }
      }
    })
  }
})
