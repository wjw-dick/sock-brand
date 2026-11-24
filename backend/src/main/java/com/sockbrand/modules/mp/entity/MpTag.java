package com.sockbrand.modules.mp.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("mp_tag")
public class MpTag extends BaseEntity {
    private String appId;
    private Long tagId;
    private String name;
    private Integer fanCount;
}
