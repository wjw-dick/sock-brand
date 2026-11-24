package com.sockbrand.modules.fulfill.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ful_package")
public class FulPackage extends BaseEntity {
    private Long orderId;
    private String packageNo;
    private java.math.BigDecimal weight;
    private String expressCompany;
    private String expressNo;
    private String status;
}
