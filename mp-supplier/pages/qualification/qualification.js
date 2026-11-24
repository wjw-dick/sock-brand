const api = require('../../utils/api')
const { date } = require('../../utils/format')

Page({
  data: {
    profile: {},
    licenseUrl: '',
    licenseExpire: '',
    reportUrl: '',
    reportExpire: '',
    saving: false
  },

  onShow() {
    this.load()
  },

  load() {
    api.supplier.profile()
      .then((p) => {
        this.setData({
          profile: p || {},
          licenseUrl: p.licenseUrl || '',
          licenseExpire: p.licenseExpire || '',
          reportUrl: p.reportUrl || '',
          reportExpire: p.reportExpire || ''
        })
      })
      .catch(() => {})
  },

  onInput(e) {
    const key = e.currentTarget.dataset.key
    this.setData({ [key]: e.detail.value })
  },

  save() {
    if (!this.data.licenseUrl || !this.data.licenseExpire) {
      wx.showToast({ title: '请填写营业执照地址与有效期', icon: 'none' })
      return
    }
    this.setData({ saving: true })
    api.supplier.updateQualification({
      licenseUrl: this.data.licenseUrl,
      licenseExpire: this.data.licenseExpire,
      reportUrl: this.data.reportUrl,
      reportExpire: this.data.reportExpire
    })
      .then(() => {
        wx.showToast({ title: '资质已更新', icon: 'success' })
        this.setData({ saving: false })
        this.load()
      })
      .catch(() => this.setData({ saving: false }))
  },

  preview(e) {
    const url = e.currentTarget.dataset.url
    if (url) {
      wx.previewImage({ urls: [url] })
    }
  }
})
