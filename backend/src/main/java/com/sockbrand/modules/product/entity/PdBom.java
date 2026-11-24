package com.sockbrand.modules.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pd_bom")
public class PdBom extends BaseEntity {
    private Long setSkuId;
    private Long itemSkuId;
    private Integer qty;
}
