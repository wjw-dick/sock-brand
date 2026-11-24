package com.sockbrand.modules.platform;

import java.util.List;
import java.util.Map;

import static java.util.Map.entry;
import static java.util.Map.of;

/**
 * 租户初始化模板：默认角色、菜单、参数、仓库、颜色尺码与字典。
 */
public final class TenantDefaults {

    private TenantDefaults() {
    }

    public static final List<String[]> ROLES = List.of(
            new String[]{"TENANT_ADMIN", "租户管理员", "全部业务权限"},
            new String[]{"OPS", "运营", "内容、活动、会员与商品运营"},
            new String[]{"PRODUCT", "商品专员", "商品建档与 SKU 矩阵"},
            new String[]{"WAREHOUSE", "仓管", "库存、盘点、调拨"},
            new String[]{"FINANCE", "财务", "账单、结算、发票"},
            new String[]{"SERVICE", "客服", "订单、售后、评价"},
            new String[]{"DIST_MGR", "分销管理", "分销商、佣金与结算"},
            new String[]{"SUPPLIER", "供应商", "供货单与对账"},
            new String[]{"CHANNEL", "渠道商", "报单、佣金与素材"},
            new String[]{"PICKER", "拣货员", "拣货与缺货登记"},
            new String[]{"PACKER", "打包员", "打包、面单与发货"}
    );

    /** {父级名称或 null, 名称, 英文名, 路径, 图标, 排序} */
    public static final List<String[]> PC_MENUS = List.of(
            new String[]{null, "工作台", "Dashboard", "/tenant/dashboard", "DataBoard", "1"},
            new String[]{null, "商品中心", "Products", "", "Goods", "2"},
            new String[]{"商品中心", "商品列表", "Product List", "/tenant/product", "List", "1"},
            new String[]{"商品中心", "商品字典", "Dictionary", "/tenant/product/dict", "Collection", "2"},
            new String[]{"商品中心", "OEM 询盘", "OEM Inquiry", "/tenant/inquiry", "ChatDotSquare", "3"},
            new String[]{null, "交易中心", "Trade", "", "ShoppingCart", "3"},
            new String[]{"交易中心", "订单管理", "Orders", "/tenant/order", "Tickets", "1"},
            new String[]{"交易中心", "售后处理", "After Sale", "/tenant/aftersale", "RefreshLeft", "2"},
            new String[]{"交易中心", "发货作业", "Fulfillment", "/tenant/fulfill", "Van", "3"},
            new String[]{null, "库存中心", "Inventory", "", "Box", "4"},
            new String[]{"库存中心", "仓库与库存", "Stock", "/tenant/inventory", "Grid", "1"},
            new String[]{"库存中心", "盘点与报损", "Stock Check", "/tenant/inventory/check", "Files", "2"},
            new String[]{"库存中心", "价格体系", "Pricing", "/tenant/pricing", "PriceTag", "3"},
            new String[]{null, "渠道与供应", "Channel & Supply", "", "Connection", "5"},
            new String[]{"渠道与供应", "分销渠道", "Distribution", "/tenant/distribution", "Share", "1"},
            new String[]{"渠道与供应", "供应商", "Suppliers", "/tenant/supply", "OfficeBuilding", "2"},
            new String[]{null, "会员营销", "Members", "", "UserFilled", "6"},
            new String[]{"会员营销", "会员列表", "Members", "/tenant/member", "User", "1"},
            new String[]{"会员营销", "优惠券", "Coupons", "/tenant/coupon", "Discount", "2"},
            new String[]{"会员营销", "营销活动", "Activities", "/tenant/activity", "Present", "3"},
            new String[]{null, "内容运营", "Content", "", "Document", "7"},
            new String[]{"内容运营", "工厂实力", "Factory", "/tenant/cms", "Factory", "1"},
            new String[]{"内容运营", "文章资讯", "Articles", "/tenant/article", "Notebook", "2"},
            new String[]{null, "公众号", "WeChat MP", "", "ChatDotRound", "8"},
            new String[]{"公众号", "账号管理", "Account", "/tenant/mp/account", "Postcard", "1"},
            new String[]{"公众号", "数据统计", "Statistics", "/tenant/mp/statistics", "TrendCharts", "2"},
            new String[]{"公众号", "标签管理", "Tags", "/tenant/mp/tag", "CollectionTag", "3"},
            new String[]{"公众号", "粉丝管理", "Fans", "/tenant/mp/user", "User", "4"},
            new String[]{"公众号", "消息管理", "Messages", "/tenant/mp/message", "Message", "5"},
            new String[]{"公众号", "模版消息", "Templates", "/tenant/mp/message-template", "Memo", "6"},
            new String[]{"公众号", "菜单管理", "Menu", "/tenant/mp/menu", "Menu", "7"},
            new String[]{"公众号", "自动回复", "Auto Reply", "/tenant/mp/auto-reply", "ChatLineRound", "8"},
            new String[]{"公众号", "素材管理", "Materials", "/tenant/mp/material", "Picture", "9"},
            new String[]{"公众号", "图文草稿", "Drafts", "/tenant/mp/draft", "EditPen", "10"},
            new String[]{"公众号", "发表记录", "Publish Records", "/tenant/mp/free-publish", "Promotion", "11"},
            new String[]{null, "报表中心", "Reports", "/tenant/report", "Histogram", "9"},
            new String[]{null, "系统设置", "System", "", "Setting", "10"},
            new String[]{"系统设置", "全局参数", "Parameters", "/tenant/system/param", "SetUp", "1"},
            new String[]{"系统设置", "菜单可视化", "Menu Builder", "/tenant/system/menu", "Menu", "2"},
            new String[]{"系统设置", "消息配置", "Message Config", "/tenant/system/message", "Bell", "3"},
            new String[]{"系统设置", "SSO 配置", "SSO", "/tenant/system/sso", "Key", "4"},
            new String[]{"系统设置", "对象存储", "Object Storage", "/tenant/system/storage", "Coin", "5"},
            new String[]{"系统设置", "多语言", "Languages", "/tenant/system/language", "Globe", "6"},
            new String[]{"系统设置", "用户与角色", "Users & Roles", "/tenant/system/user", "Avatar", "7"},
            new String[]{"系统设置", "审计日志", "Audit Logs", "/tenant/system/audit", "Document", "8"},
            new String[]{"系统设置", "多端入口", "Entries", "/tenant/system/entry", "Iphone", "9"}
    );

