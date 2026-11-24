# 巡检问题修复规格（2026-11-23）

## 1. 背景与目标

本轮巡检确认四端可访问，但发现 7 项功能/安全问题。本规格只覆盖这 7 项，依据现有 `PRO.md`、`tasks.md`、`checklist.md` 的架构与约定，不新增业务模块、不扩展未要求的流程。

目标：

- 关闭后台订单越权与收货隐私泄露（P0）。
- 补齐 H5 已发货订单的物流入口（P1）。
- 让批发定金订单的尾款收取路径可见、可操作（P1）。
- 消除商品名与成分矛盾、官网购买死入口、H5 场景混入、内部值直出等体验问题（P2）。

## 2. 范围

### 2.1 纳入

1. 后台订单/发货读接口的角色授权与菜单裁剪。
2. H5 订单详情与物流展示。
3. 后台批发订单尾款补收与发货前置提示。
4. 婴童袜商品名修正及历史数据迁移。
5. 官网商品详情购买入口改为可用入口。
6. H5 场景筛选与活动规则、优惠券展示修正。
7. 官网询盘表单缺失翻译键补齐。

### 2.2 不纳入

- 真实微信小程序唤起、App 安装包下载、公众号发布、支付回调、快递轨迹对接。
- 跨租户隔离、业务提交/状态流转的全链路改造。
- 新增订单权限模型（沿用现有 `@RequiresRole` + 角色编码）。

## 3. 现状与根因

| 问题 | 根因 |
|---|---|
| 渠道商、商品专员可看零售订单收货信息 | `TenantOrderController.page/detail/dashboard` 未加角色限制；`OrderService.detail()` 返回未脱敏数据；`AuthService.tenantMenus()` 完全忽略 `roles`，所有租户角色拿到同一套菜单 |
| H5 已发货订单无物流入口 | H5 订单卡只有「确认收货」；`OrderService.detail()` 未返回 `ful_shipment` |
| 批发尾款路径不清晰 | 后台 `Order.vue` 只提供「模拟支付」全款入口；详情未展示定金/待收尾款；服务端 `ship()` 已校验未付清但 UI 无提示 |
| 商品名与成分矛盾 | 种子商品名「婴童无骨缝纯棉袜」与成分「精梳棉 95% / 氨纶 5%」冲突 |
| 官网购买入口只提示 | `ProductDetailView.vue` 的 `channel-panel` 只展示说明与客服电话，无跳转 |
| H5 商务场景混入无关商品 | `Activity.vue` 过滤无结果时 `return filtered.length ? filtered : list` 回退全量；场景关键词「商务」不命中任何商品 |
| 翻译键/JSON/¥0.00 直出 | 询盘表单缺 `common.contactName` 等键；活动 `rules` 直接渲染 JSON 字符串；优惠券固定渲染 `discountAmount`（折扣券该字段为 0） |

## 4. 权限设计（P0）

### 4.1 角色集合

- 订单查看：`TENANT_ADMIN`、`OPS`、`SERVICE`、`FINANCE`、`DIST_MGR`、`WAREHOUSE`。
- 订单操作：
  - 支付/补尾款：`TENANT_ADMIN`、`OPS`、`FINANCE`。
  - 取消：`TENANT_ADMIN`、`OPS`、`SERVICE`、`FINANCE`。
  - 确认收货：`TENANT_ADMIN`、`OPS`。
  - 发起售后：`TENANT_ADMIN`、`OPS`、`SERVICE`。
- 发货作业读取：订单查看角色 + `PICKER`、`PACKER`。
- 明确排除：`CHANNEL`、`PRODUCT`、`SUPPLIER`。

### 4.2 后端接口

修改 `backend/src/main/java/com/sockbrand/modules/order/controller/TenantOrderController.java`：

