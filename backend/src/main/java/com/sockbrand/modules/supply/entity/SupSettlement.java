package com.sockbrand.modules.supply.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sup_settlement")
public class SupSettlement extends BaseEntity {
    private String settlementNo;
    private Long supplierId;
    private Long reconciliationId;
    private java.math.BigDecimal amount;
    private String invoiceStatus;
    private java.time.LocalDateTime paidAt;
    private String status;
}
