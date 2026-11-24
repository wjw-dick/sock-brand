package com.sockbrand.modules.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("inv_loss")
public class InvLoss extends BaseEntity {
    private String lossNo;
    private Long warehouseId;
    private Long skuId;
    private Integer qty;
    private String reason;
    private String status;
    private String creator;
    private String approver;
}