- `GET /page`、`GET /{id}`、`GET /dashboard` 增加 `@RequiresRole`（订单查看角色）。
- `POST /{id}/pay`、`/cancel`、`/confirm`、`/refund` 增加上述操作角色限制。
- `GET /refund/page` 增加 `TENANT_ADMIN/OPS/SERVICE/FINANCE`。
- `detail` 仅在授权角色内返回完整收货信息；`page` 维持脱敏。

修改 `backend/src/main/java/com/sockbrand/modules/fulfill/controller/FulfillController.java`：

- `GET /workbench`、`/pick/page`、`/pick/{id}`、`/logistics/{orderId}`、`/return/page` 增加发货作业读取角色限制，阻断 `CHANNEL/PRODUCT` 读取收件信息。

修改 `backend/src/main/java/com/sockbrand/modules/auth/AuthService.java`：

- `tenantMenus(roles)` 按角色裁剪根菜单，再保留对应子菜单；`TENANT_ADMIN` 返回全部。
- 裁剪规则（根菜单名）：
  - `OPS`：工作台、商品中心、交易中心、会员营销、内容运营、公众号、报表中心
  - `PRODUCT`：工作台、商品中心、库存中心、报表中心
  - `WAREHOUSE`：工作台、交易中心、库存中心、报表中心
  - `FINANCE`：工作台、交易中心、渠道与供应、报表中心
  - `SERVICE`：工作台、交易中心、会员营销、报表中心
  - `DIST_MGR`：工作台、商品中心、渠道与供应、会员营销、报表中心
  - `CHANNEL`：工作台、商品中心、渠道与供应、报表中心
  - `SUPPLIER`：工作台、渠道与供应、报表中心
  - `PICKER`/`PACKER`：工作台、交易中心
  - 空角色/未知角色：仅工作台
- `current()` 复用同一方法，刷新后菜单仍正确。

### 4.3 前端

- `web-admin/src/layout/AdminLayout.vue`：服务端菜单为空时，`fallbackTenantMenus` 也按同一规则裁剪；角色取自 `auth.user.roles`。
- `web-admin/src/router/index.ts`：为 `tenant/order`、`tenant/aftersale`、`tenant/fulfill` 路由增加 `meta.roles`；在全局前置守卫中校验，无权限跳转 `/tenant/dashboard` 并提示「当前角色无订单查看权限」。
- 目标效果：渠道商/商品专员菜单中不出现「交易中心」；直接输入 URL 也被前端拦截，后端仍返回 403。

## 5. H5 订单物流（P1）

### 5.1 后端

修改 `backend/src/main/java/com/sockbrand/modules/order/service/OrderService.java`：

- 注入 `FulShipmentMapper`。
- `detail(Long id)` 增加 `shipment` 字段：按 `orderId` 取最新一条 `FulShipment`（含 `expressCompany`、`expressNo`、`status`、`traces`）。
- 无发货记录时 `shipment` 为 `null`。

### 5.2 H5

修改 `h5/src/views/Mine.vue`：

- 订单号、订单卡片可点击，调用 `orderApi.detail(order.id)` 打开订单详情浮层。
- 详情浮层展示：订单号、状态、商品明细、应付/已付、收货信息、物流区块。
- 物流区块：有 `shipment` 时显示快递公司、运单号、`traces` 解析后的时间线；无记录时显示「暂无物流信息，请联系客服」。
- `SHIPPED` 订单卡片在「确认收货」旁增加「查看物流」按钮。
- 浮层内保留「确认收货」入口；操作后刷新列表与详情。

修改 `h5/src/utils/format.ts`：

- 新增 `traces(value)`：安全解析 `traces` JSON 数组；解析失败返回空数组，页面回退为原始文本或空态。

样式复用 `h5/src/styles/global.css` 现有浮层/卡片变量；如需新增类，仅添加浮层与时间线所需最小样式。

## 6. 批发尾款（P1）

修改 `web-admin/src/views/tenant/Order.vue`：

