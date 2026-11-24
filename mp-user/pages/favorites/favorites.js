const api = require('../../utils/api')
const { pic, imgUrl } = require('../../utils/image')
const { money } = require('../../utils/format')

Page({
  data: {
    list: [],
    loading: true
  },

  onShow() {
    this.load()
  },

  load() {
    api.member.favorites()
      .then((list) => {
        this.setData({
          list: (list || []).map((f) => ({
            id: f.id,
            spuId: f.spuId,
            name: f.name,
            spuNo: f.spuNo,
            price: money(f.priceLow),
            image: imgUrl(f.image, pic('folded cotton socks on warm linen')),
          })),
          loading: false
        })
      })
      .catch(() => this.setData({ loading: false }))
  },

  goDetail(e) {
    wx.navigateTo({ url: '/pages/product/detail?id=' + e.currentTarget.dataset.spuId })
  },

  remove(e) {
    const spuId = e.currentTarget.dataset.spuId
    wx.showModal({
      title: '移除收藏',
      content: '确定取消收藏这件商品吗？',
      success: (res) => {
        if (res.confirm) {
          api.member.removeFavorite(spuId).then(() => this.load()).catch(() => {})
        }
      }
    })
  },

  goShopping() {
    wx.switchTab({ url: '/pages/index/index' })
  }
})
