package com.sockbrand.modules.platform.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.PlatformBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("platform_quota_usage")
public class PlatformQuotaUsage extends PlatformBaseEntity {
    private Long tenantId;
    private Integer seatsUsed;
    private Integer spuUsed;
    private Integer mpUsed;
    private java.math.BigDecimal storageUsedMb;
    private Integer smsUsed;
    private Long apiUsed;
    private java.time.LocalDate statDate;
}
