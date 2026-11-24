package com.sockbrand.modules.order.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ord_item")
public class OrdItem extends BaseEntity {
    private Long orderId;
    private Long skuId;
    private Long spuId;
    private String spuName;
    private String colorName;
    private String sizeName;
    private String imageUrl;
    private java.math.BigDecimal price;
    private Integer qty;
    private java.math.BigDecimal amount;
    private java.math.BigDecimal discountAmount;
    private Integer refundQty;
}
