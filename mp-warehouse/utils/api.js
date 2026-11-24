const { get, post } = require('./request')

module.exports = {
  auth: {
    login: (data) => post('/api/v1/auth/login', data)
  },
  fulfill: {
    workbench: () => get('/api/v1/tenant/fulfill/workbench'),
    pickPage: (params) => get('/api/v1/tenant/fulfill/pick/page', params),
    pickTask: (id) => get('/api/v1/tenant/fulfill/pick/' + id),
    start: (id) => post('/api/v1/tenant/fulfill/pick/' + id + '/start'),
    scan: (id, data) => post('/api/v1/tenant/fulfill/pick/' + id + '/scan', data),
    shortage: (id, data) => post('/api/v1/tenant/fulfill/pick/' + id + '/shortage', data),
    pack: (orderId, data) => post('/api/v1/tenant/fulfill/pack/' + orderId, data),
    ship: (orderId, data) => post('/api/v1/tenant/fulfill/ship/' + orderId, data),
    logistics: (orderId) => get('/api/v1/tenant/fulfill/logistics/' + orderId, {}, { silent: true }),
    returnPage: (params) => get('/api/v1/tenant/fulfill/return/page', params),
    signReturn: (data) => post('/api/v1/tenant/fulfill/return/sign', data),
    qc: (id, data) => post('/api/v1/tenant/fulfill/return/' + id + '/qc', data)
  },
  order: {
    detail: (id) => get('/api/v1/tenant/order/' + id)
  },
  inventory: {
    checkPage: (params) => get('/api/v1/tenant/inventory/check/page', params)
  }
}
