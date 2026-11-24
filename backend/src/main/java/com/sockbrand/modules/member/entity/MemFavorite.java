package com.sockbrand.modules.member.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("mem_favorite")
public class MemFavorite extends BaseEntity {
    private Long memberId;
    private Long spuId;
}
