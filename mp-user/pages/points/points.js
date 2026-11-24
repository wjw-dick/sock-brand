const api = require('../../utils/api')
const { date } = require('../../utils/format')

Page({
  data: {
    points: 0,
    logs: [],
    loading: true
  },

  onShow() {
    this.load()
  },

  load() {
    Promise.all([api.member.profile().catch(() => ({})), api.member.points().catch(() => [])])
      .then((res) => {
        this.setData({
          points: res[0].points || 0,
          logs: (res[1] || []).map((l) => ({
            id: l.id,
            points: l.points,
            positive: Number(l.points) > 0,
            remark: l.remark || l.type,
            time: date(l.createdAt)
          })),
          loading: false
        })
      })
      .catch(() => this.setData({ loading: false }))
  }
})
