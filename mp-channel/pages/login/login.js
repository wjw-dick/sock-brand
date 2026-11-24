const api = require('../../utils/api')
const { saveLogin } = require('../../utils/request')

Page({
  data: {
    account: 'channel',
    password: '123456',
    loading: false
  },

  onAccount(e) {
    this.setData({ account: e.detail.value })
  },

  onPassword(e) {
    this.setData({ password: e.detail.value })
  },

  login() {
    if (this.data.loading) {
      return
    }
    if (!this.data.account || !this.data.password) {
      wx.showToast({ title: '请输入账号与密码', icon: 'none' })
      return
    }
    this.setData({ loading: true })
    api.auth.login({
      account: this.data.account,
      password: this.data.password,
      userType: 'TENANT',
      tenantCode: 'demo'
    })
      .then((data) => {
        const roles = data.roles || []
        if (roles.indexOf('CHANNEL') < 0 && roles.indexOf('TENANT_ADMIN') < 0) {
          wx.showToast({ title: '该账号无渠道商权限', icon: 'none' })
          this.setData({ loading: false })
          return
        }
        saveLogin(data)
        wx.showToast({ title: '登录成功', icon: 'success' })
        setTimeout(() => wx.reLaunch({ url: '/pages/home/home' }), 500)
      })
      .catch(() => this.setData({ loading: false }))
  }
})
