package com.sockbrand.modules.platform.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.PlatformBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("platform_bill")
public class PlatformBill extends PlatformBaseEntity {
    private String billNo;
    private Long tenantId;
    private String period;
    private String item;
    private java.math.BigDecimal quantity;
    private java.math.BigDecimal unitPrice;
    private java.math.BigDecimal amount;
    private String status;
    private java.time.LocalDate dueDate;
    private java.time.LocalDateTime paidAt;
    private String remark;
}
