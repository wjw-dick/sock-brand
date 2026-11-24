package com.sockbrand.modules.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_menu")
public class SysMenu extends BaseEntity {
    private String endType;
    private Long parentId;
    private String menuName;
    private String menuNameEn;
    private String path;
    private String icon;
    private Integer sort;
    private Integer visible;
    private String menuType;
    private String permCode;
}
