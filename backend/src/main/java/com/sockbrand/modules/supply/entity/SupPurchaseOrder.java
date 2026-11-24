package com.sockbrand.modules.supply.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sup_purchase_order")
public class SupPurchaseOrder extends BaseEntity {
    private String poNo;
    private Long supplierId;
    private String poType;
    private java.math.BigDecimal totalAmount;
    private java.time.LocalDate deliveryDate;
    private String status;
    private String rejectReason;
}
