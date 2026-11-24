package com.sockbrand.modules.mp.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("mp_fan")
public class MpFan extends BaseEntity {
    private String appId;
    private String openId;
    private String unionId;
    private String nickname;
    private String avatar;
    private Integer gender;
    private String region;
    private String remark;
    private String tags;
    private Integer subscribeStatus;
    private java.time.LocalDateTime subscribeTime;
}
