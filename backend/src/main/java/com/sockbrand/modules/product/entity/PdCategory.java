package com.sockbrand.modules.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pd_category")
public class PdCategory extends BaseEntity {
    private Long parentId;
    private String name;
    private String nameEn;
    private String icon;
    private Integer sort;
    private String status;
}
