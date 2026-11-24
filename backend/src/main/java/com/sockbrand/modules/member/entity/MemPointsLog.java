package com.sockbrand.modules.member.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("mem_points_log")
public class MemPointsLog extends BaseEntity {
    private Long memberId;
    private Integer points;
    private String type;
    private String bizNo;
    private String remark;
}
