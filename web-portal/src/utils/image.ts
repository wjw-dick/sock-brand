export type ImageSize = 'landscape_16_9' | 'landscape_4_3' | 'square_hd' | 'portrait_4_3'

/**
 * Curated real sock photography shipped with the backend content library.
 * Every visual fallback resolves to one of these local assets, so a missing CMS
 * image never falls back to an external generation service again.
 */
const FALLBACKS = {
  hero: '/uploads/content/hero-socks.jpg',
  flatlay: '/uploads/content/socks-flatlay.jpg',
  warehouse: '/uploads/content/warehouse-socks.jpg',
  sample: '/uploads/content/sock-sample-table.jpg',
  measure: '/uploads/content/measure-foot.jpg',
  exterior: '/uploads/content/factory-exterior.jpg',
  workshop: '/uploads/content/factory-workshop.jpg',
  videoCover: '/uploads/content/factory-video-cover.jpg',
  needles: '/uploads/content/factory-needles.jpg',
  qc: '/uploads/content/factory-qc.jpg',
  showroom: '/uploads/content/showroom.jpg',
  journal: '/uploads/content/journal-socks.jpg',
  journalMachine: '/uploads/content/journal-machine.jpg',
  journalFactory: '/uploads/content/journal-factory.jpg',
  product: '/uploads/content/product-cotton.jpg',
  merino: '/uploads/content/product-merino.jpg',
  business: '/uploads/content/product-business.jpg',
  sport: '/uploads/content/product-sport.jpg',
  baby: '/uploads/content/product-baby.jpg',
  gift: '/uploads/content/product-giftbox.jpg'
} as const

function pickFallback(prompt: string): string {
  const p = prompt.toLowerCase()
  if (p.includes('business') || p.includes('commute') || p.includes('leather')) return FALLBACKS.business
  if (p.includes('athletic') || p.includes('sport') || p.includes('running')) return FALLBACKS.sport
  if (p.includes('kids') || p.includes('child') || p.includes('baby') || p.includes('toy')) return FALLBACKS.baby
  if (p.includes('gift') || p.includes('ribbon')) return FALLBACKS.gift
  if (p.includes('warehouse') || p.includes('carton') || p.includes('fulfillment')) return FALLBACKS.warehouse
  if (p.includes('measuring a foot') || p.includes('tailor tape') || p.includes('foot length')) return FALLBACKS.measure
  if (
    p.includes('development table') ||
    p.includes('yarn cones') ||
    p.includes('colour swatches') ||
    p.includes('color swatches') ||
    p.includes('sketches')
  )
    return FALLBACKS.sample
  if (p.includes('factory exterior') || p.includes('architecture')) return FALLBACKS.exterior
  if (p.includes('video cover')) return FALLBACKS.videoCover
  if (p.includes('needles') || p.includes('close up') || p.includes('industrial detail')) return FALLBACKS.needles
  if (p.includes('knitting machine') || p.includes('workshop') || p.includes('sock factory')) return FALLBACKS.workshop
  if (p.includes('quality') || p.includes('inspection')) return FALLBACKS.qc
  if (p.includes('showroom') || p.includes('display')) return FALLBACKS.showroom
  if (p.includes('journal') || p.includes('editorial photograph')) return FALLBACKS.journal
  if (p.includes('hero')) return FALLBACKS.hero
  if (p.includes('merino') || p.includes('wool')) return FALLBACKS.merino
  if (p.includes('product photography') || p.includes('socks product')) return FALLBACKS.product
  return FALLBACKS.flatlay
}

/** Resolve a curated real photograph for the given visual prompt. */
export function generatedImage(prompt: string, size: ImageSize = 'landscape_4_3'): string {
  void size
  return pickFallback(prompt)
}

/** Use the API-provided image, otherwise fall back to a curated real photograph. */
export function imageOr(
  url: string | null | undefined,
  prompt: string,
  size: ImageSize = 'landscape_4_3'
): string {
  if (url && url.trim()) return url
  return generatedImage(prompt, size)
}
