package com.sockbrand.modules.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pd_spu_image")
public class PdSpuImage extends BaseEntity {
    private Long spuId;
    private Long colorId;
    private String imageType;
    private String url;
    private Integer sort;
}
