const { getUser } = require('./utils/request')

App({
  globalData: {
    user: null,
    weakNetwork: false
  },
  onLaunch() {
    this.globalData.user = getUser()
    wx.onNetworkStatusChange((res) => {
      this.globalData.weakNetwork = !res.isConnected
      if (!res.isConnected) {
        wx.showToast({ title: '网络已断开，恢复后可继续操作', icon: 'none' })
      }
    })
  }
})
