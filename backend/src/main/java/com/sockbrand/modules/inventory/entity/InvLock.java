package com.sockbrand.modules.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("inv_lock")
public class InvLock extends BaseEntity {
    private Long skuId;
    private Long warehouseId;
    private String batchNo;
    private String channel;
    private Integer qty;
    private String bizNo;
    private String status;
}
