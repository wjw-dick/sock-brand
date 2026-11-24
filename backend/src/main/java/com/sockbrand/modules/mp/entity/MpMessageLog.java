package com.sockbrand.modules.mp.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("mp_message_log")
public class MpMessageLog extends BaseEntity {
    private String appId;
    private String openId;
    private String msgType;
    private String direction;
    private String content;
    private Integer errCode;
    private String errMsg;
}
