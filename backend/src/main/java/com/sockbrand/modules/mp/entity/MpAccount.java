package com.sockbrand.modules.mp.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.sockbrand.common.crypto.EncryptedStringTypeHandler;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "mp_account", autoResultMap = true)
public class MpAccount extends BaseEntity {
    private String appId;
    @TableField(typeHandler = EncryptedStringTypeHandler.class)
    private String appSecret;
    private String accountType;
    private String name;
    private String serverUrl;
    @TableField(typeHandler = EncryptedStringTypeHandler.class)
    private String token;
    @TableField(typeHandler = EncryptedStringTypeHandler.class)
    private String aesKey;
    private String webAuthDomain;
    private String jsDomain;
    private String requestDomain;
    private String uploadDomain;
    private String downloadDomain;
    private String status;
    private Long quotaUsed;
    private Long quotaLimit;
    private String checkedFlag;
}
