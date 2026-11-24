package com.sockbrand.modules.mp.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("mp_auto_reply")
public class MpAutoReply extends BaseEntity {
    private String appId;
    private String scene;
    private String matchType;
    private String keyword;
    private String replyType;
    private String content;
    private String status;
}
