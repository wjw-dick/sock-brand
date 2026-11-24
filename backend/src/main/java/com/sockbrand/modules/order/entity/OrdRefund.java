package com.sockbrand.modules.order.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ord_refund")
public class OrdRefund extends BaseEntity {
    private String refundNo;
    private Long orderId;
    private Long orderItemId;
    private String type;
    private String reasonCategory;
    private String reason;
    private java.math.BigDecimal amount;
    private String status;
    private String logisticsNo;
    private String remark;
}
