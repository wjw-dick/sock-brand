package com.sockbrand.modules.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.sockbrand.common.crypto.EncryptedStringTypeHandler;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "sys_user", autoResultMap = true)
public class SysUser extends BaseEntity {
    private String username;
    private String password;
    private String nickname;
    @TableField(typeHandler = EncryptedStringTypeHandler.class)
    private String phone;
    private String email;
    private String avatar;
    private String userType;
    private Long relationId;
    private Long warehouseId;
    private String status;
    private java.time.LocalDateTime lastLoginAt;
}
