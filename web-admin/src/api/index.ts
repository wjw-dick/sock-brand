import { http } from './http'

const get = (url: string, params?: any) => http.get(url, { params })
const post = (url: string, data?: any, params?: any) => http.post(url, data, { params })
const put = (url: string, data?: any) => http.put(url, data)
const del = (url: string, params?: any) => http.delete(url, { params })

export const authApi = {
  login: (data: any) => post('/auth/login', data),
  memberLogin: (data: any) => post('/auth/member/login', data),
  me: () => get('/auth/me'),
  logout: () => post('/auth/logout')
}

export const platformApi = {
  dashboard: () => get('/platform/dashboard'),
  tenants: (params: any) => get('/platform/tenant/page', params),
  tenant: (id: number) => get(`/platform/tenant/${id}`),
  openTenant: (data: any) => post('/platform/tenant/open', data),
  updateTenant: (id: number, data: any) => put(`/platform/tenant/${id}`, data),
  tenantAction: (id: number, action: string, months?: number) =>
    post(`/platform/tenant/${id}/${action}`, null, months ? { months } : undefined),
  plans: () => get('/platform/tenant/plan/list'),
  savePlan: (data: any) => post('/platform/plan/save', data),
  deletePlan: (id: number) => del(`/platform/plan/${id}`),
  bills: (params: any) => get('/platform/bill/page', params),
  generateBills: (period?: string) => post('/platform/bill/generate', null, period ? { period } : undefined),
  markBillPaid: (id: number) => post(`/platform/bill/${id}/paid`),
  exportBills: () => http.get('/platform/bill/export', { responseType: 'blob' }),
  announcements: (params: any) => get('/platform/announcement/page', params),
  saveAnnouncement: (data: any) => post('/platform/announcement/save', data),
  deleteAnnouncement: (id: number) => del(`/platform/announcement/${id}`),
  announcementReadStats: (id: number) => get(`/platform/announcement/${id}/read-stats`),
  audits: (params: any) => get('/platform/audit/page', params),
  users: (params: any) => get('/platform/user/page', params),
  saveUser: (data: any) => post('/platform/user/save', data),
  resetUserPassword: (id: number, password?: string) => post(`/platform/user/${id}/reset-password`, { password })
}

export const systemApi = {
  users: (params: any) => get('/tenant/system/user/page', params),
  saveUser: (data: any) => post('/tenant/system/user/save', data),
  resetUserPassword: (id: number, password?: string) => post(`/tenant/system/user/${id}/reset-password`, { password }),
  userStatus: (id: number, status: string) => post(`/tenant/system/user/${id}/status`, null, { status }),
  roles: () => get('/tenant/system/user/role/list'),
  saveRole: (data: any) => post('/tenant/system/user/role/save', data),
  deleteRole: (id: number) => del(`/tenant/system/user/role/${id}`),
  menuTree: (endType: string) => get('/tenant/system/menu/tree', { endType }),
  endTypes: () => get('/tenant/system/menu/end-types'),
  saveMenu: (data: any) => post('/tenant/system/menu/save', data),
  saveMenuTree: (data: any) => post('/tenant/system/menu/save-tree', data),
  deleteMenu: (id: number) => del(`/tenant/system/menu/${id}`),
  params: () => get('/tenant/system/param/list'),
  saveParams: (data: any) => post('/tenant/system/param/save', data),
  languages: () => get('/tenant/system/language/list'),
  saveLanguage: (data: any) => post('/tenant/system/language/save', data),
  deleteLanguage: (id: number) => del(`/tenant/system/language/${id}`),
  entries: () => get('/tenant/system/entry/list'),
  saveEntry: (data: any) => post('/tenant/system/entry/save', data),
  deleteEntry: (id: number) => del(`/tenant/system/entry/${id}`),
  audits: (params: any) => get('/tenant/system/audit/page', params),
  exportAudits: (params: any) => http.get('/tenant/system/audit/export', { params, responseType: 'blob' }),
  announcements: () => get('/tenant/system/announcement/list'),
  readAnnouncement: (id: number) => post(`/tenant/system/announcement/${id}/read`),
  storageConfig: () => get('/tenant/system/storage/config'),
  testStorage: (data: any) => post('/tenant/system/storage/test', data),
  saveStorage: (data: any) => post('/tenant/system/storage/save', data),
  storageFiles: (limit = 50) => get('/tenant/system/storage/files', { limit }),
  deleteFile: (path: string) => del('/tenant/system/storage/file', { path }),
  upload: (file: File, bizType = 'common') => {
    const form = new FormData()
    form.append('file', file)
    form.append('bizType', bizType)
    return http.post('/tenant/system/storage/upload', form, { headers: { 'Content-Type': 'multipart/form-data' } })
  },
  msgConfigs: () => get('/tenant/system/message/configs'),
  saveMsgConfig: (data: any) => post('/tenant/system/message/config', data),
  testMsg: (data: any) => post('/tenant/system/message/test', data),
  msgTemplates: () => get('/tenant/system/message/templates'),
  saveMsgTemplate: (data: any) => post('/tenant/system/message/template/save', data),
  deleteMsgTemplate: (id: number) => del(`/tenant/system/message/template/${id}`),
  ssoConfig: () => get('/tenant/system/sso/config'),
  saveSso: (data: any) => post('/tenant/system/sso/save', data),
  testSso: () => post('/tenant/system/sso/test')
}

