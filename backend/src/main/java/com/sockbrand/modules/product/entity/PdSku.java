package com.sockbrand.modules.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pd_sku")
public class PdSku extends BaseEntity {
    private Long spuId;
    private String skuCode;
    private String barcode;
    private Long colorId;
    private Long sizeId;
    private java.math.BigDecimal retailPrice;
    private java.math.BigDecimal memberPrice;
    private java.math.BigDecimal agentPrice;
    private java.math.BigDecimal costPrice;
    private java.math.BigDecimal minPrice;
    private String imageUrl;
    private String status;
}
