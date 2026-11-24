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

const ORDER_STATUS = {
  PENDING_PAY: '待付款',
  PICKING: '拣货中',
  PACKED: '待发货',
  SHIPPED: '已发货',
  FINISHED: '已完成',
  CANCELLED: '已取消',
  AFTER_SALE: '售后中',
  CLOSED: '已关闭'
}

const COMMISSION_STATUS = { PENDING: '待结算', WITHDRAWABLE: '可提现', SETTLED: '已结算' }
const SETTLEMENT_STATUS = { PENDING: '待确认', CONFIRMED: '已确认', PAID: '已打款' }
const WITHDRAW_STATUS = { PENDING: '审核中', PAID: '已打款', REJECTED: '已驳回' }

module.exports = {
  money,
  date,
  orderStatus: (s) => ORDER_STATUS[s] || s || '—',
  commissionStatus: (s) => COMMISSION_STATUS[s] || s || '—',
  settlementStatus: (s) => SETTLEMENT_STATUS[s] || s || '—',
  withdrawStatus: (s) => WITHDRAW_STATUS[s] || s || '—'
}