- 列表金额下方，当 `orderType === 'WHOLESALE' && payStatus === 'DEPOSIT_PAID'` 显示「待收尾款 ¥(应付-已付)」。
- 操作列新增「补收尾款」按钮（同条件），调用 `orderApi.pay(row.id, 'BALANCE')`，成功提示「尾款已收，可安排发货」并刷新。
- 详情抽屉新增「定金金额」「待收尾款」两项；支付记录保持展示。
- 「发货」按钮在批发且 `payStatus !== 'PAID'` 时不展示，改为提示「需先收清尾款」；服务端 `ship()` 现有校验保留。

后端 `mockPay(orderId, "BALANCE")` 已支持尾款金额 = `payableAmount - paidAmount`，无需改动金额算法。

## 7. 数据与文案（P2）

### 7.1 商品名

- `backend/src/main/java/com/sockbrand/modules/demo/DemoDataInitializer.java`：`婴童无骨缝纯棉袜` → `婴童无骨缝精梳棉袜`，英文 `Baby Seamless Combed Cotton Socks`。
- 新增 `backend/src/main/resources/db/migration/V5__fix_baby_sock_name.sql`：

```sql
UPDATE pd_spu
SET name = '婴童无骨缝精梳棉袜',
    name_en = 'Baby Seamless Combed Cotton Socks'
WHERE name = '婴童无骨缝纯棉袜';
```

成分保持「精梳棉 95% / 氨纶 5%」，不再宣称纯棉。

### 7.2 官网询盘翻译键

`web-portal/src/i18n/index.ts` 中英文各补：

- `common.contactName`：联系人 / Contact name
- `common.phone`：手机号 / Phone
- `common.company`：公司名称 / Company
- `common.email`：邮箱 / Email
- `common.requirement`：需求说明 / Requirements
- `common.requirementPlaceholder`：数量、克重、交期、贴牌要求… / Quantity, weight, lead time, branding…

### 7.3 H5 活动规则与优惠券

- `h5/src/views/ActivityDetail.vue`：新增 `ruleText` 计算属性。
  - `rules` 为 JSON 时解析：`discountRate:0.9` → 「全场 9 折」；`thresholdAmount` → 「满 ¥X 可用」；`scope:ALL` → 「全部商品参与」；其他键以「键：值」列出。
  - 解析失败或纯文本时原样展示。
- `h5/src/views/Mine.vue`：优惠券面额按类型展示。
  - `DISCOUNT` 且有 `discountRate`：`9 折`。
  - `FREIGHT`：`包邮`。
  - 其他：`¥discountAmount`。
  - 门槛为 0 显示「无门槛」，否则「满 ¥X 可用」。

### 7.4 H5 场景筛选

- `h5/src/views/Home.vue`：`通勤商务` 的 `keyword` 改为 `通勤`；确认 `儿童成长` 使用 `婴童`；`礼盒心意` 保留 `礼盒`。
- `h5/src/views/Activity.vue`：
  - 删除无结果回退全量的逻辑，直接返回 `filtered`。
  - 标题使用实际关键词（如「通勤系列」），避免「商务系列」误导。
  - 空态增加「查看全部商品」链接到 `/activity`。

## 8. 购买入口（P2）

修改 `web-portal/src/views/ProductDetailView.vue`：

- 新增 `mallBase`：优先 `import.meta.env.VITE_H5_BASE`，否则 `${location.protocol}//${location.hostname}:5185`。
- 新增 `productMallUrl = `${mallBase}/product/${product.id}``。
- CTA 行改为：
  - 「移动商城选购」：新窗口打开 `productMallUrl`（H5 商品详情真实可下单）。
  - 「批发询价」：`RouterLink` 到 `/contact?type=WHOLESALE`。
  - 「复制商品链接」：`navigator.clipboard.writeText(productMallUrl)`，成功提示「链接已复制」。
