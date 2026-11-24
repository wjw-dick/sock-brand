package com.sockbrand.modules.mp.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("mp_publish_record")
public class MpPublishRecord extends BaseEntity {
    private String appId;
    private String msgId;
    private String articleTitle;
    private String status;
    private String failReason;
    private java.time.LocalDateTime publishAt;
}
