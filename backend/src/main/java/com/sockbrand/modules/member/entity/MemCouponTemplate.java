package com.sockbrand.modules.member.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("mem_coupon_template")
public class MemCouponTemplate extends BaseEntity {
    private String name;
    private String type;
    private java.math.BigDecimal thresholdAmount;
    private java.math.BigDecimal discountAmount;
    private java.math.BigDecimal discountRate;
    private String scope;
    private Integer total;
    private Integer received;
    private java.time.LocalDateTime startAt;
    private java.time.LocalDateTime endAt;
    private String status;
}
