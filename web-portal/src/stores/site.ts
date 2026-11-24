import { ref } from 'vue'
import { api } from '@/api'
import type { PortalSite } from '@/api/types'

export const site = ref<PortalSite | null>(null)

let pending: Promise<PortalSite> | null = null

export function loadSite(force = false): Promise<PortalSite> {
  if (site.value && !force) return Promise.resolve(site.value)
  if (!pending) {
    pending = api
      .site()
      .then((data) => {
        site.value = data
        return data
      })
      .finally(() => {
        pending = null
      })
  }
  return pending
}
