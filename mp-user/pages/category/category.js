const api = require('../../utils/api')
const { pic, imgUrl } = require('../../utils/image')
const { money } = require('../../utils/format')

Page({
  data: {
    keyword: '',
    list: [],
    page: 1,
    size: 10,
    total: 0,
    hasMore: true,
    loading: false
  },

  onLoad(options) {
    if (options.keyword) {
      this.setData({ keyword: options.keyword })
    }
    this.load(true)
  },

  onShow() {
    const kw = wx.getStorageSync('scene_keyword')
    if (kw !== '' && kw !== undefined) {
      wx.removeStorageSync('scene_keyword')
      this.setData({ keyword: kw })
      this.load(true)
    }
  },

  onPullDownRefresh() {
    this.load(true).then(() => wx.stopPullDownRefresh())
  },

  onReachBottom() {
    if (this.data.hasMore && !this.data.loading) {
      this.load(false)
    }
  },

  onKeyword(e) {
    this.setData({ keyword: e.detail.value })
  },

  doSearch() {
    this.load(true)
  },

  clearSearch() {
    this.setData({ keyword: '' })
    this.load(true)
  },

  load(reset) {
    if (this.data.loading) {
      return Promise.resolve()
    }
    const page = reset ? 1 : this.data.page + 1
    this.setData({ loading: true })
    return api.mall.products({ page, size: this.data.size, keyword: this.data.keyword || '' })
      .then((data) => {
        const rows = (data.list || []).map((p) => ({
          id: p.id,
          name: p.name,
          image: imgUrl(p.image, pic('folded combed cotton socks on warm linen, minimal product photo')),
          meta: [p.material, p.craft, p.spuNo].filter(Boolean).join(' · '),
          price: money(p.priceLow)
        }))
        this.setData({
          list: reset ? rows : this.data.list.concat(rows),
          page,
          total: data.total || 0,
          hasMore: (reset ? rows.length : this.data.list.length + rows.length) < (data.total || 0),
          loading: false
        })
      })
      .catch(() => {
        this.setData({ loading: false, hasMore: false })
      })
  },

  goDetail(e) {
    wx.navigateTo({ url: '/pages/product/detail?id=' + e.currentTarget.dataset.id })
  }
})
