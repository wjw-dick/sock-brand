package com.sockbrand.modules.order.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ord_payment")
public class OrdPayment extends BaseEntity {
    private Long orderId;
    private String payNo;
    private String payChannel;
    private java.math.BigDecimal amount;
    private String status;
    private String tradeNo;
    private String callbackRaw;
    private java.time.LocalDateTime paidAt;
}
