package com.sockbrand.modules.platform.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.PlatformBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("platform_audit")
public class PlatformAudit extends PlatformBaseEntity {
    private Long operatorId;
    private String operatorName;
    private String action;
    private String target;
    private String result;
    private String detail;
    private String ip;
    private String userAgent;
    private Long tenantId;
}
