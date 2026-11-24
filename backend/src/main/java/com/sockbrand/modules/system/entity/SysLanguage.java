package com.sockbrand.modules.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_language")
public class SysLanguage extends BaseEntity {
    private String langCode;
    private String langName;
    private Integer enabled;
    private Integer isDefault;
    private Integer sort;
}
