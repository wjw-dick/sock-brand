import { defineStore } from 'pinia'
import { authApi } from '../api'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('sock_token') || '',
    user: JSON.parse(localStorage.getItem('sock_user') || 'null')
  }),
  getters: {
    isPlatform: (state) => state.user?.userType === 'PLATFORM',
    displayName: (state) => state.user?.nickname || state.user?.username || '未登录',
    tenantName: (state) => state.user?.tenantName || (state.user?.userType === 'PLATFORM' ? '平台运营端' : '')
  },
  actions: {
    async login(payload: any) {
      const data = await authApi.login(payload)
      this.token = data.token
      this.user = data
      localStorage.setItem('sock_token', data.token)
      localStorage.setItem('sock_user', JSON.stringify(data))
      localStorage.setItem('sock_tenant', data.tenantCode || payload.tenantCode || 'demo')
      return data
    },
    async refresh() {
      const data = await authApi.me()
      this.user = { ...this.user, ...data }
      localStorage.setItem('sock_user', JSON.stringify(this.user))
    },
    logout() {
      localStorage.removeItem('sock_token')
      localStorage.removeItem('sock_user')
      this.token = ''
      this.user = null
    }
  }
})
