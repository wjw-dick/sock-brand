package com.sockbrand.modules.fulfill.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ful_return")
public class FulReturn extends BaseEntity {
    private String returnNo;
    private Long orderId;
    private Long refundId;
    private String status;
    private String qcResult;
    private String qcRemark;
}
