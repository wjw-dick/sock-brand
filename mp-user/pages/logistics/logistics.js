const api = require('../../utils/api')
const { orderStatus, date } = require('../../utils/format')

Page({
  data: {
    id: 0,
    order: null,
    shipment: null,
    traces: [],
    statusText: '',
    forbidden: false,
    loading: true
  },

  onLoad(options) {
    this.setData({ id: Number(options.id || 0) })
    this.load()
  },

  load() {
    this.setData({ loading: true })
    api.order.detail(this.data.id)
      .then((order) => {
        this.setData({ order, statusText: orderStatus(order.status) })
        return api.order.logistics(this.data.id)
      })
      .then((data) => {
        if (!data) {
          return
        }
        const shipment = data.shipment || null
        let traces = []
        if (shipment && shipment.traces) {
          try {
            traces = JSON.parse(shipment.traces).map((t) => ({
              time: t.time,
              status: t.status,
              desc: t.desc
            }))
          } catch (e) {
            traces = []
          }
        }
        this.setData({ shipment, traces, loading: false })
      })
      .catch(() => {
        this.setData({ forbidden: true, loading: false })
      })
  },

  copyNo() {
    if (this.data.shipment && this.data.shipment.expressNo) {
      wx.setClipboardData({ data: this.data.shipment.expressNo })
    }
  }
})
