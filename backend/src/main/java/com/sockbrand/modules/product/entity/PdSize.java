package com.sockbrand.modules.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pd_size")
public class PdSize extends BaseEntity {
    private String sizeCode;
    private String sizeName;
    private String sizeType;
    private java.math.BigDecimal footMin;
    private java.math.BigDecimal footMax;
    private Integer shoeMin;
    private Integer shoeMax;
    private Integer ageMinMonth;
    private Integer ageMaxMonth;
    private Integer sort;
    private String status;
}