    public static final List<String[]> PORTAL_MENUS = List.of(
            new String[]{null, "首页", "Home", "/", "", "1"},
            new String[]{null, "工厂实力", "Factory", "/factory", "", "2"},
            new String[]{null, "产品中心", "Products", "/products", "", "3"},
            new String[]{null, "批发合作", "Wholesale", "/wholesale", "", "4"},
            new String[]{null, "OEM/ODM", "OEM/ODM", "/oem", "", "5"},
            new String[]{null, "案例与资讯", "News", "/news", "", "6"},
            new String[]{null, "联系我们", "Contact", "/contact", "", "7"}
    );

    public static final List<String[]> MINI_TABBAR = List.of(
            new String[]{null, "首页", "Home", "/pages/index/index", "home", "1"},
            new String[]{null, "分类", "Category", "/pages/category/category", "category", "2"},
            new String[]{null, "购物车", "Cart", "/pages/cart/cart", "cart", "3"},
            new String[]{null, "我的", "Mine", "/pages/mine/mine", "user", "4"}
    );

    public static final List<String[]> H5_MENUS = List.of(
            new String[]{null, "首页", "Home", "/", "", "1"},
            new String[]{null, "活动", "Activity", "/activity", "", "2"},
            new String[]{null, "分销招募", "Partner", "/partner", "", "3"},
            new String[]{null, "我的", "Mine", "/mine", "", "4"}
    );

    public static final List<String[]> WECHAT_MENUS = List.of(
            new String[]{null, "品牌官网", "Official Site", "https://example.com", "", "1"},
            new String[]{null, "选购袜子", "Shop", "https://example.com/products", "", "2"},
            new String[]{null, "合作咨询", "Contact", "https://example.com/contact", "", "3"}
    );

    public static final List<String[]> COLORS = List.of(
            new String[]{"C01", "米白", "Ivory", "#EFE9DD"},
            new String[]{"C02", "曜石黑", "Obsidian", "#1D1F22"},
            new String[]{"C03", "燕麦灰", "Oat Grey", "#B9B2A6"},
            new String[]{"C04", "藏青", "Navy", "#25344F"},
            new String[]{"C05", "雾霾蓝", "Mist Blue", "#8FA6B8"},
            new String[]{"C06", "焦糖", "Caramel", "#A9713F"}
    );

