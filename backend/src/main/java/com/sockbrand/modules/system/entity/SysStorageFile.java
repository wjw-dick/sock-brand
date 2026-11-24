package com.sockbrand.modules.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_storage_file")
public class SysStorageFile extends BaseEntity {
    private String driver;
    private String path;
    private String url;
    private Long sizeBytes;
    private String contentType;
    private String bizType;
}
