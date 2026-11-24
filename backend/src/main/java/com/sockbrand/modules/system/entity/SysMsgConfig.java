package com.sockbrand.modules.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.sockbrand.common.crypto.EncryptedStringTypeHandler;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "sys_msg_config", autoResultMap = true)
public class SysMsgConfig extends BaseEntity {
    private String channel;
    private Integer enabled;
    @TableField(typeHandler = EncryptedStringTypeHandler.class)
    private String configJson;
}
