const api = require('../../utils/api')
const { pickStatus } = require('../../utils/format')

Page({
  data: {
    id: 0,
    loading: true,
    task: null,
    order: null,
    items: [],
    statusText: '',
    skuCode: '',
    scanQty: 1,
    showShortage: false,
    shortageIndex: 0,
    diffQty: 1,
    reason: '实物缺码'
  },

  onLoad(options) {
    this.setData({ id: Number(options.id || 0) })
    this.load()
  },

  load() {
    this.setData({ loading: true })
    return api.fulfill.pickTask(this.data.id)
      .then((data) => {
        const task = data.task || {}
        const order = data.order || {}
        const items = (data.items || []).map((i) => ({
          id: i.id,
          skuId: i.skuId,
          skuCode: i.skuCode,
          spuName: i.spuName,
          colorName: i.colorName,
          sizeName: i.sizeName,
          qty: i.qty,
          pickedQty: i.pickedQty || 0,
          diffQty: i.diffQty || 0
        }))
        this.setData({
          task,
          order,
          items,
          statusText: pickStatus(task.status),
          loading: false
        })
      })
      .catch(() => this.setData({ loading: false }))
  },

  onSku(e) {
    this.setData({ skuCode: e.detail.value })
  },

  onQty(e) {
    this.setData({ scanQty: Number(e.detail.value) || 1 })
  },

  scanCode() {
    wx.scanCode({
      onlyFromCamera: false,
      success: (res) => {
        this.setData({ skuCode: res.result || '' })
        wx.showToast({ title: '已识别，点击核对', icon: 'none' })
      },
      fail: () => {
        wx.showToast({ title: '未识别到条码，可手动输入', icon: 'none' })
      }
    })
  },

  start() {
    api.fulfill.start(this.data.id)
      .then(() => {
        wx.showToast({ title: '已开始拣货', icon: 'success' })
        this.load()
      })
      .catch(() => {})
  },

  submitScan() {
    if (!this.data.skuCode) {
      wx.showToast({ title: '请扫码或输入 SKU 编码', icon: 'none' })
      return
    }
    api.fulfill.scan(this.data.id, { skuCode: this.data.skuCode, qty: this.data.scanQty })
      .then(() => {
        wx.showToast({ title: '核对通过', icon: 'success' })
        this.setData({ skuCode: '', scanQty: 1 })
        this.load()
      })
      .catch(() => {})
  },

  openShortage(e) {
    const index = Number(e.currentTarget.dataset.index || 0)
    this.setData({ showShortage: true, shortageIndex: index, diffQty: 1, reason: '实物缺码' })
  },

  closeShortage() {
    this.setData({ showShortage: false })
  },

  pickShortageItem(e) {
    this.setData({ shortageIndex: Number(e.currentTarget.dataset.index) })
  },

  onDiff(e) {
    this.setData({ diffQty: Number(e.detail.value) || 0 })
  },

  onReason(e) {
    this.setData({ reason: e.detail.value })
  },

  submitShortage() {
    const item = this.data.items[this.data.shortageIndex]
    if (!item) {
      wx.showToast({ title: '请选择缺货商品', icon: 'none' })
      return
    }
    api.fulfill.shortage(this.data.id, {
      itemId: item.id,
      diffQty: this.data.diffQty,
      reason: this.data.reason || '实物缺码'
    })
      .then(() => {
        wx.showToast({ title: '缺货已登记', icon: 'success' })
        this.setData({ showShortage: false })
        this.load()
      })
      .catch(() => {})
  },

  goPack() {
    if (!this.data.order || !this.data.order.id) {
      wx.showToast({ title: '缺少订单信息', icon: 'none' })
      return
    }
    wx.navigateTo({ url: '/pages/pack/pack?orderId=' + this.data.order.id })
  },

  noop() {}
})
