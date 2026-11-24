package com.sockbrand.modules.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("inv_check")
public class InvCheck extends BaseEntity {
    private String checkNo;
    private Long warehouseId;
    private String checkType;
    private String status;
    private Integer diffCount;
    private String creator;
    private String approver;
    private java.time.LocalDateTime approvedAt;
}
