import axios from 'axios'
import { toast } from '../utils/toast'

export const TENANT_CODE = 'demo'
export const TOKEN_KEY = 'sock_h5_token'
export const INVITE_KEY = 'sock_h5_invite'

export const http = axios.create({
  baseURL: '/api/v1',
  timeout: 20000
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  config.headers['X-Tenant-Code'] = TENANT_CODE
  return config
})

http.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && typeof body.code !== 'undefined') {
      if (body.code === 0) {
        return body.data
      }
      toast(body.message || '请求失败')
      return Promise.reject(new Error(body.message || '请求失败'))
    }
    return body
  },
  (error) => {
    const status = error.response?.status
    const body = error.response?.data
    if (status === 401 || body?.code === 401) {
      localStorage.removeItem(TOKEN_KEY)
      const current = window.location.hash.replace(/^#/, '') || '/'
      if (!current.startsWith('/login')) {
        window.location.hash = `#/login?redirect=${encodeURIComponent(current)}`
      }
      toast('请先登录会员账号')
    } else {
      toast(body?.message || error.message || '网络开小差了，请稍后重试')
    }
    return Promise.reject(error)
  }
)
