package com.sockbrand.modules.mp.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("mp_stat")
public class MpStat extends BaseEntity {
    private String appId;
    private java.time.LocalDate statDate;
    private Integer newUsers;
    private Integer totalUsers;
    private Integer msgCount;
    private Integer apiCount;
}
