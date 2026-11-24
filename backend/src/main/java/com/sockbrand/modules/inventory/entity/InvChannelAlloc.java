package com.sockbrand.modules.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("inv_channel_alloc")
public class InvChannelAlloc extends BaseEntity {
    private Long skuId;
    private String channel;
    private java.math.BigDecimal ratio;
}
