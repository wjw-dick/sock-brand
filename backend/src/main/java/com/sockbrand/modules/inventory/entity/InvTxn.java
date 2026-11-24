package com.sockbrand.modules.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("inv_txn")
public class InvTxn extends BaseEntity {
    private Long skuId;
    private Long warehouseId;
    private String batchNo;
    private String txnType;
    private Integer qty;
    private Integer beforeQty;
    private Integer afterQty;
    private String bizNo;
    private String remark;
    private String operator;
}
