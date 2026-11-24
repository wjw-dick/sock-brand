package com.sockbrand.modules.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pd_quote")
public class PdQuote extends BaseEntity {
    private Long inquiryId;
    private String quoteNo;
    private java.math.BigDecimal amount;
    private String detail;
    private Integer validDays;
    private String status;
}