export const productApi = {
  page: (params: any) => get('/tenant/product/page', params),
  detail: (id: number) => get(`/tenant/product/${id}`),
  save: (data: any) => post('/tenant/product/save', data),
  remove: (id: number) => del(`/tenant/product/${id}`),
  publish: (id: number) => post(`/tenant/product/${id}/publish`),
  offShelf: (id: number) => post(`/tenant/product/${id}/off-shelf`),
  compliance: (id: number) => get(`/tenant/product/${id}/compliance`),
  hangtag: (id: number) => get(`/tenant/product/${id}/hangtag`),
  matrix: (id: number, data: any) => post(`/tenant/product/${id}/matrix`, data),
  updateSkus: (id: number, data: any) => post(`/tenant/product/${id}/skus`, data),
  bindColorImage: (id: number, data: any) => post(`/tenant/product/${id}/color-image`, data),
  wholesale: (id: number, data: any) => post(`/tenant/product/${id}/wholesale`, data),
  bom: (setSkuId: number, data: any) => post(`/tenant/product/bom/${setSkuId}`, data),
  categories: () => get('/tenant/product/dict/category/tree'),
  saveCategory: (data: any) => post('/tenant/product/dict/category/save', data),
  deleteCategory: (id: number) => del(`/tenant/product/dict/category/${id}`),
  colors: () => get('/tenant/product/dict/colors'),
  saveColor: (data: any) => post('/tenant/product/dict/color/save', data),
  deleteColor: (id: number) => del(`/tenant/product/dict/color/${id}`),
  sizes: () => get('/tenant/product/dict/sizes'),
  saveSize: (data: any) => post('/tenant/product/dict/size/save', data),
  deleteSize: (id: number) => del(`/tenant/product/dict/size/${id}`),
  recommendSize: (params: any) => get('/tenant/product/dict/size/recommend', params),
  quote: (params: any) => get('/tenant/product/price/quote', params)
}

