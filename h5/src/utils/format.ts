export function money(value: unknown): string {
  const num = Number(value)
  if (Number.isNaN(num)) {
    return '0.00'
  }
  return num.toFixed(2)
}

export function dateTime(value?: string | null): string {
  if (!value) {
    return '—'
  }
  return String(value).replace('T', ' ').slice(0, 16)
}

export function day(value?: string | null): string {
  if (!value) {
    return '—'
  }
  return String(value).replace('T', ' ').slice(0, 10)
}

export const ORDER_STATUS: Record<string, string> = {
  PENDING_PAY: '待付款',
  PAID: '已支付',
  PICKING: '拣货中',
  PACKED: '待发货',
  SHIPPED: '已发货',
  FINISHED: '已完成',
  CANCELLED: '已取消',
  AFTER_SALE: '售后中',
  CLOSED: '已关闭'
}

export function parseTraces(value: unknown): any[] {
  if (!value) return []
  try {
    const data = typeof value === 'string' ? JSON.parse(value) : value
    return Array.isArray(data) ? data : []
  } catch {
    return []
  }
}

export function traceTime(trace: any): string {
  if (!trace || typeof trace === 'string') return ''
  return trace.time || trace.timeText || trace.at || ''
}

export function traceStatus(trace: any): string {
  if (!trace || typeof trace === 'string') return ''
  return trace.status || ''
}

export function traceText(trace: any): string {
  if (typeof trace === 'string') return trace
  return trace?.desc || trace?.content || trace?.text || trace?.remark || ''
}

export const ACTIVITY_TYPE: Record<string, string> = {
  DISCOUNT: '限时折扣',
  GROUP: '拼团',
  FULL_GIFT: '满赠',
  NEWCOMER: '新人礼',
  COUPON: '领券'
}

export function orderStatus(status?: string): string {
  return ORDER_STATUS[status || ''] || status || '—'
}

export function activityType(type?: string): string {
  return ACTIVITY_TYPE[type || ''] || type || '品牌活动'
}

export function activityRulesText(value: unknown): string {
  if (!value) {
    return '品牌限时权益，具体以活动页说明为准。'
  }
  if (typeof value !== 'string') {
    return String(value)
  }
  try {
    const data = JSON.parse(value)
    if (!data || typeof data !== 'object' || Array.isArray(data)) {
      return value
    }
    const parts: string[] = []
    const rate = Number(data.discountRate)
    if (rate > 0) {
      parts.push(rate < 1 ? `全场 ${Number((rate * 10).toFixed(1))} 折` : `全场 ${rate} 折`)
    }
    const threshold = Number(data.thresholdAmount ?? data.threshold)
    const gift = data.gift || data.giftName
    if (threshold > 0) {
      parts.push(gift ? `满 ¥${money(threshold)} 赠 ${gift}` : `满 ¥${money(threshold)} 可用`)
    }
    const buy = Number(data.buy)
    const halfIndex = Number(data.halfIndex)
    if (buy > 0 && halfIndex > 0) {
      parts.push(`满 ${buy} 件，第 ${halfIndex} 件半价`)
    } else if (buy > 0) {
      parts.push(`满 ${buy} 件起`)
    }
    if (gift && threshold <= 0) {
      parts.push(`赠品：${gift}`)
    }
    if (data.scope === 'ALL') {
      parts.push('全部商品参与')
    }
    return parts.length ? parts.join('；') : '活动权益以结算页为准'
  } catch {
    return value
  }
}

const CONTENT_BASE = '/uploads/content'

/**
 * Curated real photography shipped with the H5 app. Every visual prompt now
 * resolves to a local asset, so no page can fall back to the external
 * text_to_image service or its "The image is generating" placeholder.
 */
const PIC_FALLBACKS = {
  hero: `${CONTENT_BASE}/hero-socks.jpg`,
  factory: `${CONTENT_BASE}/hero-factory.jpg`,
  workshop: `${CONTENT_BASE}/factory-workshop.jpg`,
  videoCover: `${CONTENT_BASE}/factory-video-cover.jpg`,
  needles: `${CONTENT_BASE}/factory-needles.jpg`,
  qc: `${CONTENT_BASE}/factory-qc.jpg`,
  showroom: `${CONTENT_BASE}/showroom.jpg`,
  business: `${CONTENT_BASE}/product-business.jpg`,
  sport: `${CONTENT_BASE}/product-sport.jpg`,
  baby: `${CONTENT_BASE}/product-baby.jpg`,
  gift: `${CONTENT_BASE}/product-giftbox.jpg`,
  merino: `${CONTENT_BASE}/product-merino.jpg`,
  cotton: `${CONTENT_BASE}/product-cotton.jpg`,
  flatlay: `${CONTENT_BASE}/socks-flatlay.jpg`,
  sample: `${CONTENT_BASE}/sock-sample-table.jpg`,
  warehouse: `${CONTENT_BASE}/warehouse-socks.jpg`,
  measure: `${CONTENT_BASE}/measure-foot.jpg`,
  journal: `${CONTENT_BASE}/journal-socks.jpg`,
  avatar: `${CONTENT_BASE}/avatar-default.png`
} as const

function pickPicture(prompt: string): string {
  const p = prompt.toLowerCase()
  if (p.includes('business') || p.includes('commute') || p.includes('leather')) return PIC_FALLBACKS.business
  if (p.includes('athletic') || p.includes('sport') || p.includes('running')) return PIC_FALLBACKS.sport
  if (p.includes('kids') || p.includes('child') || p.includes('baby') || p.includes('toy')) return PIC_FALLBACKS.baby
  if (p.includes('wholesale') || p.includes('kraft packaging')) return PIC_FALLBACKS.sample
  if (p.includes('gift') || p.includes('ribbon') || p.includes('gift box')) return PIC_FALLBACKS.gift
  if (p.includes('merino') || p.includes('wool') || p.includes('autumn')) return PIC_FALLBACKS.merino
  if (p.includes('video cover')) return PIC_FALLBACKS.videoCover
  if (p.includes('needles') || p.includes('close up')) return PIC_FALLBACKS.needles
  if (p.includes('quality') || p.includes('inspection')) return PIC_FALLBACKS.qc
  if (p.includes('showroom') || p.includes('display')) return PIC_FALLBACKS.showroom
  if (p.includes('warehouse') || p.includes('carton')) return PIC_FALLBACKS.warehouse
  if (p.includes('measure') || p.includes('foot') || p.includes('tape')) return PIC_FALLBACKS.measure
  if (p.includes('journal') || p.includes('editorial')) return PIC_FALLBACKS.journal
  if (p.includes('factory') || p.includes('workshop') || p.includes('knitting')) return PIC_FALLBACKS.workshop
  if (p.includes('portrait') || p.includes('avatar') || p.includes('customer')) return PIC_FALLBACKS.avatar
  if (p.includes('hero') || p.includes('brand')) return PIC_FALLBACKS.hero
  if (p.includes('flat lay') || p.includes('folded')) return PIC_FALLBACKS.flatlay
  return PIC_FALLBACKS.cotton
}

const ASSET_VERSION = '20261123'

function withVersion(url: string): string {
  return `${url}?v=${ASSET_VERSION}`
}

export function pic(prompt: string, size = 'portrait_4_3'): string {
  void size
  return withVersion(pickPicture(prompt))
}
