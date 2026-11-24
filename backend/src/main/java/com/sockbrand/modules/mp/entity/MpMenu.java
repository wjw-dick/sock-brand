package com.sockbrand.modules.mp.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("mp_menu")
public class MpMenu extends BaseEntity {
    private String appId;
    private String menuJson;
    private String status;
    private java.time.LocalDateTime publishedAt;
}
