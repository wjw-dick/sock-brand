package com.sockbrand.modules.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("inv_check_item")
public class InvCheckItem extends BaseEntity {
    private Long checkId;
    private Long skuId;
    private String batchNo;
    private Integer bookQty;
    private Integer actualQty;
    private Integer diffQty;
}
