const api = require('../../utils/api')

Page({
  data: {
    orderId: 0,
    reasons: [
      { value: 'SIZE', label: '尺码不合适' },
      { value: 'COLOR', label: '色差问题' },
      { value: 'QUALITY', label: '质量问题' },
      { value: 'WRONG', label: '发错货' }
    ],
    selected: 'SIZE',
    desc: '',
    submitting: false
  },

  onLoad(options) {
    this.setData({ orderId: Number(options.id || 0) })
  },

  choose(e) {
    this.setData({ selected: e.currentTarget.dataset.value })
  },

  onDesc(e) {
    this.setData({ desc: e.detail.value })
  },

  submit() {
    if (!this.data.orderId) {
      wx.showToast({ title: '缺少订单信息', icon: 'none' })
      return
    }
    if (this.data.submitting) {
      return
    }
    const reason = this.data.reasons.find((r) => r.value === this.data.selected)
    this.setData({ submitting: true })
    api.order.refund(this.data.orderId, {
      reasonCategory: this.data.selected,
      reason: this.data.desc || (reason ? reason.label : '售后申请'),
      type: 'REFUND_ONLY'
    })
      .then(() => {
        wx.showToast({ title: '售后申请已提交', icon: 'success' })
        setTimeout(() => wx.navigateBack(), 700)
      })
      .catch(() => this.setData({ submitting: false }))
  }
})
