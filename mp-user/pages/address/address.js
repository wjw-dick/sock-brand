const api = require('../../utils/api')

Page({
  data: {
    list: [],
    showForm: false,
    editId: null,
    form: {
      receiver: '',
      phone: '',
      province: '',
      city: '',
      district: '',
      detail: ''
    }
  },

  onShow() {
    this.load()
  },

  load() {
    api.member.addresses()
      .then((list) => this.setData({ list: list || [] }))
      .catch(() => {})
  },

  startAdd() {
    this.setData({
      showForm: true,
      editId: null,
      form: { receiver: '', phone: '', province: '', city: '', district: '', detail: '' }
    })
  },

  startEdit(e) {
    const index = Number(e.currentTarget.dataset.index)
    const item = this.data.list[index]
    this.setData({
      showForm: true,
      editId: item.id,
      form: {
        receiver: item.receiver || '',
        phone: item.phone || '',
        province: item.province || '',
        city: item.city || '',
        district: item.district || '',
        detail: item.detail || ''
      }
    })
  },

  onInput(e) {
    const key = e.currentTarget.dataset.key
    this.setData({ ['form.' + key]: e.detail.value })
  },

  save() {
    const f = this.data.form
    if (!f.receiver || !f.phone || !f.detail) {
      wx.showToast({ title: '请填写收货人、手机号与详细地址', icon: 'none' })
      return
    }
    const payload = Object.assign({}, f, {
      id: this.data.editId,
      isDefault: this.data.list.length === 0
    })
    api.member.saveAddress(payload)
      .then(() => {
        wx.showToast({ title: '已保存', icon: 'success' })
        this.setData({ showForm: false })
        this.load()
      })
      .catch(() => {})
  },

  setDefault(e) {
    const index = Number(e.currentTarget.dataset.index)
    const item = this.data.list[index]
    api.member.saveAddress({
      id: item.id,
      receiver: item.receiver,
      phone: item.phone,
      province: item.province,
      city: item.city,
      district: item.district,
      detail: item.detail,
      isDefault: true
    })
      .then(() => {
        wx.showToast({ title: '已设为默认', icon: 'none' })
        this.load()
      })
      .catch(() => {})
  },

  remove(e) {
    const index = Number(e.currentTarget.dataset.index)
    const item = this.data.list[index]
    wx.showModal({
      title: '删除地址',
      content: '确定删除该收货地址吗？',
      success: (res) => {
        if (res.confirm) {
          api.member.deleteAddress(item.id).then(() => this.load()).catch(() => {})
        }
      }
    })
  }
})
