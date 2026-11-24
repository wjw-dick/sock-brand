const api = require('../../utils/api')
const { hasToken, getUser, clearLogin } = require('../../utils/request')

Page({
  data: {
    user: {},
    stats: {
      pendingPick: 0,
      picking: 0,
      packed: 0,
      returnQc: 0,
      checkPending: 0
    },
    loading: true,
    weak: false
  },

  onShow() {
    if (!hasToken()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.setData({ user: getUser() || {}, weak: getApp().globalData.weakNetwork })
    this.load()
  },

  onPullDownRefresh() {
    this.load().then(() => wx.stopPullDownRefresh())
  },

  load() {
    this.setData({ loading: true })
    return api.fulfill.workbench()
      .then((data) => {
        this.setData({ stats: Object.assign({}, this.data.stats, data || {}), loading: false })
      })
      .catch(() => this.setData({ loading: false }))
  },

  goPick(e) {
    const status = e.currentTarget.dataset.status || ''
    wx.navigateTo({ url: '/pages/pick/list?status=' + status })
  },

  goPack() {
    wx.navigateTo({ url: '/pages/pack/pack' })
  },

  goReturn() {
    wx.navigateTo({ url: '/pages/return/list' })
  },

  goCheck() {
    wx.navigateTo({ url: '/pages/check/list' })
  },

  logout() {
    wx.showModal({
      title: '退出登录',
      content: '确定退出仓储账号吗？',
      success: (res) => {
        if (res.confirm) {
          clearLogin()
          wx.reLaunch({ url: '/pages/login/login' })
        }
      }
    })
  }
})
