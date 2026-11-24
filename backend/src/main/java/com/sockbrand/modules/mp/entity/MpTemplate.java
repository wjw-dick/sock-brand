package com.sockbrand.modules.mp.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("mp_template")
public class MpTemplate extends BaseEntity {
    private String appId;
    private String templateId;
    private String title;
    private String content;
    private String example;
    private String industry;
}
