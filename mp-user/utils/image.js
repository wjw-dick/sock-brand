const PORTAL_BASE = 'https://sock-portal.wangjiuwen.store'
const CONTENT_BASE = PORTAL_BASE + '/uploads/content'
const ASSET_VERSION = '20261123'

const FALLBACKS = {
  business: '/product-business.jpg',
  sport: '/product-sport.jpg',
  baby: '/product-baby.jpg',
  gift: '/product-giftbox.jpg',
  merino: '/product-merino.jpg',
  cotton: '/product-cotton.jpg',
  hero: '/hero-socks.jpg',
  avatar: '/avatar-default.png'
}

function pickFallback(prompt) {
  const p = String(prompt || '').toLowerCase()
  if (p.indexOf('business') >= 0 || p.indexOf('commute') >= 0) return FALLBACKS.business
  if (p.indexOf('athletic') >= 0 || p.indexOf('sport') >= 0 || p.indexOf('running') >= 0) return FALLBACKS.sport
  if (p.indexOf('kids') >= 0 || p.indexOf('child') >= 0 || p.indexOf('baby') >= 0 || p.indexOf('toy') >= 0) return FALLBACKS.baby
  if (p.indexOf('gift') >= 0 || p.indexOf('ribbon') >= 0) return FALLBACKS.gift
  if (p.indexOf('merino') >= 0 || p.indexOf('wool') >= 0) return FALLBACKS.merino
  if (p.indexOf('portrait') >= 0 || p.indexOf('avatar') >= 0 || p.indexOf('customer') >= 0) return FALLBACKS.avatar
  if (p.indexOf('hero') >= 0 || p.indexOf('banner') >= 0) return FALLBACKS.hero
  return FALLBACKS.cotton
}

/** 所有缺省图都落到线上真实实拍素材，不再请求外部生图服务。 */
function pic(prompt, size) {
  void size
  return CONTENT_BASE + pickFallback(prompt) + '?v=' + ASSET_VERSION
}

/**
 * 后端返回的是 /uploads/... 这种站点相对路径。
 * H5 会自动按当前域名补全，小程序不会，必须显式补成 https 才能加载。
 */
function imgUrl(url, fallback) {
  const raw = String(url || '').trim()
  if (!raw) return fallback || ''
  if (/^https?:\/\//i.test(raw) || /^wxfile:\/\//i.test(raw) || /^data:/i.test(raw)) return raw
  if (raw.charAt(0) === '/') return PORTAL_BASE + raw
  if (raw.indexOf('uploads/') === 0) return PORTAL_BASE + '/' + raw
  return raw
}

module.exports = { pic, imgUrl }