export const inventoryApi = {
  warehouses: () => get('/tenant/inventory/warehouse/list'),
  saveWarehouse: (data: any) => post('/tenant/inventory/warehouse/save', data),
  deleteWarehouse: (id: number) => del(`/tenant/inventory/warehouse/${id}`),
  stockPage: (params: any) => get('/tenant/inventory/stock/page', params),
  batches: (skuId: number) => get('/tenant/inventory/stock/batches', { skuId }),
  available: (skuId: number, channel = 'RETAIL') => get('/tenant/inventory/stock/available', { skuId, channel }),
  inbound: (data: any) => post('/tenant/inventory/stock/inbound', data),
  outbound: (data: any) => post('/tenant/inventory/stock/outbound', data),
  channelAlloc: (skuId: number) => get('/tenant/inventory/channel-alloc', { skuId }),
  saveChannelAlloc: (data: any) => post('/tenant/inventory/channel-alloc/save', data),
  txns: (params: any) => get('/tenant/inventory/txn/page', params),
  checks: (params: any) => get('/tenant/inventory/check/page', params),
  createCheck: (data: any) => post('/tenant/inventory/check/create', data),
  checkItems: (id: number) => get(`/tenant/inventory/check/${id}/items`),
  submitCheck: (id: number) => post(`/tenant/inventory/check/${id}/submit`),
  approveCheck: (id: number) => post(`/tenant/inventory/check/${id}/approve`),
  losses: (params: any) => get('/tenant/inventory/loss/page', params),
  createLoss: (data: any) => post('/tenant/inventory/loss/create', data),
  approveLoss: (id: number) => post(`/tenant/inventory/loss/${id}/approve`),
  transfers: (params: any) => get('/tenant/inventory/transfer/page', params),
  createTransfer: (data: any) => post('/tenant/inventory/transfer/create', data),
  approveTransfer: (id: number) => post(`/tenant/inventory/transfer/${id}/approve`),
  alerts: () => get('/tenant/inventory/alerts'),
  reconcile: () => get('/tenant/inventory/reconcile')
}

export const orderApi = {
  page: (params: any) => get('/tenant/order/page', params),
  detail: (id: number) => get(`/tenant/order/${id}`),
  create: (data: any) => post('/tenant/order/create', data),
  pay: (id: number, payType?: string) => post(`/tenant/order/${id}/pay`, null, payType ? { payType } : undefined),
  cancel: (id: number, reason?: string) => post(`/tenant/order/${id}/cancel`, { reason }),
  confirm: (id: number) => post(`/tenant/order/${id}/confirm`),
  refund: (id: number, data: any) => post(`/tenant/order/${id}/refund`, data),
  approveRefund: (refundId: number, approve: boolean, remark?: string) =>
    post(`/tenant/order/refund/${refundId}/approve`, null, { approve, remark }),
  refundPage: (params: any) => get('/tenant/order/refund/page', params),
  dashboard: () => get('/tenant/order/dashboard')
}

export const fulfillApi = {
  workbench: () => get('/tenant/fulfill/workbench'),
  picks: (params: any) => get('/tenant/fulfill/pick/page', params),
  pick: (id: number) => get(`/tenant/fulfill/pick/${id}`),
  startPick: (id: number) => post(`/tenant/fulfill/pick/${id}/start`),
  scan: (id: number, data: any) => post(`/tenant/fulfill/pick/${id}/scan`, data),
  shortage: (id: number, data: any) => post(`/tenant/fulfill/pick/${id}/shortage`, data),
  pack: (orderId: number, data: any) => post(`/tenant/fulfill/pack/${orderId}`, data),
  ship: (orderId: number, data: any) => post(`/tenant/fulfill/ship/${orderId}`, data),
  logistics: (orderId: number) => get(`/tenant/fulfill/logistics/${orderId}`),
  returns: (params: any) => get('/tenant/fulfill/return/page', params),
  signReturn: (data: any) => post('/tenant/fulfill/return/sign', data),
  qcReturn: (id: number, data: any) => post(`/tenant/fulfill/return/${id}/qc`, data)
}

export const distributionApi = {
  levels: () => get('/tenant/distribution/level/list'),
  saveLevel: (data: any) => post('/tenant/distribution/level/save', data),
  distributors: (params: any) => get('/tenant/distribution/distributor/page', params),
  saveDistributor: (data: any) => post('/tenant/distribution/distributor/save', data),
  rules: () => get('/tenant/distribution/rule/list'),
  saveRule: (data: any) => post('/tenant/distribution/rule/save', data),
  deleteRule: (id: number) => del(`/tenant/distribution/rule/${id}`),
  commissions: (params: any) => get('/tenant/distribution/commission/page', params),
  commissionSummary: (distributorId?: number) =>
    get('/tenant/distribution/commission/summary', distributorId ? { distributorId } : undefined),
  generateSettlements: (period?: string) =>
    post('/tenant/distribution/settlement/generate', null, period ? { period } : undefined),
  settlements: (params: any) => get('/tenant/distribution/settlement/page', params),
  confirmSettlement: (id: number) => post(`/tenant/distribution/settlement/${id}/confirm`),
  paySettlement: (id: number) => post(`/tenant/distribution/settlement/${id}/paid`),
  withdraws: () => get('/tenant/distribution/withdraw/list'),
  materials: () => get('/tenant/distribution/material/list'),
  saveMaterial: (data: any) => post('/tenant/distribution/material/save', data),
  deleteMaterial: (id: number) => del(`/tenant/distribution/material/${id}`)
}

