package com.sockbrand.modules.distribution.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.sockbrand.common.crypto.EncryptedStringTypeHandler;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "dist_distributor", autoResultMap = true)
public class DistDistributor extends BaseEntity {
    private Long userId;
    private String distributorNo;
    private String name;
    private Long levelId;
    private Long parentId;
    @TableField(typeHandler = EncryptedStringTypeHandler.class)
    private String phone;
    private String settleType;
    private java.math.BigDecimal creditLimit;
    private java.math.BigDecimal usedCredit;
    private String inviteCode;
    private String status;
}
