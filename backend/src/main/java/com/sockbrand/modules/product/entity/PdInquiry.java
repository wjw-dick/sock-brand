package com.sockbrand.modules.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.sockbrand.common.crypto.EncryptedStringTypeHandler;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "pd_inquiry", autoResultMap = true)
public class PdInquiry extends BaseEntity {
    private String inquiryNo;
    private String type;
    private String contactName;
    @TableField(typeHandler = EncryptedStringTypeHandler.class)
    private String phone;
    private String company;
    private String email;
    private String requirement;
    private String status;
    private String source;
    private String followRemark;
    private String assignee;
}
