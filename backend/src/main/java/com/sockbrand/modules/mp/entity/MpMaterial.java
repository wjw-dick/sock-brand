package com.sockbrand.modules.mp.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("mp_material")
public class MpMaterial extends BaseEntity {
    private String appId;
    private String materialType;
    private String mediaId;
    private String name;
    private String url;
    private String thumbUrl;
    private Integer permanent;
    private Long sizeBytes;
}
