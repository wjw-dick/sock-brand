package com.sockbrand.modules.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pd_spu")
public class PdSpu extends BaseEntity {
    private String spuNo;
    private String name;
    private String nameEn;
    private Long categoryId;
    private Long seriesId;
    private String needleCount;
    private String craft;
    private String material;
    private String thickness;
    private String season;
    private String scene;
    private String origin;
    private String manufacturer;
    private String manufacturerAddr;
    private String brand;
    private String spec;
    private String description;
    private String descriptionEn;
    private String safetyCategory;
    private String execStandard;
    private String qualityGrade;
    private String careMethod;
    private Integer hasCertReport;
    private String certReportNo;
    private String certOrg;
    private Integer babyMonths;
    private java.math.BigDecimal priceLow;
    private String status;
    private java.time.LocalDateTime listedAt;
    private Integer sort;
}
