package com.sockbrand.modules.platform.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.PlatformBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("platform_plan")
public class PlatformPlan extends PlatformBaseEntity {
    private String planName;
    private java.math.BigDecimal priceMonthly;
    private String period;
    private Integer seatLimit;
    private Integer spuLimit;
    private Integer mpAccountLimit;
    private Integer storageQuotaGb;
    private Integer smsQuota;
    private Integer apiQuota;
    private Integer trialDays;
    private Integer sort;
    private String status;
    private String remark;
}