    /** size_code, size_name, size_type, foot_min, foot_max, shoe_min, shoe_max, age_min, age_max */
    public static final List<String[]> SIZES = List.of(
            new String[]{"S", "S（35-38）", "ADULT", "22.5", "24.0", "35", "38", null, null},
            new String[]{"M", "M（39-41）", "ADULT", "24.0", "25.5", "39", "41", null, null},
            new String[]{"L", "L（42-44）", "ADULT", "25.5", "27.0", "42", "44", null, null},
            new String[]{"XL", "XL（45-47）", "ADULT", "27.0", "28.5", "45", "47", null, null},
            new String[]{"B0-6", "婴童 0-6 月", "BABY", "8.0", "10.0", null, null, "0", "6"},
            new String[]{"B6-12", "婴童 6-12 月", "BABY", "10.0", "12.0", null, null, "6", "12"},
            new String[]{"B12-24", "婴童 12-24 月", "BABY", "12.0", "14.0", null, null, "12", "24"},
            new String[]{"B24-36", "婴童 24-36 月", "BABY", "14.0", "15.5", null, null, "24", "36"},
            new String[]{"K4-6", "儿童 4-6 岁", "CHILD", "15.5", "18.0", "26", "30", "48", "72"},
            new String[]{"K7-9", "儿童 7-9 岁", "CHILD", "18.0", "20.5", "31", "34", "84", "108"}
    );

    public static final List<String[]> CATEGORIES = List.of(
            new String[]{"男袜", "Men's Socks", "1"},
            new String[]{"女袜", "Women's Socks", "2"},
            new String[]{"儿童袜", "Kids' Socks", "3"},
            new String[]{"运动袜", "Sports Socks", "4"},
            new String[]{"商务袜", "Business Socks", "5"},
            new String[]{"礼盒装", "Gift Box", "6"}
    );

    public static final List<Map<String, Object>> PARAMS = List.of(
            param("site", "site.name", "孔雀鸟袜业", "站点名称"),
            param("site", "site.logo", "/brand-logo.png", "站点 Logo"),
            param("site", "site.icp", "浙ICP备2026000000号", "ICP 备案号"),
            param("site", "seo.title", "孔雀鸟袜业 - 自有袜机工厂 · 品牌零售 / 批发 / OEM", "SEO 标题"),
            param("site", "seo.keywords", "孔雀鸟,孔雀鸟袜业,袜子,袜业,船袜,运动袜,羊毛袜,袜子批发,袜子代发,OEM", "SEO 关键词"),
            param("site", "seo.description", "自有袜机车间与后整能力，支持品牌零售、批发一件代发与 OEM/ODM 贴牌定制。", "SEO 描述"),
            param("service", "service.phone", "400-800-2026", "客服电话"),
            param("service", "service.hours", "09:00-18:00", "客服时间"),
            param("price", "price.commission_rate", "8", "默认佣金比例（%）"),
            param("price", "price.agent_service_fee", "3", "代发服务费（元/单）"),
            param("price", "wholesale.moq", "100", "批发起订量（双）"),
            param("stock", "stock.safety_qty", "20", "安全库存阈值"),
            param("stock", "stock.unlock_minutes", "30", "未支付订单锁量释放时长（分钟）"),
            param("order", "order.pay_timeout_minutes", "30", "订单支付超时（分钟）"),
            param("order", "order.free_freight_amount", "99", "零售包邮门槛（元）"),
            param("order", "order.freight_fee", "8", "零售基础运费（元）"),
            param("price", "wholesale.deposit_rate", "30", "批发定金比例（%）"),
            param("compliance", "color.diff_template", "本款不同缸号存在轻微色差，属正常现象，以实物为准。", "色差说明模板"),
            param("distribution", "distribution.second_level_enabled", "false", "是否启用二级分销"),
            param("system", "payment.mock_mode", "true", "支付模拟模式（演示）")
    );

    public static Map<String, Object> param(String group, String key, String value, String remark) {
        return Map.of("group", group, "key", key, "value", value, "remark", remark);
    }

    public static Map<String, Object> entry(String key, Object value) {
        return Map.of("key", key, "value", value);
    }
}
