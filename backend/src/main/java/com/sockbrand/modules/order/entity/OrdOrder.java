package com.sockbrand.modules.order.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.sockbrand.common.crypto.EncryptedStringTypeHandler;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "ord_order", autoResultMap = true)
public class OrdOrder extends BaseEntity {
    private String orderNo;
    private String orderType;
    private String source;
    private String status;
    private String payStatus;
    private Long memberId;
    private Long distributorId;
    private String receiverName;
    @TableField(typeHandler = EncryptedStringTypeHandler.class)
    private String receiverPhone;
    @TableField(typeHandler = EncryptedStringTypeHandler.class)
    private String receiverAddress;
    private String province;
    private String city;
    private String district;
    private java.math.BigDecimal totalAmount;
    private java.math.BigDecimal discountAmount;
    private java.math.BigDecimal freightAmount;
    private java.math.BigDecimal payableAmount;
    private java.math.BigDecimal paidAmount;
    private java.math.BigDecimal depositAmount;
    private java.math.BigDecimal commissionAmount;
    private String remark;
    private String cancelReason;
    private java.time.LocalDateTime cancelAt;
    private java.time.LocalDateTime payAt;
    private java.time.LocalDateTime shipAt;
    private java.time.LocalDateTime finishAt;
    private String idempotentKey;
}
