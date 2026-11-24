package com.sockbrand.modules.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_entry")
public class SysEntry extends BaseEntity {
    private String entryType;
    private String name;
    private String url;
    private String qrUrl;
    private String status;
    private java.time.LocalDateTime expireAt;
}
