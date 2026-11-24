const api = require('../../utils/api')
const { hasToken, getUser, clearLogin } = require('../../utils/request')
const { pic, imgUrl } = require('../../utils/image')

Page({
  data: {
    logged: false,
    profile: {},
    avatar: '',
    entries: [
      { key: 'points', label: '积分', ico: '◈' },
      { key: 'coupons', label: '优惠券', ico: '▭' },
      { key: 'favorites', label: '收藏', ico: '♡' },
      { key: 'address', label: '地址', ico: '⌂' },
      { key: 'profile', label: '尺码档案', ico: '⌁' },
      { key: 'agreement', label: '会员协议', ico: '§' }
    ]
  },

  onShow() {
    this.refresh()
  },

  refresh() {
    if (!hasToken()) {
      this.setData({ logged: false, profile: {} })
      return
    }
    const local = getUser() || {}
    this.setData({ logged: true })
    api.member.profile()
      .then((data) => {
        this.setData({
          profile: data,
          avatar: imgUrl(data.avatar || (local && local.avatar), pic('warm portrait of a friendly customer, soft natural light, beige background', 'square_hd'))
        })
      })
      .catch(() => {})
  },

  goLogin() {
    wx.navigateTo({ url: '/pages/login/login' })
  },

  goOrders() {
    if (!this.checkLogin()) {
      return
    }
    wx.navigateTo({ url: '/pages/order/list' })
  },

  checkLogin() {
    if (!hasToken()) {
      this.goLogin()
      return false
    }
    return true
  },

  openEntry(e) {
    if (!this.checkLogin()) {
      return
    }
    const key = e.currentTarget.dataset.key
    const routes = {
      points: '/pages/points/points',
      coupons: '/pages/coupons/coupons',
      favorites: '/pages/favorites/favorites',
      address: '/pages/address/address',
      profile: '/pages/profile/profile',
      agreement: '/pages/agreement/agreement'
    }
    if (routes[key]) {
      wx.navigateTo({ url: routes[key] })
    }
  },

  logout() {
    wx.showModal({
      title: '退出登录',
      content: '确定退出当前会员账号吗？',
      success: (res) => {
        if (res.confirm) {
          clearLogin()
          this.setData({ logged: false, profile: {} })
          wx.showToast({ title: '已退出', icon: 'none' })
        }
      }
    })
  }
})
