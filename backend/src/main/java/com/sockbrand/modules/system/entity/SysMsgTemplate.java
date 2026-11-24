package com.sockbrand.modules.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_msg_template")
public class SysMsgTemplate extends BaseEntity {
    private String node;
    private String channel;
    private String templateId;
    private String fieldMapping;
    private String title;
    private String status;
}
