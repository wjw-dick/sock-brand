package com.sockbrand.modules.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_param")
public class SysParam extends BaseEntity {
    private String paramGroup;
    private String paramKey;
    private String paramValue;
    private String valueType;
    private String remark;
}
