const api = require('../../utils/api')
const { pic, imgUrl } = require('../../utils/image')
const { activityType, day, money } = require('../../utils/format')

Page({
  data: {
    loading: true,
    banners: [],
    activities: [],
    products: [],
    factory: {
      imageUrl: pic('sock knitting factory workshop, warm industrial light, documentary photography', 'landscape_4_3')
    },
    scenes: [
      { name: '通勤商务', en: 'BUSINESS', keyword: '商务', image: pic('elegant navy business socks folded on leather desk, warm studio light, premium menswear editorial', 'portrait_4_3') },
      { name: '运动跑步', en: 'SPORT', keyword: '运动', image: pic('cushioned athletic crew socks on stone surface, warm neutral palette, dynamic soft light', 'portrait_4_3') },
      { name: '儿童成长', en: 'KIDS', keyword: '儿童', image: pic('soft cotton kids socks in oatmeal and terracotta, tiny wooden toys, gentle daylight', 'portrait_4_3') },
      { name: '礼盒心意', en: 'GIFT', keyword: '礼盒', image: pic('premium sock gift box with kraft paper and ribbon, warm beige background, editorial still life', 'portrait_4_3') }
    ]
  },

  onLoad() {
    this.load()
  },

  onPullDownRefresh() {
    this.load().then(() => wx.stopPullDownRefresh())
  },

  load() {
    this.setData({ loading: true })
    return api.mall.home()
      .then((data) => {
        const banners = (data.banners || []).map((b) => ({
          id: b.id,
          imageUrl: imgUrl(b.imageUrl, pic('premium socks brand banner, warm beige linen, quiet luxury', 'landscape_4_3'))
        }))
        this.setData({
          banners: banners.length ? banners : [{ id: 0, imageUrl: pic('premium merino wool socks on warm linen, morning sunlight, quiet luxury campaign', 'landscape_4_3') }],
          activities: (data.activities || []).map((a) => ({
            id: a.id,
            name: a.name,
            typeText: activityType(a.type),
            dateText: day(a.startAt) + ' — ' + day(a.endAt)
          })),
          products: (data.newProducts || []).map((p) => ({
            id: p.id,
            name: p.name,
            image: imgUrl(p.image, pic('folded combed cotton socks on warm linen, minimal product photo')),
            meta: p.material || p.craft || p.spuNo || '',
            price: money(p.priceLow)
          })),
          factory: Object.assign({}, data.factory || {}, {
            imageUrl: imgUrl((data.factory || {}).videoUrl, this.data.factory.imageUrl)
          }),
          loading: false
        })
      })
      .catch(() => {
        this.setData({ loading: false })
      })
  },

  goProduct(e) {
    const id = e.currentTarget.dataset.id
    wx.navigateTo({ url: '/pages/product/detail?id=' + id })
  },

  goScene(e) {
    wx.setStorageSync('scene_keyword', e.currentTarget.dataset.keyword || '')
    wx.switchTab({ url: '/pages/category/category' })
  },

  goCategory() {
    wx.switchTab({ url: '/pages/category/category' })
  },

  goActivity() {
    wx.showToast({ title: '活动与商城同规则同价', icon: 'none' })
  }
})
