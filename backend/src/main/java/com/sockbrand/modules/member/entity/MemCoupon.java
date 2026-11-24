package com.sockbrand.modules.member.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("mem_coupon")
public class MemCoupon extends BaseEntity {
    private Long templateId;
    private Long memberId;
    private String status;
    private java.time.LocalDateTime receivedAt;
    private java.time.LocalDateTime usedAt;
    private Long orderId;
}
