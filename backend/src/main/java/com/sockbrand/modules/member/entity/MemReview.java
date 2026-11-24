package com.sockbrand.modules.member.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("mem_review")
public class MemReview extends BaseEntity {
    private Long spuId;
    private Long skuId;
    private Long memberId;
    private Long orderId;
    private Integer rating;
    private String content;
    private String images;
    private String reply;
    private String status;
}
