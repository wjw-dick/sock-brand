package com.sockbrand.modules.distribution.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("dist_settlement")
public class DistSettlement extends BaseEntity {
    private String settlementNo;
    private Long distributorId;
    private String period;
    private java.math.BigDecimal amount;
    private String status;
    private java.time.LocalDateTime confirmedAt;
}
