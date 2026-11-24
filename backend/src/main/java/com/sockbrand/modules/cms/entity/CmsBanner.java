package com.sockbrand.modules.cms.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("cms_banner")
public class CmsBanner extends BaseEntity {
    private String name;
    private String imageUrl;
    private String linkUrl;
    private String endType;
    private Integer sort;
    private String status;
}
