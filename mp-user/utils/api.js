const { get, post, del } = require('./request')

module.exports = {
  mall: {
    home: () => get('/api/v1/mall/public/home'),
    products: (params) => get('/api/v1/mall/public/products', params),
    product: (id) => get('/api/v1/mall/public/product/' + id),
    sizeRecommend: (data) => get('/api/v1/mall/public/size/recommend', data)
  },
  member: {
    login: (data) => post('/api/v1/auth/member/login', data),
    profile: () => get('/api/v1/member/profile'),
    updateProfile: (data) => post('/api/v1/member/profile', data),
    points: () => get('/api/v1/member/points/logs'),
    coupons: () => get('/api/v1/member/coupons'),
    activities: () => get('/api/v1/member/activities'),
    addresses: () => get('/api/v1/member/addresses'),
    saveAddress: (data) => post('/api/v1/member/address/save', data),
    deleteAddress: (id) => del('/api/v1/member/address/' + id),
    favorites: () => get('/api/v1/member/favorites'),
    addFavorite: (spuId) => post('/api/v1/member/favorite/' + spuId),
    removeFavorite: (spuId) => del('/api/v1/member/favorite/' + spuId),
    cart: () => get('/api/v1/member/cart'),
    addCart: (data) => post('/api/v1/member/cart/add', data),
    updateCart: (id, data) => post('/api/v1/member/cart/' + id, data),
    removeCart: (id) => del('/api/v1/member/cart/' + id)
  },
  order: {
    create: (data) => post('/api/v1/mall/order/create', data),
    page: (params) => get('/api/v1/mall/order/page', params),
    detail: (id) => get('/api/v1/mall/order/' + id),
    pay: (id) => post('/api/v1/mall/order/' + id + '/pay'),
    cancel: (id) => post('/api/v1/mall/order/' + id + '/cancel'),
    confirm: (id) => post('/api/v1/mall/order/' + id + '/confirm'),
    refund: (id, data) => post('/api/v1/mall/order/' + id + '/refund', data),
    logistics: (id) => get('/api/v1/tenant/fulfill/logistics/' + id, {}, { silent: true })
  }
}
