package com.sockbrand.modules.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pd_sample")
public class PdSample extends BaseEntity {
    private Long inquiryId;
    private String sampleNo;
    private String status;
    private String feedback;
    private java.time.LocalDateTime sentAt;
}