export const supplyApi = {
  suppliers: (params: any) => get('/tenant/supply/page', params),
  saveSupplier: (data: any) => post('/tenant/supply/save', data),
  pos: (params: any) => get('/tenant/supply/po/page', params),
  savePo: (data: any) => post('/tenant/supply/po/save', data),
  poAction: (id: number, action: string, reason?: string) =>
    post(`/tenant/supply/po/${id}/${action}`, null, reason ? { reason } : undefined),
  reconciliations: (params: any) => get('/tenant/supply/reconciliation/page', params),
  createReconciliation: (data: any) => post('/tenant/supply/reconciliation/create', data),
  disputeReconciliation: (id: number, reason: string) =>
    post(`/tenant/supply/reconciliation/${id}/dispute`, null, { reason }),
  confirmReconciliation: (id: number) => post(`/tenant/supply/reconciliation/${id}/confirm`),
  settlements: (params: any) => get('/tenant/supply/settlement/page', params),
  createSettlement: (data: any) => post('/tenant/supply/settlement/create', data),
  requestInvoice: (id: number) => post(`/tenant/supply/settlement/${id}/invoice-request`),
  issueInvoice: (id: number) => post(`/tenant/supply/settlement/${id}/invoice-issue`),
  paySettlement: (id: number) => post(`/tenant/supply/settlement/${id}/paid`)
}

export const memberApi = {
  page: (params: any) => get('/tenant/member/page', params),
  adjustPoints: (id: number, data: any) => post(`/tenant/member/${id}/points`, data),
  status: (id: number, status: string) => post(`/tenant/member/${id}/status`, null, { status }),
  couponTemplates: () => get('/tenant/member/coupon/template/list'),
  saveCouponTemplate: (data: any) => post('/tenant/member/coupon/template/save', data),
  issueCoupons: (data: any) => post('/tenant/member/coupon/issue', data),
  activities: () => get('/tenant/member/activity/list'),
  saveActivity: (data: any) => post('/tenant/member/activity/save', data),
  deleteActivity: (id: number) => del(`/tenant/member/activity/${id}`),
  reviews: (params: any) => get('/tenant/member/review/page', params),
  auditReview: (id: number, status: string) => post(`/tenant/member/review/${id}/audit`, null, { status }),
  replyReview: (id: number, reply: string) => post(`/tenant/member/review/${id}/reply`, { reply })
}

export const cmsApi = {
  factory: () => get('/tenant/cms/factory'),
  saveFactory: (data: any) => post('/tenant/cms/factory', data),
  assets: (assetType?: string) => get('/tenant/cms/asset/list', assetType ? { assetType } : undefined),
  saveAsset: (data: any) => post('/tenant/cms/asset/save', data),
  deleteAsset: (id: number) => del(`/tenant/cms/asset/${id}`),
  articles: (params: any) => get('/tenant/cms/article/page', params),
  saveArticle: (data: any) => post('/tenant/cms/article/save', data),
  publishArticle: (id: number) => post(`/tenant/cms/article/${id}/publish`),
  deleteArticle: (id: number) => del(`/tenant/cms/article/${id}`),
  banners: (endType?: string) => get('/tenant/cms/banner/list', endType ? { endType } : undefined),
  saveBanner: (data: any) => post('/tenant/cms/banner/save', data),
  deleteBanner: (id: number) => del(`/tenant/cms/banner/${id}`),
  inquiries: (params: any) => get('/tenant/cms/inquiry/page', params),
  updateInquiry: (id: number, data: any) => post(`/tenant/cms/inquiry/${id}/update`, data),
  quoteInquiry: (id: number, data: any) => post(`/tenant/cms/inquiry/${id}/quote`, data),
  sampleInquiry: (id: number, data: any) => post(`/tenant/cms/inquiry/${id}/sample`, data),
  convertInquiry: (id: number, data: any) => post(`/tenant/cms/inquiry/${id}/convert`, data)
}

