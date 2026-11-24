const api = require('../../utils/api')
const { pic } = require('../../utils/image')
const { money, date, orderStatus } = require('../../utils/format')

Page({
  data: {
    id: 0,
    loading: true,
    order: null,
    items: [],
    statusText: '',
    payable: '0.00',
    commission: '0.00',
    total: '0.00',
    freight: '0.00',
    createdAt: '',
    shipment: null,
    logisticsText: ''
  },

  onLoad(options) {
    this.setData({ id: Number(options.id || 0) })
    this.load()
  },

  load() {
    this.setData({ loading: true })
    api.channel.orderDetail(this.data.id)
      .then((order) => {
        const items = (order.items || []).map((i) => ({
          id: i.id,
          name: i.spuName,
          image: i.imageUrl || pic('folded cotton socks on warm linen'),
          spec: (i.colorName || '-') + ' / ' + (i.sizeName || '-'),
          qty: i.qty,
          price: money(i.price),
          amount: money(i.amount)
        }))
        this.setData({
          order,
          items,
          statusText: orderStatus(order.status),
          payable: money(order.payableAmount),
          commission: money(order.commissionAmount),
          total: money(order.totalAmount),
          freight: money(order.freightAmount),
          createdAt: date(order.createdAt),
          loading: false
        })
        return api.fulfill.logistics(this.data.id)
      })
      .then((data) => {
        const shipment = (data && data.shipment) || null
        this.setData({ shipment, logisticsText: shipment ? (shipment.expressCompany || '快递') + ' ' + (shipment.expressNo || '') : '待仓库发货回传' })
      })
      .catch(() => {
        this.setData({ loading: false, logisticsText: '暂无物流权限，展示订单状态与发货信息' })
      })
  },

  copyNo() {
    if (this.data.shipment && this.data.shipment.expressNo) {
      wx.setClipboardData({ data: this.data.shipment.expressNo })
    }
  }
})
