const { get, post } = require('./request')

module.exports = {
  auth: {
    login: (data) => post('/api/v1/auth/login', data)
  },
  channel: {
    profile: () => get('/api/v1/channel/profile'),
    products: (keyword) => get('/api/v1/channel/products', { keyword }),
    createOrder: (data) => post('/api/v1/channel/order/create', data),
    orderPage: (params) => get('/api/v1/channel/order/page', params),
    orderDetail: (id) => get('/api/v1/channel/order/' + id),
    commissionSummary: () => get('/api/v1/channel/commission/summary'),
    commissionPage: (params) => get('/api/v1/channel/commission/page', params),
    settlementPage: (params) => get('/api/v1/channel/settlement/page', params),
    confirmSettlement: (id) => post('/api/v1/channel/settlement/' + id + '/confirm'),
    withdraw: (data) => post('/api/v1/channel/withdraw', data),
    withdrawList: () => get('/api/v1/channel/withdraw/list'),
    materialList: () => get('/api/v1/channel/material/list'),
    subList: () => get('/api/v1/channel/sub/list')
  },
  fulfill: {
    logistics: (orderId) => get('/api/v1/tenant/fulfill/logistics/' + orderId, {}, { silent: true })
  }
}
