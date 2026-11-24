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
        wx.showToast({ title: '弱网提醒：恢复网络后可重新提交', icon: 'none' })
      }
    })
  }
})
