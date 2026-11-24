package com.sockbrand.common.api;

import lombok.Getter;

/**
 * 错误码分段：
 * 0 成功；10xxx 平台；20xxx 租户；30xxx 商品/价格；40xxx 订单；50xxx 库存/发货；
 * 60xxx 微信；70xxx 支付；80xxx 存储；90xxx 供应链；401xx 认证；403xx 权限；500xx 系统。
 */
@Getter
public enum ErrorCode {
    OK(0, "OK"),
    PARAM_ERROR(40001, "参数校验失败"),
    NOT_FOUND(40400, "资源不存在"),
    SYSTEM_ERROR(50000, "系统繁忙，请稍后重试"),

    AUTH_REQUIRED(40101, "请先登录"),
    AUTH_FAILED(40102, "账号或密码错误"),
    TOKEN_EXPIRED(40103, "登录已过期，请重新登录"),
    LOGIN_LOCKED(40104, "登录失败次数过多，请稍后再试"),
    FORBIDDEN(40301, "无权限访问"),
    CROSS_TENANT(40302, "跨租户访问已拒绝并记录审计"),

    PLATFORM_TENANT_NOT_FOUND(10001, "租户不存在"),
    PLATFORM_TENANT_DISABLED(10002, "租户已停用"),
    PLATFORM_TENANT_EXPIRED(10003, "租户已到期"),
    PLATFORM_TENANT_OVERDUE(10004, "租户欠费，写操作受限"),
    PLATFORM_TENANT_CODE_EXISTS(10005, "租户编码已存在"),
    PLATFORM_PLAN_LIMIT(10006, "套餐配额不足"),
    PLATFORM_DELETE_CONFIRM(10007, "删除需二次确认并归档"),

    TENANT_QUOTA_EXCEEDED(20001, "配额已超限"),
    TENANT_SEAT_EXCEEDED(20002, "席位已超限"),
    TENANT_SPU_EXCEEDED(20003, "SPU 数已超限"),
    TENANT_STORAGE_EXCEEDED(20004, "存储空间已超限"),
    TENANT_PHONE_EXISTS(20005, "手机号已存在"),

    PRODUCT_NOT_FOUND(30001, "商品不存在"),
    PRODUCT_COMPLIANCE_INCOMPLETE(30002, "标识要素不完整，禁止上架"),
    PRODUCT_FIBER_NOT_100(30003, "纤维含量合计必须为 100%"),
    PRODUCT_SKU_DUPLICATE(30004, "SKU 组合已存在"),
    PRODUCT_PRICE_INVALID(30005, "价格不合法"),
    PRODUCT_OFF_SHELF(30006, "商品未上架"),
    PRODUCT_BABY_SAFETY_A(30007, "婴幼儿袜（36 个月及以下）安全类别必须为 A 类并执行 GB 31701"),

    ORDER_NOT_FOUND(40001, "订单不存在"),
    ORDER_STATUS_INVALID(40002, "订单状态不允许该操作"),
    ORDER_STOCK_SHORT(40003, "可售库存不足"),
    ORDER_IDEMPOTENT(40004, "重复提交"),
    ORDER_PAY_FAILED(40005, "支付失败"),
    ORDER_DEPOSIT_REQUIRED(40006, "大货订单需先付定金"),

    STOCK_NOT_ENOUGH(50001, "库存不足"),
    STOCK_DIFF_PENDING(50002, "盘点差异待审批"),
    STOCK_BATCH_REQUIRED(50003, "请选择批次缸号"),
    STOCK_CHANNEL_LOCKED(50004, "该渠道可售量已被预留"),

    WX_CONFIG_MISSING(60001, "微信公众号/小程序凭证未配置"),
    WX_API_ERROR(60002, "微信接口调用失败"),
    WX_ACCOUNT_OCCUPIED(60003, "公众号可能已被其他系统接管，请先执行接号检查"),
    WX_QUOTA_EXCEEDED(60004, "微信接口配额已用尽"),

    PAY_CALLBACK_INVALID(70001, "支付回调验签失败"),
    PAY_DUPLICATE(70002, "支付回调重复，已幂等处理"),

    STORAGE_DRIVER_ERROR(80001, "对象存储连接失败"),
    STORAGE_UPLOAD_ERROR(80002, "文件上传失败"),
    STORAGE_TYPE_NOT_ALLOWED(80003, "文件类型不允许"),

    SUPPLIER_QUALIFICATION_EXPIRED(90001, "供应商资质已过期，已阻断新采购"),
    SUPPLIER_NOT_FOUND(90002, "供应商不存在");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
