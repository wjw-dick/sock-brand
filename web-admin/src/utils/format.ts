export function money(value: any) {
  const n = Number(value || 0)
  return n.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

export function num(value: any) {
  return Number(value || 0).toLocaleString('zh-CN')
}

export function dt(value: any) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 19)
}

export function day(value: any) {
  if (!value) return '-'
  return String(value).slice(0, 10)
}

export function percent(used: any, limit: any) {
  const l = Number(limit || 0)
  if (l <= 0) return 0
  return Math.min(100, Math.round((Number(used || 0) / l) * 100))
}

export const ORDER_TYPE: Record<string, string> = {
  RETAIL: '零售',
  WHOLESALE: '批发',
  AGENT: '代发'
}

export const CHANNEL_LABEL: Record<string, string> = {
  RETAIL: '零售',
  WHOLESALE: '批发',
  AGENT: '代发'
}

export const REASON_LABEL: Record<string, string> = {
  SIZE: '尺码不符',
  COLOR: '色差',
  QUALITY: '质量问题',
  WRONG: '发错货'
}

export const QC_LABEL: Record<string, string> = {
  RESELL: '可再售',
  DEGRADE: '降级',
  LOSS: '报损'
}