- 删除只展示说明的 `channel` 面板与 `ctaMini/ctaApp` 死按钮；保留小程序搜索说明文案（非按钮）。
- `web-portal/src/i18n/index.ts` 增加 `detail.ctaMall`、`detail.copyLink`、`detail.copied`、`detail.miniNote` 中英文。

修改 `h5/src/views/Product.vue`：

- `openMiniProgram()` 无 `wx.miniProgram` 时改为复制当前商品链接并提示「商品链接已复制，可在微信中粘贴打开」，不再只弹文字提示。
- 按钮文案改为「分享商品链接」或保留「在微信中打开」并配合复制行为，二选一以实现为准；验收要求为点击后有可用的复制/跳转结果。

## 9. 验证方案

### 9.1 后端

1. 停止当前 8090 进程，`mvn -B -DskipTests package`，重启 jar；`/actuator/health` 为 `UP`，Flyway 应用 V5。
2. 登录 `channel`、`product`：
   - `GET /api/v1/tenant/order/page`、`/1` 返回无权限（非 0 code）。
   - 登录响应 `menus` 不含「交易中心」。
3. 登录 `admin`：
   - 订单分页 `code=0`，列表手机号脱敏；详情手机号/地址完整。
   - 批发定金订单详情含 `depositAmount`、`paidAmount`、`payableAmount`。
4. H5 会员登录后 `GET /api/v1/mall/order/{已发货订单id}` 返回 `shipment.expressCompany/expressNo/traces`。

### 9.2 前端

1. `web-admin`、`web-portal`、`h5` 分别 `npm run build` 通过。
2. 后台：
   - 渠道商/商品专员登录后侧栏无「交易中心」；直接访问 `/tenant/order` 被拦截。
   - 管理员打开批发定金订单，显示待收尾款；点击「补收尾款」后支付状态变为已支付，发货按钮出现。
3. H5：
   - 「待收货」订单出现「查看物流」，点开可见快递公司与运单号。
   - 首页「通勤商务」结果仅含通勤场景商品，无婴童/运动袜；无结果场景显示空态与「查看全部商品」。
   - 活动详情规则显示「全场 9 折」等可读文本；「会员 9 折券」显示「9 折」，不显示 ¥0.00。
4. 官网：
   - 商品详情「移动商城选购」在新窗口打开对应 H5 商品页；「复制商品链接」可粘贴。
   - 询盘表单字段显示中文/英文标签，不再出现 `common.*`。

### 9.3 回归

- 管理员、平台超管的平台/租户菜单与公众号 11 个子页仍可访问。
- 原有订单列表、详情、发货、售后入口对授权角色不变。
- 官网其他页面、H5 其他页面无新增报错。

## 10. 风险与约束

- 修改后端需重启 8090；重建 jar 前必须先停止占用 jar 的 Java 进程。
- 现有 JWT 不含新字段，本方案不扩展 JWT，避免旧 token 失效。
- H5/官网端口仍为 5185/5184，官网 CTA 依据当前 hostname 拼接，部署到正式域名时通过 `VITE_H5_BASE` 覆盖。
- 不伪造 App 下载或小程序唤起；无真实客户端时以 H5 可下单页与复制链接作为可用入口。

## 11. 验收标准

- [ ] 渠道商、商品专员无法通过菜单、URL 或直接 API 读取订单收货信息。
- [ ] 授权角色订单功能不受影响，列表仍脱敏、详情按权限完整。
- [ ] H5 已发货订单可查看物流公司与运单号。
- [ ] 批发定金订单可补收尾款，未收清时不可发货且有明确提示。
- [ ] 商品名与成分一致，历史数据已迁移。
- [ ] 官网商品详情存在真实可用的移动商城入口。
- [ ] H5 场景筛选不再混入无关商品；活动规则、优惠券、询盘标签均无内部值直出。
- [ ] 三端 `npm run build` 通过，后端健康检查 `UP`。
