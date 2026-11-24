package com.sockbrand.modules.distribution.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("dist_commission_rule")
public class DistCommissionRule extends BaseEntity {
    private String scope;
    private Long targetId;
    private Long levelId;
    private java.math.BigDecimal rate;
    private java.math.BigDecimal fixedAmount;
    private java.time.LocalDateTime startAt;
    private java.time.LocalDateTime endAt;
    private String status;
}
