package com.sockbrand.modules.cms.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("cms_asset")
public class CmsAsset extends BaseEntity {
    private String assetType;
    private String title;
    private String url;
    private String coverUrl;
    private String target;
    private Integer sort;
    private String status;
}
