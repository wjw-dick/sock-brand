package com.sockbrand.modules.distribution.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("dist_commission")
public class DistCommission extends BaseEntity {
    private Long distributorId;
    private Long orderId;
    private String orderNo;
    private java.math.BigDecimal amount;
    private String status;
    private java.time.LocalDateTime settleAt;
}
