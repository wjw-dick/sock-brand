package com.sockbrand.modules.member.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("mkt_activity")
public class MktActivity extends BaseEntity {
    private String name;
    private String type;
    private String rules;
    private java.time.LocalDateTime startAt;
    private java.time.LocalDateTime endAt;
    private String status;
}
