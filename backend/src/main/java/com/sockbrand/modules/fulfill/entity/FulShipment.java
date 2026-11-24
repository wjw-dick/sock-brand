package com.sockbrand.modules.fulfill.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ful_shipment")
public class FulShipment extends BaseEntity {
    private Long orderId;
    private String expressCompany;
    private String expressNo;
    private String status;
    private String traces;
}
