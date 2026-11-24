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

const PICK_STATUS = { PENDING: '待拣货', PICKING: '拣货中', PACKED: '已打包', SHIPPED: '已发货', DONE: '已完成' }
const RETURN_STATUS = { SIGNED: '待质检', QC: '质检中', FINISHED: '已入库', DONE: '已完成' }
const QC_RESULT = { RESELL: '可再售', DEGRADE: '降级', LOSS: '报损' }

module.exports = {
  money,
  date,
  pickStatus: (s) => PICK_STATUS[s] || s || '—',
  returnStatus: (s) => RETURN_STATUS[s] || s || '—',
  qcResult: (s) => QC_RESULT[s] || s || '—'
}
