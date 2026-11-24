# 巡检问题修复 验收清单

对应规格：`specs/qa-fixes-20261123/spec.md`、任务：`tasks.md`

## 权限（P0）

- [x] `channel` 调用 `GET /api/v1/tenant/order/page`、`/order/4`、`/fulfill/pick/page` 均返回 `code=40301`（实测）。
- [x] `product` 调用上述三个接口均返回 `code=40301`（实测）。
- [x] `admin` 调用订单分页、订单详情、拣货分页均返回 `code=0`（实测）。
- [x] `channel` 登录响应菜单为「工作台 / 商品中心 / 渠道与供应 / 报表中心」，无「交易中心」（实测）。
- [x] `product` 登录响应菜单为「工作台 / 商品中心 / 库存中心 / 报表中心」，无「交易中心」（实测）。
- [x] 后台以 `channel` 登录后侧栏无「交易中心」，直接访问 `/tenant/order` 被重定向到 `/tenant/dashboard`，订单列表不渲染（浏览器实测）。
- [x] 代码审查：`TenantOrderController`、`FulfillController` 的读接口均带 `@RequiresRole`。

## 订单体验（P1）

- [x] 订单详情接口返回最新 `shipment`：会员调用 `/api/v1/mall/order/4` 得到 `expressCompany=顺丰`、`expressNo=SF1795359266398`、`traces` 一条（实测）。
- [x] H5「待收货」订单卡出现「查看物流」「订单详情」入口，点开后显示顺丰运单号与轨迹，无白屏（浏览器实测）。
- [x] 后台尾号 6414 批发订单列表显示「待收尾款 ¥1,512.00」和「补收尾款」按钮，发货按钮为「需先收清尾款」禁用态（浏览器实测）。
- [x] 后台订单详情显示「定金金额 ¥648.00 / 待收尾款 ¥1,512.00 / 尾款状态 待补收」（浏览器实测）。

## 内容与入口（P2）

- [x] 商品 4 名称在后台、官网、H5 均为「婴童无骨缝精梳棉袜 / Baby Seamless Combed Cotton Socks」，成分为精梳棉 95% / 氨纶 5%（接口与页面实测）。
- [x] 商品描述、拣货快照、分销素材中不再残留「婴童无骨缝纯棉袜」（数据库扫描 0 命中）。
- [x] 官网商品详情 CTA 为「移动商城选购 / 复制商品链接 / 获取批发报价」，无「微信小程序选购」「下载 App」死按钮（浏览器实测）。
- [x] 「移动商城选购」打开 `${mallBase}/#/product/4`，该直链可渲染 H5 商品详情（浏览器实测）。
- [x] H5 场景「通勤商务」关键词为「通勤」，接口返回 2 款通勤商品（云感、暖冬），无婴童/运动袜（实测）。
- [x] H5 场景「儿童成长」关键词为「婴童」，接口返回 1 款婴童袜（实测）。
- [x] H5 活动规则经 `activityRulesText` 转为「全场 9 折；全部商品参与」「满 2 件，第 2 件半价」「满 ¥199 赠 限定袜袋」，不再出现原始 JSON 或内部键名。
- [x] H5 优惠券按类型展示：`DISCOUNT` 且 `discountRate=0.9` 显示「9 折」，门槛 `99` 显示「满 ¥99 可用」。
- [x] 官网 i18n：所有 `t('xxx')` 使用的键均存在（211 个引用、0 缺失），询盘不再直出 `common.contactName` 等键。
- [x] H5 商品页非小程序环境下「在微信中打开」改为复制 `#/product?spuId=` 链接并提示。

## 构建与运行

- [x] `mvn -B -DskipTests package` 成功，Flyway 修复失败记录后按序应用 V5、V6、V7。
- [x] `http://127.0.0.1:8090/actuator/health` 返回 `{"status":"UP"}`。
- [x] `web-admin`、`web-portal`、`h5` 三端 `npm run build` 均成功。
