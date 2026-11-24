const api = require('../../utils/api')
const { date } = require('../../utils/format')

Page({
  data: {
    list: [],
    loading: true
  },

  onShow() {
    this.load()
  },

  onPullDownRefresh() {
    this.load().then(() => wx.stopPullDownRefresh())
  },

  load() {
    this.setData({ loading: true })
    return api.channel.materialList()
      .then((list) => {
        this.setData({
          list: (list || []).map((m) => ({
            id: m.id,
            title: m.title || '品牌素材',
            type: m.materialType || 'TEXT',
            url: m.url || '',
            content: m.content || '',
            status: m.status,
            createdAt: date(m.createdAt),
            isImage: (m.materialType || '').toUpperCase() === 'IMAGE' || /\.(jpg|jpeg|png|webp)(\?|$)/i.test(m.url || '')
          })),
          loading: false
        })
      })
      .catch(() => this.setData({ loading: false }))
  },

  copyText(e) {
    const index = Number(e.currentTarget.dataset.index)
    const item = this.data.list[index]
    const text = item.content || item.url || item.title
    if (!text) {
      wx.showToast({ title: '暂无可复制内容', icon: 'none' })
      return
    }
    wx.setClipboardData({
      data: text,
      success: () => wx.showToast({ title: '已复制', icon: 'success' })
    })
  },

  preview(e) {
    const index = Number(e.currentTarget.dataset.index)
    const item = this.data.list[index]
    if (!item.url) {
      wx.showToast({ title: '该素材暂无图片', icon: 'none' })
      return
    }
    wx.previewImage({ urls: [item.url] })
  },

  copyLink(e) {
    const index = Number(e.currentTarget.dataset.index)
    const item = this.data.list[index]
    const invite = wx.getStorageSync('sock_channel_invite') || ''
    const link = item.url || ('/h5/promotion?inviteCode=' + invite)
    wx.setClipboardData({
      data: link,
      success: () => wx.showToast({ title: '专属链接已复制', icon: 'success' })
    })
  }
})
