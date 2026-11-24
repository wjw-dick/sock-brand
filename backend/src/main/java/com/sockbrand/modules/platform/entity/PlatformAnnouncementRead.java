package com.sockbrand.modules.platform.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.PlatformBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("platform_announcement_read")
public class PlatformAnnouncementRead extends PlatformBaseEntity {
    private Long announcementId;
    private Long tenantId;
    private Long userId;
    private java.time.LocalDateTime readAt;
}
