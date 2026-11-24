package com.sockbrand.modules.cms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sockbrand.common.api.BizException;
import com.sockbrand.common.api.ErrorCode;
import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.util.CodeGenerator;
import com.sockbrand.modules.cms.entity.CmsArticle;
import com.sockbrand.modules.cms.entity.CmsAsset;
import com.sockbrand.modules.cms.entity.CmsBanner;
import com.sockbrand.modules.cms.entity.CmsFactory;
import com.sockbrand.modules.cms.mapper.CmsArticleMapper;
import com.sockbrand.modules.cms.mapper.CmsAssetMapper;
import com.sockbrand.modules.cms.mapper.CmsBannerMapper;
import com.sockbrand.modules.cms.mapper.CmsFactoryMapper;
import com.sockbrand.modules.order.service.OrderService;
import com.sockbrand.modules.product.entity.PdInquiry;
import com.sockbrand.modules.product.entity.PdQuote;
import com.sockbrand.modules.product.entity.PdSample;
import com.sockbrand.modules.product.mapper.PdInquiryMapper;
import com.sockbrand.modules.product.mapper.PdQuoteMapper;
import com.sockbrand.modules.product.mapper.PdSampleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CmsService {

    private final CmsFactoryMapper factoryMapper;
    private final CmsAssetMapper assetMapper;
    private final CmsArticleMapper articleMapper;
    private final CmsBannerMapper bannerMapper;
    private final PdInquiryMapper inquiryMapper;
    private final PdQuoteMapper quoteMapper;
    private final PdSampleMapper sampleMapper;
    private final OrderService orderService;
    private final CodeGenerator codeGenerator;
    private final ObjectMapper objectMapper;

    public CmsFactory factory() {
        CmsFactory factory = factoryMapper.selectOne(new LambdaQueryWrapper<CmsFactory>().last("limit 1"));
        if (factory == null) {
            factory = new CmsFactory();
            factory.setName("袜业品牌工厂");
            factoryMapper.insert(factory);
        }
        return factory;
    }

    public CmsFactory saveFactory(Map<String, Object> req) {
        CmsFactory factory = factory();
        factory.setName(str(req.get("name")));
        if (req.get("areaSqm") != null) {
            factory.setAreaSqm(Integer.parseInt(String.valueOf(req.get("areaSqm"))));
        }
        if (req.get("machineCount") != null) {
            factory.setMachineCount(Integer.parseInt(String.valueOf(req.get("machineCount"))));
        }
        factory.setNeedleTypes(str(req.get("needleTypes")));
        factory.setMonthlyCapacity(str(req.get("monthlyCapacity")));
        factory.setFinishing(str(req.get("finishing")));
        factory.setQcProcess(str(req.get("qcProcess")));
        factory.setCertifications(str(req.get("certifications")));
        factory.setCases(str(req.get("cases")));
        factory.setVideoUrl(str(req.get("videoUrl")));
        factory.setIntro(str(req.get("intro")));
        factory.setIntroEn(str(req.get("introEn")));
        factoryMapper.updateById(factory);
        return factory;
    }

    public List<CmsAsset> assets(String assetType) {
        return assetMapper.selectList(new LambdaQueryWrapper<CmsAsset>()
                .eq(assetType != null && !assetType.isBlank(), CmsAsset::getAssetType, assetType)
                .orderByAsc(CmsAsset::getSort).orderByDesc(CmsAsset::getId));
    }

    public CmsAsset saveAsset(Map<String, Object> req) {
        Long id = lng(req.get("id"));
        CmsAsset asset = id == null ? new CmsAsset() : assetMapper.selectById(id);
        if (asset == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        asset.setAssetType(str(req.get("assetType")) == null ? "WORKSHOP" : str(req.get("assetType")));
        asset.setTitle(str(req.get("title")));
        asset.setUrl(str(req.get("url")));
        asset.setCoverUrl(str(req.get("coverUrl")));
        asset.setTarget(str(req.get("target")) == null ? "BOTH" : str(req.get("target")));
        asset.setSort(req.get("sort") == null ? 0 : Integer.parseInt(String.valueOf(req.get("sort"))));
        asset.setStatus(str(req.get("status")) == null ? "active" : str(req.get("status")));
        if (asset.getId() == null) {
            assetMapper.insert(asset);
        } else {
            assetMapper.updateById(asset);
        }
        return asset;
    }

    public void deleteAsset(Long id) {
        assetMapper.deleteById(id);
    }

    public PageResult<CmsArticle> articlePage(Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        LambdaQueryWrapper<CmsArticle> w = new LambdaQueryWrapper<>();
        if (str(p.get("articleType")) != null) {
            w.eq(CmsArticle::getArticleType, p.get("articleType"));
        }
        if (str(p.get("status")) != null) {
            w.eq(CmsArticle::getStatus, p.get("status"));
        }
        if (str(p.get("keyword")) != null) {
            w.like(CmsArticle::getTitle, p.get("keyword"));
        }
        w.orderByDesc(CmsArticle::getId);
        Page<CmsArticle> page = articleMapper.selectPage(new Page<>(pageNo, size), w);
        return PageResult.of(page.getRecords(), page.getTotal(), pageNo, size);
    }

    public CmsArticle saveArticle(Map<String, Object> req) {
        Long id = lng(req.get("id"));
        CmsArticle article = id == null ? new CmsArticle() : articleMapper.selectById(id);
        if (article == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        article.setArticleType(str(req.get("articleType")) == null ? "NEWS" : str(req.get("articleType")));
        article.setTitle(str(req.get("title")));
        article.setTitleEn(str(req.get("titleEn")));
        article.setSummary(str(req.get("summary")));
        article.setSummaryEn(str(req.get("summaryEn")));
        article.setContent(sanitize(str(req.get("content"))));
        article.setContentEn(sanitize(str(req.get("contentEn"))));
        article.setCover(str(req.get("cover")));
        article.setAuthor(str(req.get("author")));
        article.setSeoTitle(str(req.get("seoTitle")));
        article.setSeoKeywords(str(req.get("seoKeywords")));
        article.setSeoDescription(str(req.get("seoDescription")));
        article.setStatus(str(req.get("status")) == null ? "DRAFT" : str(req.get("status")));
        if ("PUBLISHED".equals(article.getStatus())) {
            article.setPublishAt(req.get("publishAt") == null ? LocalDateTime.now()
                    : LocalDateTime.parse(String.valueOf(req.get("publishAt")).replace(" ", "T")));
        }
        if (article.getId() == null) {
            articleMapper.insert(article);
        } else {
            articleMapper.updateById(article);
        }
        return article;
    }

    public void publishArticle(Long id) {
        CmsArticle article = articleMapper.selectById(id);
        if (article == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        article.setStatus("PUBLISHED");
        article.setPublishAt(LocalDateTime.now());
        articleMapper.updateById(article);
    }

    public void deleteArticle(Long id) {
        articleMapper.deleteById(id);
    }

    public List<CmsBanner> banners(String endType) {
        return bannerMapper.selectList(new LambdaQueryWrapper<CmsBanner>()
                .eq(endType != null && !endType.isBlank(), CmsBanner::getEndType, endType)
                .orderByAsc(CmsBanner::getSort));
    }

    public CmsBanner saveBanner(Map<String, Object> req) {
        Long id = lng(req.get("id"));
        CmsBanner banner = id == null ? new CmsBanner() : bannerMapper.selectById(id);
        if (banner == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        banner.setName(str(req.get("name")));
        banner.setImageUrl(str(req.get("imageUrl")));
        banner.setLinkUrl(str(req.get("linkUrl")));
        banner.setEndType(str(req.get("endType")) == null ? "PORTAL" : str(req.get("endType")));
        banner.setSort(req.get("sort") == null ? 0 : Integer.parseInt(String.valueOf(req.get("sort"))));
        banner.setStatus(str(req.get("status")) == null ? "active" : str(req.get("status")));
        if (banner.getId() == null) {
            bannerMapper.insert(banner);
        } else {
            bannerMapper.updateById(banner);
        }
        return banner;
    }

    public void deleteBanner(Long id) {
        bannerMapper.deleteById(id);
    }

    // ------------------------- 询盘 -------------------------
    public PageResult<Map<String, Object>> inquiryPage(Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        LambdaQueryWrapper<PdInquiry> w = new LambdaQueryWrapper<>();
        if (str(p.get("type")) != null) {
            w.eq(PdInquiry::getType, p.get("type"));
        }
        if (str(p.get("status")) != null) {
            w.eq(PdInquiry::getStatus, p.get("status"));
        }
        w.orderByDesc(PdInquiry::getId);
        Page<PdInquiry> page = inquiryMapper.selectPage(new Page<>(pageNo, size), w);
        List<Map<String, Object>> list = page.getRecords().stream().map(i -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("inquiry", i);
            m.put("quotes", quoteMapper.selectList(new LambdaQueryWrapper<PdQuote>()
                    .eq(PdQuote::getInquiryId, i.getId()).orderByDesc(PdQuote::getId)));
            m.put("samples", sampleMapper.selectList(new LambdaQueryWrapper<PdSample>()
                    .eq(PdSample::getInquiryId, i.getId()).orderByDesc(PdSample::getId)));
            return m;
        }).toList();
        return PageResult.of(list, page.getTotal(), pageNo, size);
    }

    public PdInquiry submitInquiry(Map<String, Object> req) {
        PdInquiry inquiry = new PdInquiry();
        inquiry.setInquiryNo(codeGenerator.orderNo("IQ"));
        inquiry.setType(str(req.get("type")) == null ? "OEM" : str(req.get("type")));
        inquiry.setContactName(str(req.get("contactName")));
        inquiry.setPhone(str(req.get("phone")));
        inquiry.setCompany(str(req.get("company")));
        inquiry.setEmail(str(req.get("email")));
        inquiry.setRequirement(str(req.get("requirement")));
        inquiry.setStatus("NEW");
        inquiry.setSource(str(req.get("source")) == null ? "PORTAL" : str(req.get("source")));
        inquiryMapper.insert(inquiry);
        return inquiry;
    }

    public void updateInquiry(Long id, Map<String, Object> req) {
        PdInquiry inquiry = inquiryMapper.selectById(id);
        if (inquiry == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        if (req.get("status") != null) {
            inquiry.setStatus(str(req.get("status")));
        }
        if (req.get("followRemark") != null) {
            inquiry.setFollowRemark(str(req.get("followRemark")));
        }
        if (req.get("assignee") != null) {
            inquiry.setAssignee(str(req.get("assignee")));
        }
        inquiryMapper.updateById(inquiry);
    }

    public PdQuote createQuote(Long inquiryId, Map<String, Object> req) {
        PdQuote quote = new PdQuote();
        quote.setInquiryId(inquiryId);
        quote.setQuoteNo(codeGenerator.orderNo("QT"));
        quote.setAmount(new BigDecimal(String.valueOf(req.getOrDefault("amount", 0))));
        quote.setDetail(str(req.get("detail")));
        quote.setValidDays(req.get("validDays") == null ? 30 : Integer.parseInt(String.valueOf(req.get("validDays"))));
        quote.setStatus("SENT");
        quoteMapper.insert(quote);
        PdInquiry inquiry = inquiryMapper.selectById(inquiryId);
        inquiry.setStatus("QUOTED");
        inquiryMapper.updateById(inquiry);
        return quote;
    }

    public PdSample createSample(Long inquiryId, Map<String, Object> req) {
        PdSample sample = new PdSample();
        sample.setInquiryId(inquiryId);
        sample.setSampleNo(codeGenerator.orderNo("SP"));
        sample.setStatus(str(req.get("status")) == null ? "PLANNED" : str(req.get("status")));
        sample.setFeedback(str(req.get("feedback")));
        if (sample.getStatus().equals("SENT")) {
            sample.setSentAt(LocalDateTime.now());
        }
        sampleMapper.insert(sample);
        PdInquiry inquiry = inquiryMapper.selectById(inquiryId);
        inquiry.setStatus("SAMPLING");
        inquiryMapper.updateById(inquiry);
        return sample;
    }

    @Transactional
    public Map<String, Object> convertInquiry(Long inquiryId, Map<String, Object> orderReq) {
        PdInquiry inquiry = inquiryMapper.selectById(inquiryId);
        if (inquiry == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        orderReq.put("orderType", "WHOLESALE");
        orderReq.put("source", "OEM");
        orderReq.put("remark", "OEM 询盘 " + inquiry.getInquiryNo() + " 转单；" + inquiry.getRequirement());
        Map<String, Object> order = orderService.create(orderReq);
        inquiry.setStatus("WON");
        inquiryMapper.updateById(inquiry);
        return Map.of("inquiry", inquiry, "order", order);
    }

    private String str(Object v) {
        return v == null ? null : String.valueOf(v);
    }

    /**
     * 富文本入库前消毒，避免后台录入内容在官网/H5 形成存储型 XSS。
     */
    private String sanitize(String html) {
        if (html == null || html.isBlank()) {
            return html;
        }
        org.jsoup.nodes.Document.OutputSettings settings = new org.jsoup.nodes.Document.OutputSettings();
        settings.prettyPrint(false);
        return org.jsoup.Jsoup.clean(html, "", org.jsoup.safety.Safelist.relaxed()
                .addTags("video", "source")
                .addAttributes("video", "src", "controls", "poster", "width", "height")
                .addAttributes("source", "src", "type")
                .addProtocols("img", "src", "http", "https", "data")
                .addProtocols("a", "href", "http", "https", "mailto"), settings);
    }

    private Long lng(Object v) {
        return v == null || String.valueOf(v).isBlank() ? null : Long.valueOf(String.valueOf(v));
    }

    private long num(Object v, long def) {
        if (v == null || String.valueOf(v).isBlank()) {
            return def;
        }
        try {
            return Long.parseLong(String.valueOf(v));
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
