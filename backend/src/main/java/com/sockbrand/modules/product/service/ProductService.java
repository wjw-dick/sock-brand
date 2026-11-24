package com.sockbrand.modules.product.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sockbrand.common.api.BizException;
import com.sockbrand.common.api.ErrorCode;
import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.util.CodeGenerator;
import com.sockbrand.modules.platform.service.QuotaService;
import com.sockbrand.modules.product.entity.*;
import com.sockbrand.modules.product.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final PdSpuMapper spuMapper;
    private final PdSpuFiberMapper fiberMapper;
    private final PdSpuImageMapper imageMapper;
    private final PdSkuMapper skuMapper;
    private final PdWholesalePriceMapper wholesaleMapper;
    private final PdBomMapper bomMapper;
    private final PdColorMapper colorMapper;
    private final PdSizeMapper sizeMapper;
    private final PdCategoryMapper categoryMapper;
    private final QuotaService quotaService;
    private final CodeGenerator codeGenerator;
    private final ObjectMapper objectMapper;

    public PageResult<Map<String, Object>> page(Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        LambdaQueryWrapper<PdSpu> w = new LambdaQueryWrapper<>();
        if (str(p.get("keyword")) != null) {
            w.and(q -> q.like(PdSpu::getName, p.get("keyword")).or().like(PdSpu::getSpuNo, p.get("keyword")));
        }
        if (p.get("categoryId") != null) {
            w.eq(PdSpu::getCategoryId, num(p.get("categoryId"), 0));
        }
        if (str(p.get("status")) != null) {
            w.eq(PdSpu::getStatus, p.get("status"));
        }
        if (str(p.get("season")) != null) {
            w.eq(PdSpu::getSeason, p.get("season"));
        }
        w.orderByDesc(PdSpu::getId);
        Page<PdSpu> page = spuMapper.selectPage(new Page<>(pageNo, size), w);
        List<Map<String, Object>> list = page.getRecords().stream().map(this::spuRow).collect(Collectors.toList());
        return PageResult.of(list, page.getTotal(), pageNo, size);
    }

    private Map<String, Object> spuRow(PdSpu spu) {
        Map<String, Object> m = toMap(spu);
        PdCategory cat = spu.getCategoryId() == null ? null : categoryMapper.selectById(spu.getCategoryId());
        m.put("categoryName", cat == null ? "-" : cat.getName());
        List<PdSku> skus = skuMapper.selectList(new LambdaQueryWrapper<PdSku>().eq(PdSku::getSpuId, spu.getId()));
        m.put("skuCount", skus.size());
        BigDecimal min = skus.stream().map(PdSku::getRetailPrice).filter(v -> v != null && v.compareTo(BigDecimal.ZERO) > 0)
                .min(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        BigDecimal max = skus.stream().map(PdSku::getRetailPrice).filter(v -> v != null && v.compareTo(BigDecimal.ZERO) > 0)
                .max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        m.put("minPrice", min);
        m.put("maxPrice", max);
        List<PdSpuImage> images = imageMapper.selectList(new LambdaQueryWrapper<PdSpuImage>()
                .eq(PdSpuImage::getSpuId, spu.getId()).orderByAsc(PdSpuImage::getSort));
        m.put("mainImage", images.stream().filter(i -> "MAIN".equals(i.getImageType()))
                .map(PdSpuImage::getUrl).findFirst().orElse(images.isEmpty() ? null : images.get(0).getUrl()));
        return m;
    }

    public Map<String, Object> detail(Long id) {
        PdSpu spu = spuMapper.selectById(id);
        if (spu == null) {
            throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        Map<String, Object> m = spuRow(spu);
        List<PdSpuFiber> fibers = fiberMapper.selectList(new LambdaQueryWrapper<PdSpuFiber>()
                .eq(PdSpuFiber::getSpuId, id).orderByAsc(PdSpuFiber::getSort));
        List<PdSpuImage> images = imageMapper.selectList(new LambdaQueryWrapper<PdSpuImage>()
                .eq(PdSpuImage::getSpuId, id).orderByAsc(PdSpuImage::getSort));
        List<PdSku> skus = skuMapper.selectList(new LambdaQueryWrapper<PdSku>()
                .eq(PdSku::getSpuId, id).orderByAsc(PdSku::getId));
        Map<Long, PdColor> colors = colorMapper.selectList(null).stream()
                .collect(Collectors.toMap(PdColor::getId, c -> c, (a, b) -> a));
        Map<Long, PdSize> sizes = sizeMapper.selectList(null).stream()
                .collect(Collectors.toMap(PdSize::getId, s -> s, (a, b) -> a));
        m.put("fibers", fibers);
        m.put("fiberTotal", fibers.stream().map(PdSpuFiber::getPercent).filter(v -> v != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        m.put("images", images);
        m.put("skus", skus.stream().map(sku -> skuRow(sku, colors, sizes)).toList());
        m.put("wholesalePrices", wholesaleMapper.selectList(new LambdaQueryWrapper<PdWholesalePrice>()
                .eq(PdWholesalePrice::getSpuId, id).orderByAsc(PdWholesalePrice::getMinQty)));
        m.put("bom", bomMapper.selectList(new LambdaQueryWrapper<PdBom>().eq(PdBom::getSetSkuId, skuOfFirst(skus))));
        m.put("compliance", compliance(id));
        return m;
    }

    private Long skuOfFirst(List<PdSku> skus) {
        return skus.isEmpty() ? -1L : skus.get(0).getId();
    }

    private Map<String, Object> skuRow(PdSku sku, Map<Long, PdColor> colors, Map<Long, PdSize> sizes) {
        Map<String, Object> m = toMap(sku);
        PdColor color = sku.getColorId() == null ? null : colors.get(sku.getColorId());
        PdSize size = sku.getSizeId() == null ? null : sizes.get(sku.getSizeId());
        m.put("colorName", color == null ? "-" : color.getColorName());
        m.put("colorCode", color == null ? "-" : color.getColorCode());
        m.put("colorRgb", color == null ? null : color.getRgb());
        m.put("sizeName", size == null ? "-" : size.getSizeName());
        m.put("sizeCode", size == null ? "-" : size.getSizeCode());
        return m;
    }

    @Transactional
    public Map<String, Object> saveSpu(Map<String, Object> req) {
        Long id = req.get("id") == null ? null : num(req.get("id"), 0);
        PdSpu spu;
        boolean create = id == null;
        if (create) {
            quotaService.assertSpuQuota();
            spu = new PdSpu();
            spu.setSpuNo(str(req.get("spuNo")) == null || str(req.get("spuNo")).isBlank()
                    ? codeGenerator.spuNo() : str(req.get("spuNo")));
            spu.setStatus("DRAFT");
        } else {
            spu = spuMapper.selectById(id);
            if (spu == null) {
                throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
            }
        }
        if (str(req.get("name")) == null || str(req.get("name")).isBlank()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "商品名称不能为空");
        }
        spu.setName(str(req.get("name")));
        spu.setNameEn(str(req.get("nameEn")));
        if (req.get("categoryId") != null) {
            spu.setCategoryId(num(req.get("categoryId"), 0));
        }
        if (req.get("seriesId") != null) {
            spu.setSeriesId(num(req.get("seriesId"), 0));
        }
        spu.setNeedleCount(str(req.get("needleCount")));
        spu.setCraft(str(req.get("craft")));
        spu.setMaterial(str(req.get("material")));
        spu.setThickness(str(req.get("thickness")));
        spu.setSeason(str(req.get("season")));
        spu.setScene(str(req.get("scene")));
        spu.setOrigin(str(req.get("origin")));
        spu.setManufacturer(str(req.get("manufacturer")));
        spu.setManufacturerAddr(str(req.get("manufacturerAddr")));
        spu.setBrand(str(req.get("brand")));
        spu.setSpec(str(req.get("spec")));
        spu.setDescription(str(req.get("description")));
        spu.setDescriptionEn(str(req.get("descriptionEn")));
        spu.setSafetyCategory(str(req.get("safetyCategory")));
        spu.setExecStandard(str(req.get("execStandard")));
        spu.setQualityGrade(str(req.get("qualityGrade")));
        spu.setCareMethod(str(req.get("careMethod")));
        spu.setHasCertReport(Boolean.parseBoolean(String.valueOf(req.getOrDefault("hasCertReport", false))) ? 1 : 0);
        spu.setCertReportNo(str(req.get("certReportNo")));
        spu.setCertOrg(str(req.get("certOrg")));
        if (req.get("babyMonths") != null) {
            spu.setBabyMonths((int) num(req.get("babyMonths"), 0));
        }
        spu.setSort((int) num(req.get("sort"), 0));
        if (create) {
            spuMapper.insert(spu);
        } else {
            spuMapper.updateById(spu);
        }

        if (req.get("fibers") instanceof List<?> fibers) {
            fiberMapper.delete(new LambdaQueryWrapper<PdSpuFiber>().eq(PdSpuFiber::getSpuId, spu.getId()));
            int i = 0;
            for (Object o : fibers) {
                if (!(o instanceof Map<?, ?> f)) {
                    continue;
                }
                PdSpuFiber fiber = new PdSpuFiber();
                fiber.setSpuId(spu.getId());
                fiber.setFiberName(String.valueOf(f.get("fiberName")));
                fiber.setPercent(new BigDecimal(String.valueOf(f.get("percent"))));
                fiber.setSort(i++);
                fiberMapper.insert(fiber);
            }
        }
        if (req.get("images") instanceof List<?> images) {
            imageMapper.delete(new LambdaQueryWrapper<PdSpuImage>().eq(PdSpuImage::getSpuId, spu.getId()));
            int i = 0;
            for (Object o : images) {
                if (!(o instanceof Map<?, ?> img)) {
                    continue;
                }
                PdSpuImage image = new PdSpuImage();
                image.setSpuId(spu.getId());
                image.setColorId(img.get("colorId") == null ? null : Long.valueOf(String.valueOf(img.get("colorId"))));
                image.setImageType(String.valueOf(img.containsKey("imageType") ? img.get("imageType") : "MAIN"));
                image.setUrl(String.valueOf(img.get("url")));
                image.setSort(i++);
                imageMapper.insert(image);
            }
        }
        if (req.get("wholesalePrices") instanceof List<?> tiers) {
            saveWholesalePrices(spu.getId(), tiers);
        }
        if (Boolean.parseBoolean(String.valueOf(req.getOrDefault("publish", false)))) {
            publish(spu.getId());
        }
        return detail(spu.getId());
    }

    public void deleteSpu(Long id) {
        PdSpu spu = spuMapper.selectById(id);
        if (spu == null) {
            throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        if ("ON_SHELF".equals(spu.getStatus())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "请先下架再删除");
        }
        long skuCount = skuMapper.selectCount(new LambdaQueryWrapper<PdSku>().eq(PdSku::getSpuId, id));
        if (skuCount > 0) {
            skuMapper.delete(new LambdaQueryWrapper<PdSku>().eq(PdSku::getSpuId, id));
        }
        fiberMapper.delete(new LambdaQueryWrapper<PdSpuFiber>().eq(PdSpuFiber::getSpuId, id));
        imageMapper.delete(new LambdaQueryWrapper<PdSpuImage>().eq(PdSpuImage::getSpuId, id));
        wholesaleMapper.delete(new LambdaQueryWrapper<PdWholesalePrice>().eq(PdWholesalePrice::getSpuId, id));
        spuMapper.deleteById(id);
    }

    @Transactional
    public Map<String, Object> generateMatrix(Long spuId, List<Long> colorIds, List<Long> sizeIds,
                                              BigDecimal retailPrice, BigDecimal memberPrice,
                                              BigDecimal agentPrice, BigDecimal costPrice) {
        PdSpu spu = spuMapper.selectById(spuId);
        if (spu == null) {
            throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        if (colorIds == null || colorIds.isEmpty() || sizeIds == null || sizeIds.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "请至少选择一个颜色与一个尺码");
        }
        List<PdColor> colors = colorMapper.selectBatchIds(colorIds);
        List<PdSize> sizes = sizeMapper.selectBatchIds(sizeIds);
        int created = 0;
        for (PdColor color : colors) {
            for (PdSize size : sizes) {
                Long exists = skuMapper.selectCount(new LambdaQueryWrapper<PdSku>()
                        .eq(PdSku::getSpuId, spuId).eq(PdSku::getColorId, color.getId()).eq(PdSku::getSizeId, size.getId()));
                if (exists > 0) {
                    continue;
                }
                PdSku sku = new PdSku();
                sku.setSpuId(spuId);
                sku.setColorId(color.getId());
                sku.setSizeId(size.getId());
                sku.setSkuCode(codeGenerator.skuCode(spu.getSpuNo(), color.getColorCode(), size.getSizeCode()));
                sku.setRetailPrice(retailPrice == null ? BigDecimal.ZERO : retailPrice);
                sku.setMemberPrice(memberPrice == null ? BigDecimal.ZERO : memberPrice);
                sku.setAgentPrice(agentPrice == null ? BigDecimal.ZERO : agentPrice);
                sku.setCostPrice(costPrice == null ? BigDecimal.ZERO : costPrice);
                sku.setMinPrice(BigDecimal.ZERO);
                sku.setStatus("active");
                skuMapper.insert(sku);
                sku.setBarcode(codeGenerator.barcode(sku.getId()));
                skuMapper.updateById(sku);
                created++;
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("created", created);
        result.put("detail", detail(spuId));
        return result;
    }

    @Transactional
    public void updateSkus(Long spuId, List<Map<String, Object>> skus) {
        if (skus == null) {
            return;
        }
        for (Map<String, Object> item : skus) {
            Long id = item.get("id") == null ? null : Long.valueOf(String.valueOf(item.get("id")));
            PdSku sku = id == null ? null : skuMapper.selectById(id);
            if (sku == null || !sku.getSpuId().equals(spuId)) {
                continue;
            }
            sku.setRetailPrice(dec(item.get("retailPrice"), sku.getRetailPrice()));
            sku.setMemberPrice(dec(item.get("memberPrice"), sku.getMemberPrice()));
            sku.setAgentPrice(dec(item.get("agentPrice"), sku.getAgentPrice()));
            sku.setCostPrice(dec(item.get("costPrice"), sku.getCostPrice()));
            sku.setMinPrice(dec(item.get("minPrice"), sku.getMinPrice()));
            if (item.get("status") != null) {
                sku.setStatus(String.valueOf(item.get("status")));
            }
            if (item.get("imageUrl") != null) {
                sku.setImageUrl(String.valueOf(item.get("imageUrl")));
            }
            if (sku.getRetailPrice() != null && sku.getMinPrice() != null
                    && sku.getRetailPrice().compareTo(sku.getMinPrice()) < 0) {
                throw new BizException(ErrorCode.PRODUCT_PRICE_INVALID,
                        "SKU " + sku.getSkuCode() + " 零售价低于最低限价，需审批");
            }
            skuMapper.updateById(sku);
        }
    }

    public void bindColorImage(Long spuId, Long colorId, String url) {
        List<PdSku> skus = skuMapper.selectList(new LambdaQueryWrapper<PdSku>()
                .eq(PdSku::getSpuId, spuId).eq(PdSku::getColorId, colorId));
        for (PdSku sku : skus) {
            sku.setImageUrl(url);
            skuMapper.updateById(sku);
        }
        PdSpuImage image = new PdSpuImage();
        image.setSpuId(spuId);
        image.setColorId(colorId);
        image.setImageType("COLOR");
        image.setUrl(url);
        image.setSort(skus.size());
        imageMapper.insert(image);
    }

    public void saveWholesalePrices(Long spuId, List<?> tiers) {
        wholesaleMapper.delete(new LambdaQueryWrapper<PdWholesalePrice>().eq(PdWholesalePrice::getSpuId, spuId));
        int sort = 0;
        for (Object o : tiers) {
            if (!(o instanceof Map<?, ?> raw)) {
                continue;
            }
            Map<?, ?> t = raw;
            PdWholesalePrice tier = new PdWholesalePrice();
            tier.setSpuId(spuId);
            tier.setMinQty(Integer.parseInt(String.valueOf(t.get("minQty"))));
            tier.setMaxQty(t.get("maxQty") == null || String.valueOf(t.get("maxQty")).isBlank()
                    ? null : Integer.parseInt(String.valueOf(t.get("maxQty"))));
            tier.setPrice(new BigDecimal(String.valueOf(t.get("price"))));
            tier.setSort(sort++);
            wholesaleMapper.insert(tier);
        }
    }

    public void saveBom(Long setSkuId, List<Map<String, Object>> items) {
        bomMapper.delete(new LambdaQueryWrapper<PdBom>().eq(PdBom::getSetSkuId, setSkuId));
        for (Map<String, Object> item : items) {
            PdBom bom = new PdBom();
            bom.setSetSkuId(setSkuId);
            bom.setItemSkuId(Long.valueOf(String.valueOf(item.get("itemSkuId"))));
            bom.setQty(Integer.parseInt(String.valueOf(item.getOrDefault("qty", 1))));
            bomMapper.insert(bom);
        }
    }

    public Map<String, Object> compliance(Long spuId) {
        PdSpu spu = spuMapper.selectById(spuId);
        if (spu == null) {
            throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        List<String> issues = new ArrayList<>();
        if (isBlank(spu.getName())) {
            issues.add("产品名称缺失");
        }
        if (isBlank(spu.getSpec())) {
            issues.add("号型或规格缺失");
        }
        if (isBlank(spu.getManufacturer())) {
            issues.add("制造者名称缺失");
        }
        if (isBlank(spu.getManufacturerAddr())) {
            issues.add("制造者地址缺失");
        }
        List<PdSpuFiber> fibers = fiberMapper.selectList(new LambdaQueryWrapper<PdSpuFiber>()
                .eq(PdSpuFiber::getSpuId, spuId));
        BigDecimal total = fibers.stream().map(PdSpuFiber::getPercent).filter(v -> v != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (fibers.isEmpty()) {
            issues.add("纤维含量缺失");
        } else if (total.compareTo(new BigDecimal("100")) != 0) {
            issues.add("纤维含量合计为 " + total.stripTrailingZeros().toPlainString() + "%，必须为 100%");
        }
        if (isBlank(spu.getCareMethod())) {
            issues.add("维护方法缺失");
        }
        if (isBlank(spu.getExecStandard())) {
            issues.add("执行标准缺失");
        }
        if (isBlank(spu.getSafetyCategory())) {
            issues.add("安全类别缺失（A/B/C）");
        }
        if (isBlank(spu.getQualityGrade())) {
            issues.add("产品质量等级缺失");
        }
        if (spu.getBabyMonths() != null && spu.getBabyMonths() <= 36
                && !"A".equalsIgnoreCase(spu.getSafetyCategory())) {
            issues.add("婴幼儿袜（36 个月及以下）安全类别必须为 A 类，并执行 GB 31701");
        }
        String desc = (spu.getDescription() == null ? "" : spu.getDescription())
                + (spu.getName() == null ? "" : spu.getName());
        if (containsEfficacy(desc) && (spu.getHasCertReport() == null || spu.getHasCertReport() != 1)) {
            issues.add("功效宣称（抗菌/防臭/除螨/抑菌）必须绑定检测报告编号与检测机构");
        }
        if (spu.getHasCertReport() != null && spu.getHasCertReport() == 1
                && (isBlank(spu.getCertReportNo()) || isBlank(spu.getCertOrg()))) {
            issues.add("已勾选检测报告，但报告编号或检测机构缺失");
        }
        long skuCount = skuMapper.selectCount(new LambdaQueryWrapper<PdSku>().eq(PdSku::getSpuId, spuId));
        if (skuCount == 0) {
            issues.add("尚未生成任何 SKU");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("canPublish", issues.isEmpty());
        result.put("issues", issues);
        result.put("fiberTotal", total);
        result.put("skuCount", skuCount);
        return result;
    }

    private boolean containsEfficacy(String text) {
        return text.contains("抗菌") || text.contains("防臭") || text.contains("除螨") || text.contains("抑菌");
    }

    public void publish(Long id) {
        Map<String, Object> compliance = compliance(id);
        @SuppressWarnings("unchecked")
        List<String> issues = (List<String>) compliance.get("issues");
        if (!issues.isEmpty()) {
            throw new BizException(ErrorCode.PRODUCT_COMPLIANCE_INCOMPLETE,
                    "标识要素不完整，禁止上架：" + String.join("；", issues));
        }
        PdSpu spu = spuMapper.selectById(id);
        spu.setStatus("ON_SHELF");
        spu.setListedAt(LocalDateTime.now());
        spuMapper.updateById(spu);
    }

    public void offShelf(Long id) {
        PdSpu spu = spuMapper.selectById(id);
        if (spu == null) {
            throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        spu.setStatus("OFF_SHELF");
        spuMapper.updateById(spu);
    }

    public Map<String, Object> hangtag(Long id) {
        PdSpu spu = spuMapper.selectById(id);
        if (spu == null) {
            throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        List<PdSpuFiber> fibers = fiberMapper.selectList(new LambdaQueryWrapper<PdSpuFiber>()
                .eq(PdSpuFiber::getSpuId, id).orderByAsc(PdSpuFiber::getSort));
        String fiberZh = fibers.stream().map(f -> f.getFiberName() + " " + f.getPercent().stripTrailingZeros().toPlainString() + "%")
                .collect(Collectors.joining(" / "));
        String fiberEn = fibers.stream().map(f -> f.getFiberName() + " " + f.getPercent().stripTrailingZeros().toPlainString() + "%")
                .collect(Collectors.joining(" / "));
        StringBuilder zh = new StringBuilder();
        zh.append("品名：").append(spu.getName()).append("\n");
        zh.append("款号：").append(spu.getSpuNo()).append("\n");
        zh.append("号型规格：").append(spu.getSpec()).append("\n");
        zh.append("纤维含量：").append(fiberZh).append("\n");
        zh.append("执行标准：").append(spu.getExecStandard()).append("\n");
        zh.append("安全类别：").append(spu.getSafetyCategory()).append(" 类\n");
        zh.append("质量等级：").append(spu.getQualityGrade()).append("\n");
        zh.append("维护方法：").append(spu.getCareMethod()).append("\n");
        zh.append("制造者：").append(spu.getManufacturer()).append("\n");
        zh.append("制造者地址：").append(spu.getManufacturerAddr()).append("\n");
        StringBuilder en = new StringBuilder();
        en.append("Product: ").append(spu.getNameEn() == null ? spu.getName() : spu.getNameEn()).append("\n");
        en.append("Style No: ").append(spu.getSpuNo()).append("\n");
        en.append("Size/Spec: ").append(spu.getSpec()).append("\n");
        en.append("Fiber Content: ").append(fiberEn).append("\n");
        en.append("Standard: ").append(spu.getExecStandard()).append("\n");
        en.append("Safety Category: ").append(spu.getSafetyCategory()).append("\n");
        en.append("Quality Grade: ").append(spu.getQualityGrade()).append("\n");
        en.append("Care: ").append(spu.getCareMethod()).append("\n");
        en.append("Manufacturer: ").append(spu.getManufacturer()).append("\n");
        en.append("Address: ").append(spu.getManufacturerAddr()).append("\n");
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("textZh", zh.toString());
        result.put("textEn", en.toString());
        result.put("fibers", fibers);
        return result;
    }

    public List<Map<String, Object>> onShelfList(Long categoryId, String keyword, int limit) {
        LambdaQueryWrapper<PdSpu> w = new LambdaQueryWrapper<PdSpu>().eq(PdSpu::getStatus, "ON_SHELF");
        if (categoryId != null) {
            w.eq(PdSpu::getCategoryId, categoryId);
        }
        if (keyword != null && !keyword.isBlank()) {
            w.and(q -> q.like(PdSpu::getName, keyword).or().like(PdSpu::getSpuNo, keyword));
        }
        w.orderByDesc(PdSpu::getSort).orderByDesc(PdSpu::getId).last("limit " + Math.min(limit, 100));
        return spuMapper.selectList(w).stream().map(this::spuRow).toList();
    }

    public PdSpu getByNo(String spuNo) {
        return spuMapper.selectOne(new LambdaQueryWrapper<PdSpu>().eq(PdSpu::getSpuNo, spuNo).last("limit 1"));
    }

    private Map<String, Object> toMap(Object bean) {
        return objectMapper.convertValue(bean, new TypeReference<LinkedHashMap<String, Object>>() {
        });
    }

    private String str(Object v) {
        return v == null ? null : String.valueOf(v);
    }

    private boolean isBlank(String v) {
        return v == null || v.isBlank();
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

    private BigDecimal dec(Object v, BigDecimal def) {
        if (v == null || String.valueOf(v).isBlank()) {
            return def;
        }
        try {
            return new BigDecimal(String.valueOf(v));
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
