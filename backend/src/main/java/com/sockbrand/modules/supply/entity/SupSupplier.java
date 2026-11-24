package com.sockbrand.modules.supply.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.sockbrand.common.crypto.EncryptedStringTypeHandler;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "sup_supplier", autoResultMap = true)
public class SupSupplier extends BaseEntity {
    private String supplierNo;
    private String name;
    private String type;
    private String contact;
    @TableField(typeHandler = EncryptedStringTypeHandler.class)
    private String phone;
    private Integer accountPeriod;
    private String licenseUrl;
    private java.time.LocalDate licenseExpire;
    private String reportUrl;
    private java.time.LocalDate reportExpire;
    private String status;
}
