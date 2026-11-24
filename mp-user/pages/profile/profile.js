const api = require('../../utils/api')

Page({
  data: {
    footLength: '',
    shoeSize: '',
    nickname: '',
    saving: false
  },

  onShow() {
    api.member.profile()
      .then((p) => {
        this.setData({
          footLength: p.footLength || '',
          shoeSize: p.shoeSize || '',
          nickname: p.nickname || ''
        })
      })
      .catch(() => {})
  },

  onFoot(e) {
    this.setData({ footLength: e.detail.value })
  },

  onShoe(e) {
    this.setData({ shoeSize: e.detail.value })
  },

  save() {
    this.setData({ saving: true })
    api.member.updateProfile({ footLength: this.data.footLength, shoeSize: this.data.shoeSize })
      .then(() => {
        wx.showToast({ title: '已保存', icon: 'success' })
        this.setData({ saving: false })
      })
      .catch(() => this.setData({ saving: false }))
  }
})
