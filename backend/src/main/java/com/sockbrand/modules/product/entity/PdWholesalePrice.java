package com.sockbrand.modules.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pd_wholesale_price")
public class PdWholesalePrice extends BaseEntity {
    private Long spuId;
    private Integer minQty;
    private Integer maxQty;
    private java.math.BigDecimal price;
    private Integer sort;
}
