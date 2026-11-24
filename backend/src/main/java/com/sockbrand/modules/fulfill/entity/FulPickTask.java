package com.sockbrand.modules.fulfill.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ful_pick_task")
public class FulPickTask extends BaseEntity {
    private String taskNo;
    private Long orderId;
    private Long warehouseId;
    private String waveNo;
    private String status;
    private Long pickerId;
    private String pickerName;
    private String remark;
}
