package com.sockbrand.modules.cms.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sockbrand.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("cms_article")
public class CmsArticle extends BaseEntity {
    private String articleType;
    private String title;
    private String titleEn;
    private String summary;
    private String summaryEn;
    private String content;
    private String contentEn;
    private String cover;
    private String author;
    private String status;
    private java.time.LocalDateTime publishAt;
    private String seoTitle;
    private String seoKeywords;
    private String seoDescription;
}
