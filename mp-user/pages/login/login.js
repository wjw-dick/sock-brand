const { pic } = require('../../utils/image')
const api = require('../../utils/api')
const { saveLogin } = require('../../utils/request')

Page({
  data: {
    phone: '13800138000',
    code: '123456',
    loading: false,
    redirect: '',
    loginImg: pic('premium sock gift box with kraft paper and ribbon, warm beige background, editorial still life', 'landscape_4_3')
  },

  onLoad(options) {
    this.setData({ redirect: options.redirect ? decodeURIComponent(options.redirect) : '' })
  },

  onPhone(e) {
    this.setData({ phone: e.detail.value })
  },

  onCode(e) {
    this.setData({ code: e.detail.value })
  },

  login() {
    if (this.data.loading) {
      return
    }
    if (!this.data.phone) {
      wx.showToast({ title: '请输入手机号', icon: 'none' })
      return
    }
    this.setData({ loading: true })
    api.member.login({
      tenantCode: 'demo',
      phone: this.data.phone,
      code: this.data.code || '123456'
    })
      .then((data) => {
        saveLogin(data)
        wx.showToast({ title: '登录成功', icon: 'success' })
        setTimeout(() => {
          const pages = getCurrentPages()
          if (this.data.redirect) {
            wx.redirectTo({
              url: this.data.redirect,
              fail: () => wx.switchTab({ url: '/pages/mine/mine' })
            })
          } else if (pages.length > 1) {
            wx.navigateBack()
          } else {
            wx.switchTab({ url: '/pages/mine/mine' })
          }
        }, 600)
      })
      .catch(() => {})
      .then(() => this.setData({ loading: false }))
  }
})
