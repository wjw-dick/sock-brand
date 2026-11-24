import { http } from './http'

const g = <T = any>(url: string, config?: any): Promise<T> => http.get(url, config) as unknown as Promise<T>
const p = <T = any>(url: string, data?: any, config?: any): Promise<T> =>
  http.post(url, data, config) as unknown as Promise<T>
const d = <T = any>(url: string, config?: any): Promise<T> => http.delete(url, config) as unknown as Promise<T>

export const authApi = {
  memberLogin: (data: { tenantCode: string; phone: string; code: string }) =>
    p<{ token: string; [key: string]: any }>('/auth/member/login', data),
  me: () => g('/auth/me')
}

export const mallApi = {
  home: () => g<any>('/mall/public/home'),
  products: (params: { page?: number; size?: number; keyword?: string; categoryId?: number }) =>
    g<{ list: any[]; total: number; page: number; size: number }>('/mall/public/products', { params }),
  product: (id: number | string) => g<any>(`/mall/public/product/${id}`),
  sizeRecommend: (params: { footLength?: number; shoeSize?: number }) =>
    g<any>('/mall/public/size/recommend', { params })
}

export const memberApi = {
  profile: () => g<any>('/member/profile'),
  updateProfile: (data: Record<string, unknown>) => p('/member/profile', data),
  points: () => g<any[]>('/member/points/logs'),
  coupons: () => g<any[]>('/member/coupons'),
  activities: () => g<any[]>('/member/activities'),
  addresses: () => g<any[]>('/member/addresses'),
  saveAddress: (data: Record<string, unknown>) => p<any>('/member/address/save', data),
  deleteAddress: (id: number) => d(`/member/address/${id}`),
  favorites: () => g<any[]>('/member/favorites'),
  addFavorite: (spuId: number | string) => p(`/member/favorite/${spuId}`),
  removeFavorite: (spuId: number | string) => d(`/member/favorite/${spuId}`),
  cart: () => g<any[]>('/member/cart'),
  addCart: (skuId: number, qty: number) => p('/member/cart/add', { skuId, qty }),
  updateCart: (id: number, qty: number) => p(`/member/cart/${id}`, { qty }),
  removeCart: (id: number) => d(`/member/cart/${id}`)
}

export const orderApi = {
  create: (data: Record<string, unknown>) => p<any>('/mall/order/create', data),
  page: (params: { page?: number; size?: number; status?: string }) =>
    g<{ list: any[]; total: number; page: number; size: number }>('/mall/order/page', { params }),
  detail: (id: number | string) => g<any>(`/mall/order/${id}`),
  pay: (id: number | string) => p<any>(`/mall/order/${id}/pay`),
  cancel: (id: number | string) => p(`/mall/order/${id}/cancel`),
  confirm: (id: number | string) => p(`/mall/order/${id}/confirm`),
  refund: (id: number | string, data: Record<string, unknown>) =>
    p<any>(`/mall/order/${id}/refund`, data)
}
