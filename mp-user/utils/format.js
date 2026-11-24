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

function day(value) {
  if (!value) {
    return '—'
  }
  return String(value).replace('T', ' ').slice(0, 10)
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

const ACTIVITY_TYPE = {
  DISCOUNT: '限时折扣',
  GROUP: '拼团',
  FULL_GIFT: '满赠',
  NEWCOMER: '新人礼',
  COUPON: '领券'
}

function orderStatus(status) {
  return ORDER_STATUS[status] || status || '—'
}

function activityType(type) {
  return ACTIVITY_TYPE[type] || type || '品牌活动'
}

module.exports = { money, date, day, orderStatus, activityType }
