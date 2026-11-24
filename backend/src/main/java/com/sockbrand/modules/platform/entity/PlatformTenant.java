package com.sockbrand.modules.platform.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.sockbrand.common.crypto.EncryptedStringTypeHandler;
import com.sockbrand.common.entity.PlatformBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "platform_tenant", autoResultMap = true)
public class PlatformTenant extends PlatformBaseEntity {
    private String tenantCode;
    private String tenantName;
    private String industry;
    private String contactName;
    @TableField(typeHandler = EncryptedStringTypeHandler.class)
    private String contactPhone;
    private Long planId;
    private String status;
    private java.time.LocalDateTime trialEndAt;
    private java.time.LocalDateTime expireAt;
    private Integer seatLimit;
    private Integer spuLimit;
    private Integer mpAccountLimit;
    private Integer storageQuotaGb;
    private Integer smsQuota;
    private Integer apiQuota;
    private String remark;
}
