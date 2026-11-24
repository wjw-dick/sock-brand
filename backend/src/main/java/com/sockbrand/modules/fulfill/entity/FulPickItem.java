package com.sockbrand.modules.fulfill.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ful_pick_item")
public class FulPickItem extends BaseEntity {
    private Long taskId;
    private Long skuId;
    private String skuCode;
    private String spuName;
    private String colorName;
    private String sizeName;
    private Integer qty;
    private Integer pickedQty;
    private Integer diffQty;
}
