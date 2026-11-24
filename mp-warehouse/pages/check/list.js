const api = require('../../utils/api')
const { date } = require('../../utils/format')

const STATUS = {
  DRAFT: '草稿',
  PENDING: '待盘点',
  SUBMITTED: '待审批',
  APPROVED: '已审批',
  FINISHED: '已完成'
}

Page({
  data: {
    list: [],
    loading: true,
    total: 0
  },

  onShow() {
    this.load()
  },

  onPullDownRefresh() {
    this.load().then(() => wx.stopPullDownRefresh())
  },

  load() {
    this.setData({ loading: true })
    return api.inventory.checkPage({ page: 1, size: 30 })
      .then((data) => {
        const list = (data.list || []).map((c) => ({
          id: c.id,
          checkNo: c.checkNo,
          checkType: c.checkType || '成品仓盘点',
          status: c.status,
          statusText: STATUS[c.status] || c.status,
          diffCount: c.diffCount || 0,
          creator: c.creator || '—',
          createdAt: date(c.createdAt)
        }))
        this.setData({ list, total: data.total || 0, loading: false })
      })
      .catch(() => this.setData({ loading: false }))
  }
})