export const mpApi = {
  accounts: () => get('/tenant/mp/account/list'),
  saveAccount: (data: any) => post('/tenant/mp/account/save', data),
  deleteAccount: (id: number) => del(`/tenant/mp/account/${id}`),
  clearQuota: (id: number) => post(`/tenant/mp/account/${id}/clear-quota`),
  checkAccount: (id: number) => post(`/tenant/mp/account/${id}/check`),
  statistics: (params: any) => get('/tenant/mp/statistics', params),
  tags: (appId?: string) => get('/tenant/mp/tag/list', appId ? { appId } : undefined),
  saveTag: (data: any) => post('/tenant/mp/tag/save', data),
  deleteTag: (id: number) => del(`/tenant/mp/tag/${id}`),
  syncTags: (appId: string) => post('/tenant/mp/tag/sync', null, { appId }),
  fans: (params: any) => get('/tenant/mp/user/page', params),
  syncFans: (appId: string) => post('/tenant/mp/user/sync', null, { appId }),
  tagFan: (id: number, tagId: number) => post(`/tenant/mp/user/${id}/tag`, null, { tagId }),
  messages: (params: any) => get('/tenant/mp/message/page', params),
  message: (id: number) => get(`/tenant/mp/message/${id}`),
  templates: (appId?: string) => get('/tenant/mp/template/list', appId ? { appId } : undefined),
  syncTemplates: (appId?: string) => post('/tenant/mp/template/sync', null, appId ? { appId } : undefined),
  menu: (appId: string) => get(`/tenant/mp/menu/${appId}`),
  saveMenu: (data: any) => post('/tenant/mp/menu/save', data),
  publishMenu: (appId: string) => post(`/tenant/mp/menu/${appId}/publish`),
  clearMenu: (appId: string) => post(`/tenant/mp/menu/${appId}/clear`),
  autoReplies: (appId?: string) => get('/tenant/mp/auto-reply/list', appId ? { appId } : undefined),
  saveAutoReply: (data: any) => post('/tenant/mp/auto-reply/save', data),
  deleteAutoReply: (id: number) => del(`/tenant/mp/auto-reply/${id}`),
  materials: (params: any) => get('/tenant/mp/material/list', params),
  uploadMaterial: (file: File, appId: string, materialType: string, permanent: boolean, thumbUrl?: string) => {
    const form = new FormData()
    form.append('file', file)
    form.append('appId', appId)
    form.append('materialType', materialType)
    form.append('permanent', String(permanent))
    if (thumbUrl) form.append('thumbUrl', thumbUrl)
    return http.post('/tenant/mp/material/upload', form, { headers: { 'Content-Type': 'multipart/form-data' } })
  },
  deleteMaterial: (id: number) => del(`/tenant/mp/material/${id}`),
  drafts: (appId?: string) => get('/tenant/mp/draft/list', appId ? { appId } : undefined),
  saveDraft: (data: any) => post('/tenant/mp/draft/save', data),
  publishDraft: (id: number) => post(`/tenant/mp/draft/${id}/publish`),
  publishRecords: (params: any) => get('/tenant/mp/free-publish/page', params),
  retryPublish: (id: number) => post(`/tenant/mp/free-publish/${id}/retry`)
}

export const reportApi = {
  dashboard: () => get('/tenant/report/dashboard'),
  sales: (params: any) => get('/tenant/report/sales', params),
  inventory: (params: any) => get('/tenant/report/inventory', params),
  channel: () => get('/tenant/report/channel'),
  supply: () => get('/tenant/report/supply'),
  export: (type: string, params: any) => http.get(`/tenant/report/${type}/export`, { params, responseType: 'blob' })
}
