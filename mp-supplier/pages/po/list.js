const api = require('../../utils/api')
const { hasToken, getUser, clearLogin } = require('../../utils/request')
const { money, date, poStatus } = require('../../utils/format')

Page({
  data: {
    user: {},
    profile: {},
    tabs: [
      { value: 'PENDING', label: '待接单' },
      { value: 'ACCEPTED', label: '已接单' },
      { value: 'SHIPPED', label: '已发货' },
      { value: '', label: '全部' }
    ],
    status: 'PENDING',
    list: [],
    loading: true
  },

  onShow() {
    if (!hasToken()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.setData({ user: getUser() || {} })
    this.loadProfile()
    this.load()
  },

  onPullDownRefresh() {
    this.load().then(() => wx.stopPullDownRefresh())
  },

  loadProfile() {
    return api.supplier.profile()
      .then((p) => this.setData({ profile: p || {} }))
      .catch(() => {})
  },

  changeTab(e) {
    this.setData({ status: e.currentTarget.dataset.value })
    this.load()
  },

  load() {
    this.setData({ loading: true })
    return api.supplier.poPage({ page: 1, size: 50, status: this.data.status || undefined })
      .then((data) => {
        const list = (data.list || []).map((row) => {
          const po = row.po || {}
          const items = row.items || []
          return {
            id: po.id,
            poNo: po.poNo,
            poType: po.poType,
            status: po.status,
            statusText: poStatus(po.status),
            total: money(po.totalAmount),
            deliveryDate: po.deliveryDate || '—',
            supplierName: row.supplierName,
            rejectReason: po.rejectReason,
            createdAt: date(po.createdAt),
            summary: items.map((i) => (i.itemName || '') + ' ' + (i.spec || '') + ' ×' + i.qty).slice(0, 2).join('；'),
            itemCount: items.length
          }
        })
        this.setData({ list, loading: false })
      })
      .catch(() => this.setData({ loading: false }))
  },

  goDetail(e) {
    wx.navigateTo({ url: '/pages/po/detail?id=' + e.currentTarget.dataset.id })
  },

  go(e) {
    wx.navigateTo({ url: e.currentTarget.dataset.page })
  },

  logout() {
    wx.showModal({
      title: '退出登录',
      content: '确定退出供应商账号吗？',
      success: (res) => {
        if (res.confirm) {
          clearLogin()
          wx.reLaunch({ url: '/pages/login/login' })
        }
      }
    })
  }
})
