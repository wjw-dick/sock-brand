package com.sockbrand.modules.distribution.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("dist_level")
public class DistLevel extends BaseEntity {
    private String levelName;
    private java.math.BigDecimal discount;
    private java.math.BigDecimal commissionRate;
    private String status;
}
