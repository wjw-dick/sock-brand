package com.sockbrand.modules.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.sockbrand.common.crypto.EncryptedStringTypeHandler;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "sys_sso_config", autoResultMap = true)
public class SysSsoConfig extends BaseEntity {
    private Integer enabled;
    private String protocol;
    private String rootUrl;
    private String serviceUrl;
    private String clientId;
    @TableField(typeHandler = EncryptedStringTypeHandler.class)
    private String clientSecret;
    private String accountMapping;
}
