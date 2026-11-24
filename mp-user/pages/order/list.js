const api = require('../../utils/api')
const { pic, imgUrl } = require('../../utils/image')
const { money, date, orderStatus } = require('../../utils/format')

Page({
  data: {
    tabs: [
      { value: '', label: '全部' },
      { value: 'PENDING_PAY', label: '待付款' },
      { value: 'SHIPPED', label: '待收货' },
      { value: 'FINISHED', label: '已完成' }
    ],
    status: '',
    list: [],
    page: 1,
    hasMore: true,
    loading: false
  },

  onLoad(options) {
    if (options.status) {
      this.setData({ status: options.status })
    }
  },

  onShow() {
    this.load(true)
  },

  onPullDownRefresh() {
    this.load(true).then(() => wx.stopPullDownRefresh())
  },

  onReachBottom() {
    if (this.data.hasMore && !this.data.loading) {
      this.load(false)
    }
  },

  changeTab(e) {
    this.setData({ status: e.currentTarget.dataset.value })
    this.load(true)
  },

  load(reset) {
    if (this.data.loading) {
      return Promise.resolve()
    }
    const page = reset ? 1 : this.data.page + 1
    this.setData({ loading: true })
    return api.order.page({ page, size: 10, status: this.data.status || undefined })
      .then((data) => {
        const rows = (data.list || []).map((o) => ({
          id: o.id,
          orderNo: o.orderNo,
          statusText: orderStatus(o.status),
          status: o.status,
          payable: money(o.payableAmount),
          itemCount: o.itemCount || 0,
          createdAt: date(o.createdAt),
          items: (o.items || []).slice(0, 3).map((i) => ({
            id: i.id,
            name: i.spuName,
            image: imgUrl(i.imageUrl, pic('folded cotton socks on warm linen'))
          }))
        }))
        const list = reset ? rows : this.data.list.concat(rows)
        this.setData({
          list,
          page,
          hasMore: list.length < (data.total || 0),
          loading: false
        })
      })
      .catch(() => this.setData({ loading: false, hasMore: false }))
  },

  goDetail(e) {
    wx.navigateTo({ url: '/pages/order/detail?id=' + e.currentTarget.dataset.id })
  },

  goHome() {
    wx.switchTab({ url: '/pages/index/index' })
  }
})
