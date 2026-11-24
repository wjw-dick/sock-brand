package com.sockbrand.modules.cms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sockbrand.common.api.BizException;
import com.sockbrand.common.api.ErrorCode;
import com.sockbrand.common.api.PageResult;
import com.sockbrand.modules.cms.entity.CmsArticle;
import com.sockbrand.modules.cms.entity.CmsAsset;
import com.sockbrand.modules.cms.entity.CmsBanner;
import com.sockbrand.modules.cms.mapper.CmsArticleMapper;
import com.sockbrand.modules.cms.mapper.CmsBannerMapper;
import com.sockbrand.modules.inventory.service.InventoryService;
import com.sockbrand.modules.member.entity.MemReview;
import com.sockbrand.modules.member.service.MemberService;
import com.sockbrand.modules.product.entity.*;
import com.sockbrand.modules.product.mapper.*;
import com.sockbrand.modules.product.service.ProductDictService;
import com.sockbrand.modules.system.entity.SysMenu;
import com.sockbrand.modules.system.mapper.SysMenuMapper;
import com.sockbrand.modules.system.service.ParamService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PortalService {

    private final CmsService cmsService;
    private final ProductDictService dictService;
    private final MemberService memberService;
    private final InventoryService inventoryService;
    private final ParamService paramService;
    private final SysMenuMapper menuMapper;
    private final CmsArticleMapper articleMapper;
    private final CmsBannerMapper bannerMapper;
    private final PdSpuMapper spuMapper;
    private final PdSkuMapper skuMapper;
    private final PdColorMapper colorMapper;
    private final PdSizeMapper sizeMapper;
    private final PdSpuImageMapper imageMapper;
    private final PdSpuFiberMapper fiberMapper;
    private final PdWholesalePriceMapper wholesaleMapper;

    public List<Map<String, Object>> nav() {
        List<SysMenu> menus = menuMapper.selectList(new LambdaQueryWrapper<SysMenu>()
                .eq(SysMenu::getEndType, "PORTAL").eq(SysMenu::getVisible, 1)
                .orderByAsc(SysMenu::getSort));
        List<Map<String, Object>> list = new ArrayList<>();
        for (SysMenu m : menus) {
            list.add(Map.of("id", m.getId(), "name", m.getMenuName(),
                    "nameEn", m.getMenuNameEn() == null ? m.getMenuName() : m.getMenuNameEn(),
                    "path", m.getPath() == null ? "" : m.getPath(), "sort", m.getSort()));
        }
        return list;
    }

    public Map<String, Object> site() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("siteName", paramService.get("site.name", "孔雀鸟袜业"));
        m.put("logo", paramService.get("site.logo", ""));
        m.put("icp", paramService.get("site.icp", ""));
        m.put("seoTitle", paramService.get("seo.title", ""));
        m.put("seoKeywords", paramService.get("seo.keywords", ""));
        m.put("seoDescription", paramService.get("seo.description", ""));
        m.put("servicePhone", paramService.get("service.phone", ""));
        m.put("serviceHours", paramService.get("service.hours", ""));
        m.put("wholesaleMoq", paramService.get("wholesale.moq", "100"));
        return m;
    }

    public Map<String, Object> home() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("site", site());
        m.put("factory", cmsService.factory());
        m.put("banners", cmsService.banners("PORTAL"));
        m.put("categories", dictService.categoryTree());
        m.put("products", productCards(null, null, 8));
        m.put("articles", publishedArticles(null, 4));
        m.put("assets", cmsService.assets(null).stream().filter(a -> "active".equals(a.getStatus())).limit(6).toList());
        return m;
    }

    public List<Map<String, Object>> productCards(Long categoryId, String keyword, int limit) {
        LambdaQueryWrapper<PdSpu> w = new LambdaQueryWrapper<PdSpu>().eq(PdSpu::getStatus, "ON_SHELF");
        if (categoryId != null) {
            w.eq(PdSpu::getCategoryId, categoryId);
        }
        if (keyword != null && !keyword.isBlank()) {
            w.and(q -> q.like(PdSpu::getName, keyword).or().like(PdSpu::getSpuNo, keyword));
        }
        w.orderByDesc(PdSpu::getSort).orderByDesc(PdSpu::getId).last("limit " + Math.min(limit, 100));
        List<PdSpu> spus = spuMapper.selectList(w);
        Map<Long, PdColor> colors = colorMapper.selectList(null).stream()
                .collect(Collectors.toMap(PdColor::getId, c -> c, (a, b) -> a));
        List<Map<String, Object>> list = new ArrayList<>();
        for (PdSpu spu : spus) {
            List<PdSku> skus = skuMapper.selectList(new LambdaQueryWrapper<PdSku>()
                    .eq(PdSku::getSpuId, spu.getId()).eq(PdSku::getStatus, "active"));
            BigDecimal min = skus.stream().map(PdSku::getRetailPrice).filter(Objects::nonNull)
                    .filter(p -> p.compareTo(BigDecimal.ZERO) > 0).min(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
            List<PdSpuImage> images = imageMapper.selectList(new LambdaQueryWrapper<PdSpuImage>()
                    .eq(PdSpuImage::getSpuId, spu.getId()).orderByAsc(PdSpuImage::getSort));
            Map<String, Object> card = new LinkedHashMap<>();
            card.put("id", spu.getId());
            card.put("spuNo", spu.getSpuNo());
            card.put("name", spu.getName());
            card.put("nameEn", spu.getNameEn());
            card.put("craft", spu.getCraft());
            card.put("material", spu.getMaterial());
            card.put("needleCount", spu.getNeedleCount());
            card.put("priceLow", min);
            card.put("image", images.stream().filter(i -> "MAIN".equals(i.getImageType()))
                    .map(PdSpuImage::getUrl).findFirst()
                    .orElse(images.isEmpty() ? null : images.get(0).getUrl()));
            card.put("colors", skus.stream().map(PdSku::getColorId).filter(Objects::nonNull).distinct()
                    .map(colors::get).filter(Objects::nonNull)
                    .map(c -> Map.of("name", c.getColorName(), "rgb", c.getRgb() == null ? "" : c.getRgb())).toList());
            list.add(card);
        }
        return list;
    }

    public PageResult<Map<String, Object>> products(Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 12);
        LambdaQueryWrapper<PdSpu> w = new LambdaQueryWrapper<PdSpu>().eq(PdSpu::getStatus, "ON_SHELF");
        if (p.get("categoryId") != null) {
            w.eq(PdSpu::getCategoryId, lng(p.get("categoryId")));
        }
        if (p.get("keyword") != null && !String.valueOf(p.get("keyword")).isBlank()) {
            w.and(q -> q.like(PdSpu::getName, p.get("keyword"))
                    .or().like(PdSpu::getSpuNo, p.get("keyword"))
                    .or().like(PdSpu::getScene, p.get("keyword")));
        }
        if (p.get("material") != null && !String.valueOf(p.get("material")).isBlank()) {
            w.like(PdSpu::getMaterial, p.get("material"));
        }
        if (p.get("scene") != null && !String.valueOf(p.get("scene")).isBlank()) {
            w.eq(PdSpu::getScene, p.get("scene"));
        }
        w.orderByDesc(PdSpu::getSort).orderByDesc(PdSpu::getId);
        Page<PdSpu> page = spuMapper.selectPage(new Page<>(pageNo, size), w);
        List<Map<String, Object>> cards = new ArrayList<>();
        for (PdSpu spu : page.getRecords()) {
            List<PdSku> skus = skuMapper.selectList(new LambdaQueryWrapper<PdSku>()
                    .eq(PdSku::getSpuId, spu.getId()).eq(PdSku::getStatus, "active"));
            BigDecimal min = skus.stream().map(PdSku::getRetailPrice).filter(Objects::nonNull)
                    .min(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
            List<PdSpuImage> images = imageMapper.selectList(new LambdaQueryWrapper<PdSpuImage>()
                    .eq(PdSpuImage::getSpuId, spu.getId()).orderByAsc(PdSpuImage::getSort));
            Map<String, Object> card = new LinkedHashMap<>();
            card.put("id", spu.getId());
            card.put("spuNo", spu.getSpuNo());
            card.put("name", spu.getName());
            card.put("nameEn", spu.getNameEn());
            card.put("priceLow", min);
            card.put("craft", spu.getCraft());
            card.put("material", spu.getMaterial());
            card.put("image", images.stream().filter(i -> "MAIN".equals(i.getImageType()))
                    .map(PdSpuImage::getUrl).findFirst()
                    .orElse(images.isEmpty() ? null : images.get(0).getUrl()));
            cards.add(card);
        }
        return PageResult.of(cards, page.getTotal(), pageNo, size);
    }

    public Map<String, Object> product(Long id) {
        PdSpu spu = spuMapper.selectById(id);
        if (spu == null || !"ON_SHELF".equals(spu.getStatus())) {
            throw new BizException(ErrorCode.PRODUCT_OFF_SHELF);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", spu.getId());
        m.put("spuNo", spu.getSpuNo());
        m.put("name", spu.getName());
        m.put("nameEn", spu.getNameEn());
        m.put("description", spu.getDescription());
        m.put("descriptionEn", spu.getDescriptionEn());
        m.put("needleCount", spu.getNeedleCount());
        m.put("craft", spu.getCraft());
        m.put("material", spu.getMaterial());
        m.put("thickness", spu.getThickness());
        m.put("season", spu.getSeason());
        m.put("scene", spu.getScene());
        m.put("origin", spu.getOrigin());
        m.put("brand", spu.getBrand());
        m.put("spec", spu.getSpec());
        m.put("safetyCategory", spu.getSafetyCategory());
        m.put("execStandard", spu.getExecStandard());
        m.put("qualityGrade", spu.getQualityGrade());
        m.put("careMethod", spu.getCareMethod());
        m.put("manufacturer", spu.getManufacturer());
        m.put("manufacturerAddr", spu.getManufacturerAddr());
        m.put("certReportNo", spu.getCertReportNo());
        m.put("certOrg", spu.getCertOrg());
        m.put("colorDiffNotice", paramService.get("color.diff_template", ""));
        List<PdSpuFiber> fibers = fiberMapper.selectList(new LambdaQueryWrapper<PdSpuFiber>()
                .eq(PdSpuFiber::getSpuId, id).orderByAsc(PdSpuFiber::getSort));
        m.put("fibers", fibers);
        m.put("images", imageMapper.selectList(new LambdaQueryWrapper<PdSpuImage>()
                .eq(PdSpuImage::getSpuId, id).orderByAsc(PdSpuImage::getSort)));
        List<PdSku> skus = skuMapper.selectList(new LambdaQueryWrapper<PdSku>()
                .eq(PdSku::getSpuId, id).eq(PdSku::getStatus, "active").orderByAsc(PdSku::getId));
        Map<Long, PdColor> colors = colorMapper.selectList(null).stream()
                .collect(Collectors.toMap(PdColor::getId, c -> c, (a, b) -> a));
        Map<Long, PdSize> sizes = sizeMapper.selectList(null).stream()
                .collect(Collectors.toMap(PdSize::getId, s -> s, (a, b) -> a));
        List<Map<String, Object>> skuViews = new ArrayList<>();
        for (PdSku sku : skus) {
            PdColor color = sku.getColorId() == null ? null : colors.get(sku.getColorId());
            PdSize size = sku.getSizeId() == null ? null : sizes.get(sku.getSizeId());
            Map<String, Object> sv = new LinkedHashMap<>();
            sv.put("id", sku.getId());
            sv.put("skuCode", sku.getSkuCode());
            sv.put("colorId", sku.getColorId());
            sv.put("colorName", color == null ? "-" : color.getColorName());
            sv.put("colorRgb", color == null ? null : color.getRgb());
            sv.put("sizeId", sku.getSizeId());
            sv.put("sizeName", size == null ? "-" : size.getSizeName());
            sv.put("retailPrice", sku.getRetailPrice());
            sv.put("memberPrice", sku.getMemberPrice());
            sv.put("imageUrl", sku.getImageUrl());
            sv.put("available", inventoryService.availableForSaleSku(sku.getId(), "RETAIL"));
            skuViews.add(sv);
        }
        m.put("skus", skuViews);
        m.put("colors", skus.stream().map(PdSku::getColorId).filter(Objects::nonNull).distinct()
                .map(colors::get).filter(Objects::nonNull).toList());
        m.put("sizes", skus.stream().map(PdSku::getSizeId).filter(Objects::nonNull).distinct()
                .map(sizes::get).filter(Objects::nonNull).toList());
        m.put("wholesalePrices", wholesaleMapper.selectList(new LambdaQueryWrapper<PdWholesalePrice>()
                .eq(PdWholesalePrice::getSpuId, id).orderByAsc(PdWholesalePrice::getMinQty)));
        m.put("reviews", memberService.productReviews(id));
        m.put("sizeGuide", dictService.sizes());
        return m;
    }

    public List<CmsArticle> publishedArticles(String type, int limit) {
        return articleMapper.selectList(new LambdaQueryWrapper<CmsArticle>()
                .eq(CmsArticle::getStatus, "PUBLISHED")
                .eq(type != null && !type.isBlank(), CmsArticle::getArticleType, type)
                .orderByDesc(CmsArticle::getPublishAt).last("limit " + Math.min(limit, 50)));
    }

    public PageResult<CmsArticle> articlePage(Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 10);
        LambdaQueryWrapper<CmsArticle> w = new LambdaQueryWrapper<CmsArticle>()
                .eq(CmsArticle::getStatus, "PUBLISHED");
        if (p.get("articleType") != null && !String.valueOf(p.get("articleType")).isBlank()) {
            w.eq(CmsArticle::getArticleType, p.get("articleType"));
        }
        w.orderByDesc(CmsArticle::getPublishAt);
        Page<CmsArticle> page = articleMapper.selectPage(new Page<>(pageNo, size), w);
        return PageResult.of(page.getRecords(), page.getTotal(), pageNo, size);
    }

    public CmsArticle article(Long id) {
        CmsArticle article = articleMapper.selectById(id);
        if (article == null || !"PUBLISHED".equals(article.getStatus())) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        return article;
    }

    public Map<String, Object> mallHome() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("site", site());
        m.put("banners", bannerMapper.selectList(new LambdaQueryWrapper<CmsBanner>()
                .eq(CmsBanner::getStatus, "active").orderByAsc(CmsBanner::getSort).last("limit 5")));
        m.put("activities", memberService.activities(true));
        m.put("categories", dictService.categoryTree());
        m.put("newProducts", productCards(null, null, 6));
        m.put("factory", cmsService.factory());
        return m;
    }

    public Map<String, Object> sizeGuide() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("sizes", dictService.sizes());
        m.put("tips", List.of("量脚长：赤脚站立，取脚跟到最长脚趾的直线距离。",
                "袜号选择：脚长介于两码之间时，日常穿着建议选大一码。",
                "婴童袜按年龄与脚长双维度推荐，36 个月及以下执行 GB 31701 A 类。"));
        return m;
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

    private Long lng(Object v) {
        return v == null || String.valueOf(v).isBlank() ? null : Long.valueOf(String.valueOf(v));
    }
}
