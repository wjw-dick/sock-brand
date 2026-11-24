package com.sockbrand.modules.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("inv_stock")
public class InvStock extends BaseEntity {
    private Long skuId;
    private Long warehouseId;
    private String batchNo;
    private String colorBatch;
    private Integer physicalQty;
    private Integer lockedQty;
    private Integer inTransitQty;
    private Integer safetyQty;
}
