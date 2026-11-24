const api = require('../../utils/api')
const { returnStatus, qcResult } = require('../../utils/format')

Page({
  data: {
    list: [],
    loading: true,
    showQc: false,
    qcId: 0,
    qcResultValue: 'RESELL',
    qcRemark: '',
    results: [
      { value: 'RESELL', label: '可再售' },
      { value: 'DEGRADE', label: '降级' },
      { value: 'LOSS', label: '报损' }
    ]
  },

  onShow() {
    this.load()
  },

  onPullDownRefresh() {
    this.load().then(() => wx.stopPullDownRefresh())
  },

  load() {
    this.setData({ loading: true })
    return api.fulfill.returnPage({ page: 1, size: 20 })
      .then((data) => {
        const list = (data.list || []).map((row) => {
          const ret = row.ret || {}
          return {
            id: ret.id,
            returnNo: ret.returnNo,
            orderId: ret.orderId,
            refundId: ret.refundId,
            status: ret.status,
            statusText: returnStatus(ret.status),
            qcText: ret.qcResult ? qcResult(ret.qcResult) : '',
            qcRemark: ret.qcRemark || '',
            canSign: ['SIGNED', 'QC', 'FINISHED', 'DONE'].indexOf(ret.status) < 0,
            orderNo: row.orderNo,
            items: (row.items || []).map((i) => ({ id: i.id, skuId: i.skuId, qty: i.qty, qcResult: i.qcResult }))
          }
        })
        this.setData({ list, loading: false })
      })
      .catch(() => this.setData({ loading: false }))
  },

  sign(e) {
    const index = Number(e.currentTarget.dataset.index)
    const row = this.data.list[index]
    wx.showModal({
      title: '签收退货',
      content: '确认已收到该退货包裹？',
      success: (res) => {
        if (res.confirm) {
          api.fulfill.signReturn({ orderId: row.orderId, refundId: row.refundId, items: [] })
            .then(() => {
              wx.showToast({ title: '已签收', icon: 'success' })
              this.load()
            })
            .catch(() => {})
        }
      }
    })
  },

  openQc(e) {
    this.setData({
      showQc: true,
      qcId: Number(e.currentTarget.dataset.id),
      qcResultValue: 'RESELL',
      qcRemark: ''
    })
  },

  closeQc() {
    this.setData({ showQc: false })
  },

  pickResult(e) {
    this.setData({ qcResultValue: e.currentTarget.dataset.value })
  },

  onQcRemark(e) {
    this.setData({ qcRemark: e.detail.value })
  },

  submitQc() {
    api.fulfill.qc(this.data.qcId, { qcResult: this.data.qcResultValue, remark: this.data.qcRemark })
      .then(() => {
        wx.showToast({ title: '质检已提交', icon: 'success' })
        this.setData({ showQc: false })
        this.load()
      })
      .catch(() => {})
  },

  noop() {}
})
