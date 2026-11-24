package com.sockbrand.modules.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.sockbrand.common.crypto.EncryptedStringTypeHandler;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "sys_storage_config", autoResultMap = true)
public class SysStorageConfig extends BaseEntity {
    private String driver;
    @TableField(typeHandler = EncryptedStringTypeHandler.class)
    private String configJson;
    private String status;
    private java.time.LocalDateTime lastTestAt;
}
