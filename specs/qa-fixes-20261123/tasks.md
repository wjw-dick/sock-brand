# 巡检问题修复任务清单

对应规格：`specs/qa-fixes-20261123/spec.md`

## 阶段 A：P0 权限收紧

- [x] **A1 订单接口授权**
  - 文件：`backend/src/main/java/com/sockbrand/modules/order/controller/TenantOrderController.java`
  - 给 `page`、`detail`、`dashboard` 增加订单查看角色；给 `pay`、`cancel`、`confirm`、`refund`、`refundPage` 增加对应操作角色。
  - 依赖：无。
  - 完成标准：`CHANNEL`、`PRODUCT` 调用订单接口返回无权限；`TENANT_ADMIN` 正常。

- [x] **A2 发货读接口授权**
  - 文件：`backend/src/main/java/com/sockbrand/modules/fulfill/controller/FulfillController.java`
  - 给 `workbench`、`pickPage`、`pickTask`、`logistics`、`returnPage` 增加读取角色（订单查看角色 + `PICKER`/`PACKER`）。
  - 依赖：无。
  - 完成标准：渠道商、商品专员无法读取拣货/物流/退货中的收件信息。

- [x] **A3 租户菜单按角色裁剪**
  - 文件：`backend/src/main/java/com/sockbrand/modules/auth/AuthService.java`
  - 实现 `tenantMenus(roles)` 根菜单 + 子菜单裁剪；空/未知角色仅「工作台」。
  - 依赖：无。
  - 完成标准：登录响应中 `channel`、`product` 的 `menus` 不含「交易中心」；管理员返回全部。

- [x] **A4 后台菜单与路由兜底**
  - 文件：`web-admin/src/layout/AdminLayout.vue`、`web-admin/src/router/index.ts`
  - 服务端菜单为空时按角色裁剪 fallback；订单/售后/发货路由增加 `meta.roles` 与前置守卫。
  - 依赖：A3 的规则保持一致。
  - 完成标准：无权限角色侧栏无「交易中心」，直接访问 `/tenant/order` 被重定向并提示。

## 阶段 B：P1 订单体验

- [x] **B1 订单详情返回物流**
  - 文件：`backend/src/main/java/com/sockbrand/modules/order/service/OrderService.java`
  - 注入 `FulShipmentMapper`，`detail()` 增加最新 `shipment`。
  - 依赖：无。
  - 完成标准：H5/后台订单详情接口包含快递公司与运单号。

- [x] **B2 H5 订单详情与物流入口**
  - 文件：`h5/src/views/Mine.vue`、`h5/src/utils/format.ts`、必要时 `h5/src/styles/global.css`
  - 订单可点开详情浮层；`SHIPPED` 卡片增加「查看物流」；展示运单号与轨迹，无记录显示空态。
  - 依赖：B1。
  - 完成标准：「待收货」订单可看到物流信息并确认收货。

- [x] **B3 批发尾款补收**
  - 文件：`web-admin/src/views/tenant/Order.vue`
  - 列表显示待收尾款；增加「补收尾款」调用 `pay(id,'BALANCE')`；详情增加定金/待收尾款；未付清不展示发货。
  - 依赖：A1（支付接口授权）。
  - 完成标准：尾号 6414 订单可补收尾款，补收后「发货」出现；未补收时服务端仍拒绝发货。

## 阶段 C：P2 内容与入口

- [x] **C1 商品名修正**
  - 文件：`backend/src/main/java/com/sockbrand/modules/demo/DemoDataInitializer.java`、`backend/src/main/resources/db/migration/V5__fix_baby_sock_name.sql`
  - 改名「婴童无骨缝精梳棉袜」，迁移历史数据。
  - 依赖：无。
  - 完成标准：官网/H5/后台均显示新名称，成分仍为精梳棉 95% / 氨纶 5%。

- [x] **C2 官网购买入口**
  - 文件：`web-portal/src/views/ProductDetailView.vue`、`web-portal/src/i18n/index.ts`
  - 改为「移动商城选购」打开 H5 商品页；「复制商品链接」可用；移除 App 死按钮与说明面板。
  - 依赖：无。
  - 完成标准：商品详情存在真实可跳转入口，新窗口打开 H5 对应商品。

- [x] **C3 H5 场景筛选**
  - 文件：`h5/src/views/Home.vue`、`h5/src/views/Activity.vue`
  - 「通勤商务」关键词改「通勤」；无结果不再回退全量；空态增加「查看全部商品」。
  - 依赖：无。
  - 完成标准：通勤场景仅返回通勤商品，无婴童/运动袜。

- [x] **C4 内部值展示修正**
  - 文件：`web-portal/src/i18n/index.ts`、`h5/src/views/ActivityDetail.vue`、`h5/src/views/Mine.vue`
  - 补齐询盘 `common.*` 键；活动规则 JSON 人性化；优惠券按类型展示「9 折/包邮/¥X」，门槛为 0 显示「无门槛」。
  - 依赖：无。
  - 完成标准：询盘无翻译键直出；活动规则不再出现原始 JSON；9 折券不显示 ¥0.00。

- [x] **C5 H5 小程序入口可用化**
  - 文件：`h5/src/views/Product.vue`
  - 非小程序环境改为复制商品链接并提示；小程序环境保留 `wx.miniProgram.navigateTo`。
  - 依赖：无。
  - 完成标准：浏览器中点击后有可粘贴的链接，而非仅文字提示。

## 阶段 D：构建与验证

- [x] **D1 后端重建与迁移**
  - 停止 8090 Java 进程，`mvn -B -DskipTests package`，重启 jar。
  - 依赖：A1、A2、A3、B1、C1。
  - 完成标准：健康检查 `UP`，V5–V7 迁移成功（含修复 Flyway 失败记录）。

- [x] **D2 权限验证脚本**
  - 用 curl 分别登录 `channel`、`product`、`admin`，验证订单接口 403/200 与菜单裁剪。
  - 依赖：D1。
  - 完成标准：渠道商/商品专员订单接口全部被拒；管理员正常。

- [x] **D3 三端构建**
  - `web-admin`、`web-portal`、`h5` 执行 `npm run build`。
  - 依赖：A4、B2、B3、C2、C3、C4、C5。
  - 完成标准：三端构建通过，无 TypeScript/Vue 编译错误。

- [x] **D4 浏览器回归**
  - 后台：渠道商/商品专员菜单与直达 URL；管理员批发尾款；普通订单详情。
  - H5：待收货物流、通勤场景、活动规则、优惠券、商品分享。
  - 官网：商品购买入口、询盘表单标签。
  - 依赖：D1、D3。
  - 完成标准：规格第 11 节验收项全部勾选。

## 审批

- [x] 用户确认规格与任务清单后进入执行阶段。
