const api = require('../../utils/api')
const { pickStatus } = require('../../utils/format')

Page({
  data: {
    tabs: [
      { value: 'PENDING', label: '待拣货' },
      { value: 'PICKING', label: '拣货中' },
      { value: 'PACKED', label: '已打包' },
      { value: '', label: '全部' }
    ],
    status: 'PENDING',
    list: [],
    loading: true,
    page: 1,
    hasMore: true
  },

  onLoad(options) {
    if (options.status !== undefined) {
      this.setData({ status: options.status })
    }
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
    if (this.data.loading && !reset) {
      return Promise.resolve()
    }
    const page = reset ? 1 : this.data.page + 1
    this.setData({ loading: true })
    return api.fulfill.pickPage({ page, size: 20, status: this.data.status || undefined })
      .then((data) => {
        const rows = (data.list || []).map((row) => {
          const task = row.task || {}
          const items = row.items || []
          return {
            id: task.id,
            taskNo: task.taskNo,
            orderNo: row.orderNo,
            receiver: row.receiver || '待补充',
            statusText: pickStatus(task.status),
            status: task.status,
            summary: items.map((i) => (i.spuName || '') + ' ' + (i.colorName || '') + '/' + (i.sizeName || '') + ' ×' + i.qty).slice(0, 2).join('；'),
            itemCount: items.reduce((n, i) => n + Number(i.qty || 0), 0)
          }
        })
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
    wx.navigateTo({ url: '/pages/pick/detail?id=' + e.currentTarget.dataset.id })
  }
})
