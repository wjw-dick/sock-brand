package com.sockbrand.modules.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("inv_warehouse")
public class InvWarehouse extends BaseEntity {
    private String code;
    private String name;
    private String type;
    private String address;
    private String manager;
    private String status;
}
