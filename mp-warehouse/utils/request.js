const config = require('../config')

const TOKEN_KEY = 'sock_token'
const USER_KEY = 'sock_user'

let relogin = false

function goLogin() {
  if (relogin) {
    return
  }
  relogin = true
  wx.reLaunch({
    url: '/pages/login/login',
    complete() {
      setTimeout(() => {
        relogin = false
      }, 1000)
    }
  })
}

function request(options) {
  const token = wx.getStorageSync(TOKEN_KEY)
  const header = {
    'content-type': 'application/json',
    'X-Tenant-Code': options.tenantCode || config.tenantCode
  }
  if (token) {
    header.Authorization = 'Bearer ' + token
  }
  if (options.header) {
    Object.assign(header, options.header)
  }
  return new Promise((resolve, reject) => {
    wx.showNavigationBarLoading()
    wx.request({
      url: config.baseUrl + options.url,
      method: options.method || 'GET',
      data: options.data || {},
      header,
      timeout: 20000,
      success(res) {
        const body = res.data || {}
        if (res.statusCode === 401 || body.code === 401) {
          wx.removeStorageSync(TOKEN_KEY)
          wx.removeStorageSync(USER_KEY)
          wx.showToast({ title: '登录已过期，请重新登录', icon: 'none' })
          goLogin()
          reject(new Error('AUTH_REQUIRED'))
          return
        }
        if (body.code === 0) {
          resolve(body.data)
          return
        }
        const message = body.message || '操作失败，请稍后重试'
        if (!options.silent) {
          wx.showToast({ title: message, icon: 'none' })
        }
        reject(new Error(message))
      },
      fail(err) {
        if (!options.silent) {
          wx.showToast({ title: '网络不稳定，请恢复后重试', icon: 'none' })
        }
        reject(err)
      },
      complete() {
        wx.hideNavigationBarLoading()
      }
    })
  })
}

const get = (url, data, options) => request(Object.assign({ url, data, method: 'GET' }, options || {}))
const post = (url, data, options) => request(Object.assign({ url, data, method: 'POST' }, options || {}))
const del = (url, data, options) => request(Object.assign({ url, data, method: 'DELETE' }, options || {}))

function saveLogin(data) {
  if (!data) {
    return
  }
  if (data.token) {
    wx.setStorageSync(TOKEN_KEY, data.token)
  }
  wx.setStorageSync(USER_KEY, {
    nickname: data.nickname || data.username,
    roles: data.roles,
    userType: data.userType,
    tenantCode: data.tenantCode,
    tenantName: data.tenantName
  })
}

function getUser() {
  return wx.getStorageSync(USER_KEY) || null
}

function hasToken() {
  return Boolean(wx.getStorageSync(TOKEN_KEY))
}

function clearLogin() {
  wx.removeStorageSync(TOKEN_KEY)
  wx.removeStorageSync(USER_KEY)
}

module.exports = { request, get, post, del, saveLogin, getUser, hasToken, clearLogin, goLogin }
