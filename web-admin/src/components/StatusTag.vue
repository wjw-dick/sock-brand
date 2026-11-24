<template>
  <el-tag :type="config.type" effect="light" size="small">{{ config.label }}</el-tag>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{ value?: string; type?: 'order' | 'pay' | 'product' | 'common' }>()

const maps: Record<string, Record<string, { label: string; type: any }>> = {
  order: {
    PENDING_PAY: { label: '待支付', type: 'warning' },
    PAID: { label: '已支付', type: 'success' },
    PICKING: { label: '拣货中', type: 'primary' },
    PACKED: { label: '已打包', type: 'primary' },
    SHIPPED: { label: '已发货', type: 'primary' },
    FINISHED: { label: '已完成', type: 'success' },
    CANCELLED: { label: '已取消', type: 'info' },
    AFTER_SALE: { label: '售后中', type: 'danger' },
    STOCK_SHORT: { label: '缺货处理', type: 'danger' }
  },
  pay: {
    UNPAID: { label: '未支付', type: 'warning' },
    DEPOSIT_PAID: { label: '已付定金', type: 'primary' },
    PAID: { label: '已付清', type: 'success' },
    REFUNDED: { label: '已退款', type: 'info' },
    PARTIAL_REFUND: { label: '部分退款', type: 'warning' }
  },
  product: {
    DRAFT: { label: '草稿', type: 'info' },
    ON_SHELF: { label: '已上架', type: 'success' },
    OFF_SHELF: { label: '已下架', type: 'warning' }
  },
  common: {
    active: { label: '启用', type: 'success' },
    inactive: { label: '停用', type: 'info' },
    PENDING: { label: '待处理', type: 'warning' },
    APPROVED: { label: '已通过', type: 'success' },
    REJECTED: { label: '已拒绝', type: 'danger' },
    PUBLISHED: { label: '已发布', type: 'success' },
    DRAFT: { label: '草稿', type: 'info' },
    PAID: { label: '已支付', type: 'success' },
    UNPAID: { label: '未支付', type: 'warning' },
    SETTLED: { label: '已结算', type: 'success' },
    WITHDRAWABLE: { label: '可提现', type: 'primary' },
    CONFIRMED: { label: '已确认', type: 'success' },
    DISPUTED: { label: '有差异', type: 'danger' },
    SUSPENDED: { label: '已停用', type: 'danger' },
    trial: { label: '试用中', type: 'warning' },
    overdue: { label: '欠费', type: 'danger' },
    suspended: { label: '已停用', type: 'danger' },
    expired: { label: '已到期', type: 'info' }
  }
}

const config = computed(() => {
  const map = maps[props.type || 'common'] || maps.common
  return map[props.value || ''] || { label: props.value || '-', type: 'info' }
})
</script>
