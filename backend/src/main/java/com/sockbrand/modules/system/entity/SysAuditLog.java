package com.sockbrand.modules.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_audit_log")
public class SysAuditLog extends BaseEntity {
    private Long userId;
    private String username;
    private String module;
    private String action;
    private String target;
    private String result;
    private String detail;
    private String ip;
    private String userAgent;
    private Long costMs;
}
