package com.sockbrand.modules.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pd_spu_fiber")
public class PdSpuFiber extends BaseEntity {
    private Long spuId;
    private String fiberName;
    private java.math.BigDecimal percent;
    private Integer sort;
}
