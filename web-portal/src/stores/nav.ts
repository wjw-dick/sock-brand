import { ref } from 'vue'
import { api } from '@/api'
import type { PortalNav } from '@/api/types'

export const fallbackNav: PortalNav[] = [
  { id: 1, name: '首页', nameEn: 'Home', path: '/' },
  { id: 2, name: '工厂实力', nameEn: 'Factory', path: '/factory' },
  { id: 3, name: '产品中心', nameEn: 'Products', path: '/products' },
  { id: 4, name: '批发合作', nameEn: 'Wholesale', path: '/wholesale' },
  { id: 5, name: 'OEM/ODM', nameEn: 'OEM/ODM', path: '/oem' },
  { id: 6, name: '案例与资讯', nameEn: 'Journal', path: '/news' },
  { id: 7, name: '联系我们', nameEn: 'Contact', path: '/contact' }
]

export const navItems = ref<PortalNav[]>(fallbackNav)
let loaded = false
let pending: Promise<void> | null = null

/** Nav is driven by the CMS menu config; refresh after each page load. */
export function loadNav(force = false): Promise<void> {
  if (loaded && !force) return Promise.resolve()
  if (!pending) {
    pending = api
      .nav()
      .then((list) => {
        navItems.value = list.length ? list : fallbackNav
        loaded = true
      })
      .catch(() => {
        navItems.value = fallbackNav
      })
      .finally(() => {
        pending = null
      })
  }
  return pending
}
