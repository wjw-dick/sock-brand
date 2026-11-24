const api = require('../../utils/api')
const { pic } = require('../../utils/image')
const { money, date, orderStatus } = require('../../utils/format')

Page({
  data: {
    tabs: [
      { value: '', label: '全部' },
      { value: 'PENDING_PAY', label: '待付款' },
      { value: 'SHIPPED', label: '待收货' },
      { value: 'FINISHED', label: '已完成' }
    ],
    filter: '',
    all: [],
    list: [],
    loading: true
  },

  onShow() {
    this.load()
  },

  onPullDownRefresh() {
    this.load().then(() => wx.stopPullDownRefresh())
  },

  load() {
    this.setData({ loading: true })
    return api.channel.orderPage({ page: 1, size: 50 })
      .then((data) => {
        const all = (data.list || []).map((o) => ({
          id: o.id,
          orderNo: o.orderNo,
          status: o.status,
          statusText: orderStatus(o.status),
          payable: money(o.payableAmount),
          commission: money(o.commissionAmount),
          createdAt: date(o.createdAt),
          receiver: o.receiverName,
          receiverPhone: o.receiverPhone,
          address: o.receiverAddress,
          items: (o.items || []).slice(0, 3).map((i) => ({
            id: i.id,
            name: i.spuName,
            image: i.imageUrl || pic('folded cotton socks on warm linen')
          })),
          itemCount: o.itemCount || 0
        }))
        this.setData({ all, loading: false })
        this.applyFilter()
      })
      .catch(() => this.setData({ loading: false }))
  },

  changeTab(e) {
    this.setData({ filter: e.currentTarget.dataset.value })
    this.applyFilter()
  },

  applyFilter() {
    const filter = this.data.filter
    this.setData({ list: filter ? this.data.all.filter((o) => o.status === filter) : this.data.all })
  },

  goDetail(e) {
    wx.navigateTo({ url: '/pages/order/detail?id=' + e.currentTarget.dataset.id })
  },

  goCreate() {
    wx.navigateTo({ url: '/pages/order/create' })
  }
})
