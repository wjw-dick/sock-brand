package com.sockbrand.modules.supply.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sup_reconciliation")
public class SupReconciliation extends BaseEntity {
    private String reconciliationNo;
    private Long supplierId;
    private String period;
    private java.math.BigDecimal amount;
    private String status;
    private String disputeReason;
}
