package com.sockbrand.modules.cms.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("cms_factory")
public class CmsFactory extends BaseEntity {
    private String name;
    private Integer areaSqm;
    private Integer machineCount;
    private String needleTypes;
    private String monthlyCapacity;
    private String finishing;
    private String qcProcess;
    private String certifications;
    private String cases;
    private String videoUrl;
    private String intro;
    private String introEn;
}
