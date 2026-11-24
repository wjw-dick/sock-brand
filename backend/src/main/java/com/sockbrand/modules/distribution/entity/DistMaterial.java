package com.sockbrand.modules.distribution.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("dist_material")
public class DistMaterial extends BaseEntity {
    private Long spuId;
    private String materialType;
    private String title;
    private String url;
    private String content;
    private String status;
}
