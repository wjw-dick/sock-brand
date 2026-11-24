package com.sockbrand.modules.platform.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.PlatformBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("platform_announcement")
public class PlatformAnnouncement extends PlatformBaseEntity {
    private String title;
    private String content;
    private String targetType;
    private String targetIds;
    private String status;
    private java.time.LocalDateTime publishAt;
    private Integer readCount;
}
