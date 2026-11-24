package com.sockbrand.modules.order.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ord_cart")
public class OrdCart extends BaseEntity {
    private Long memberId;
    private Long skuId;
    private Integer qty;
}
