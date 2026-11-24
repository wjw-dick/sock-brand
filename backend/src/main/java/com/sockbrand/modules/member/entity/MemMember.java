package com.sockbrand.modules.member.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.sockbrand.common.crypto.EncryptedStringTypeHandler;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "mem_member", autoResultMap = true)
public class MemMember extends BaseEntity {
    private String unionId;
    private String openId;
    @TableField(typeHandler = EncryptedStringTypeHandler.class)
    private String phone;
    private String phoneHash;
    private String nickname;
    private String avatar;
    private Integer gender;
    private String city;
    private String level;
    private Integer points;
    private java.time.LocalDate birthday;
    private java.math.BigDecimal footLength;
    private Integer shoeSize;
    private String source;
    private String status;
    private java.time.LocalDateTime lastLoginAt;
}
