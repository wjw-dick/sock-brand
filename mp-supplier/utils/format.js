function money(value) {
  const num = Number(value)
  return Number.isNaN(num) ? '0.00' : num.toFixed(2)
}

function date(value) {
  if (!value) {
    return '—'
  }
  return String(value).replace('T', ' ').slice(0, 16)
}

const PO_STATUS = {
  PENDING: '待接单',
  ACCEPTED: '已接单',
  REJECTED: '已拒单',
  SHIPPED: '已发货',
  RECEIVED: '已收货'
}

const RECON_STATUS = { PENDING: '待确认', DISPUTED: '申诉中', CONFIRMED: '已确认' }
const SETTLE_STATUS = { PENDING: '待结算', PAID: '已打款', CLOSED: '已关闭' }

module.exports = {
  money,
  date,
  poStatus: (s) => PO_STATUS[s] || s || '—',
  reconStatus: (s) => RECON_STATUS[s] || s || '—',
  settleStatus: (s) => SETTLE_STATUS[s] || s || '—'
}
