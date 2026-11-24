package com.sockbrand.modules.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sockbrand.modules.order.entity.OrdItem;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface OrdItemMapper extends BaseMapper<OrdItem> {
}
