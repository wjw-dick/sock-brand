const api = require('../../utils/api')
const { pic } = require('../../utils/image')
const { money } = require('../../utils/format')

Page({
  data: {
    keyword: '',
    list: [],
    loading: true,
    expanded: -1
  },

  onLoad() {
    this.load()
  },

  onPullDownRefresh() {
    this.load().then(() => wx.stopPullDownRefresh())
  },

  onKeyword(e) {
    this.setData({ keyword: e.detail.value })
  },

  search() {
    this.load()
  },

  load() {
    this.setData({ loading: true })
    return api.channel.products(this.data.keyword || '')
      .then((list) => {
        const rows = (list || []).map((row) => {
          const spu = row.spu || {}
          const skus = row.skus || []
          const first = skus[0] || {}
          return {
            id: spu.id,
            name: spu.name,
            spuNo: spu.spuNo,
            material: spu.material,
            craft: spu.craft,
            image: first.imageUrl || pic('folded combed cotton socks on warm linen, wholesale catalog photo'),
            priceLow: money(spu.priceLow),
            skus: skus.map((s) => ({
              id: s.id,
              colorName: s.colorName,
              sizeName: s.sizeName,
              stock: s.stock,
              agentPrice: money(s.agentPrice || s.retailPrice),
              code: s.skuCode
            }))
          }
        })
        this.setData({ list: rows, loading: false })
      })
      .catch(() => this.setData({ loading: false }))
  },

  toggle(e) {
    const index = Number(e.currentTarget.dataset.index)
    this.setData({ expanded: this.data.expanded === index ? -1 : index })
  },

  chooseSku(e) {
    const pIndex = Number(e.currentTarget.dataset.pindex)
    const sIndex = Number(e.currentTarget.dataset.sindex)
    const product = this.data.list[pIndex]
    const sku = product.skus[sIndex]
    if (Number(sku.stock) <= 0) {
      wx.showToast({ title: '该 SKU 暂无可售量', icon: 'none' })
      return
    }
    wx.setStorageSync('channel_order_item', {
      skuId: sku.id,
      name: product.name,
      image: product.image,
      spec: sku.colorName + ' / ' + sku.sizeName,
      price: sku.agentPrice,
      qty: 1,
      stock: sku.stock
    })
    wx.navigateTo({ url: '/pages/order/create' })
  }
})
