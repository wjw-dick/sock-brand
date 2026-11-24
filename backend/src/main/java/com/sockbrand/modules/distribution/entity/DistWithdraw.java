package com.sockbrand.modules.distribution.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("dist_withdraw")
public class DistWithdraw extends BaseEntity {
    private String withdrawNo;
    private Long distributorId;
    private java.math.BigDecimal amount;
    private String status;
}
