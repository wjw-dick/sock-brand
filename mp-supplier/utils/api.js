const { get, post } = require('./request')

module.exports = {
  auth: {
    login: (data) => post('/api/v1/auth/login', data)
  },
  supplier: {
    profile: () => get('/api/v1/supplier/profile'),
    poPage: (params) => get('/api/v1/supplier/po/page', params),
    accept: (id) => post('/api/v1/supplier/po/' + id + '/accept'),
    reject: (id, reason) => post('/api/v1/supplier/po/' + id + '/reject?reason=' + encodeURIComponent(reason)),
    ship: (id) => post('/api/v1/supplier/po/' + id + '/ship'),
    reconciliationPage: (params) => get('/api/v1/supplier/reconciliation/page', params),
    dispute: (id, reason) => post('/api/v1/supplier/reconciliation/' + id + '/dispute?reason=' + encodeURIComponent(reason)),
    settlementPage: (params) => get('/api/v1/supplier/settlement/page', params),
    invoiceRequest: (id) => post('/api/v1/supplier/settlement/' + id + '/invoice-request'),
    updateQualification: (data) => post('/api/v1/supplier/qualification', data)
  }
}
