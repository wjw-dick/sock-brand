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
@TableName(value = "platform_user", autoResultMap = true)
public class PlatformUser extends PlatformBaseEntity {
    private String username;
    private String password;
    private String nickname;
    private String roleCode;
    @TableField(typeHandler = EncryptedStringTypeHandler.class)
    private String phone;
    private String email;
    private String status;
    private java.time.LocalDateTime lastLoginAt;
}
