interface SeoOptions {
  title?: string
  description?: string
  keywords?: string
}

const DEFAULTS = {
  title: '孔雀鸟袜业 - 自有袜机工厂 · 品牌零售 / 批发 / OEM',
  description:
    '孔雀鸟袜业，自有 128 台袜机与后整车间，提供船袜、中筒袜、长袜、运动袜、商务袜、儿童袜与羊毛袜的品牌零售、批发一件代发与 OEM/ODM 贴牌定制。',
  keywords: '孔雀鸟袜业,袜子,袜业,船袜,中筒袜,运动袜,羊毛袜,袜子批发,袜子代发,OEM,ODM'
}

function upsertMeta(attr: 'name' | 'property', key: string, content: string) {
  let el = document.head.querySelector<HTMLMetaElement>(`meta[${attr}="${key}"]`)
  if (!el) {
    el = document.createElement('meta')
    el.setAttribute(attr, key)
    document.head.appendChild(el)
  }
  el.setAttribute('content', content)
}

export function applySeo(options: SeoOptions = {}) {
  const title = (options.title || '').trim() || DEFAULTS.title
  const description = (options.description || '').trim() || DEFAULTS.description
  const keywords = (options.keywords || '').trim() || DEFAULTS.keywords
  document.title = title
  upsertMeta('name', 'description', description)
  upsertMeta('name', 'keywords', keywords)
  upsertMeta('property', 'og:title', title)
  upsertMeta('property', 'og:description', description)
}

/** Convert plain text or HTML into a concise meta description. */
export function metaText(value?: string | null, max = 150): string {
  if (!value) return ''
  const text = value
    .replace(/<[^>]+>/g, ' ')
    .replace(/&nbsp;/g, ' ')
    .replace(/\s+/g, ' ')
    .trim()
  return text.length > max ? `${text.slice(0, max)}…` : text
}
