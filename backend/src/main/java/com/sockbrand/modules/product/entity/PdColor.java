package com.sockbrand.modules.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pd_color")
public class PdColor extends BaseEntity {
    private String colorCode;
    private String colorName;
    private String colorNameEn;
    private String rgb;
    private String imageUrl;
    private Integer sort;
    private String status;
}
