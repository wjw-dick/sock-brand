package com.sockbrand.modules.fulfill.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ful_return_item")
public class FulReturnItem extends BaseEntity {
    private Long returnId;
    private Long skuId;
    private Integer qty;
    private String qcResult;
}
