package com.sockbrand.modules.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pd_series")
public class PdSeries extends BaseEntity {
    private String name;
    private String nameEn;
    private String description;
    private Integer sort;
    private String status;
}
