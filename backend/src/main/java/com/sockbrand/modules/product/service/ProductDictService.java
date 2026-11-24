package com.sockbrand.modules.product.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sockbrand.common.api.BizException;
import com.sockbrand.common.api.ErrorCode;
import com.sockbrand.modules.product.entity.PdCategory;
import com.sockbrand.modules.product.entity.PdColor;
import com.sockbrand.modules.product.entity.PdSize;
import com.sockbrand.modules.product.entity.PdSku;
import com.sockbrand.modules.product.entity.PdSpu;
import com.sockbrand.modules.product.mapper.PdCategoryMapper;
import com.sockbrand.modules.product.mapper.PdColorMapper;
import com.sockbrand.modules.product.mapper.PdSizeMapper;
import com.sockbrand.modules.product.mapper.PdSkuMapper;
import com.sockbrand.modules.product.mapper.PdSpuMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ProductDictService {

    private final PdCategoryMapper categoryMapper;
    private final PdColorMapper colorMapper;
    private final PdSizeMapper sizeMapper;
    private final PdSpuMapper spuMapper;
    private final PdSkuMapper skuMapper;

    public List<Map<String, Object>> categoryTree() {
        List<PdCategory> list = categoryMapper.selectList(new LambdaQueryWrapper<PdCategory>()
                .orderByAsc(PdCategory::getSort).orderByAsc(PdCategory::getId));
        Map<Long, Map<String, Object>> nodes = new LinkedHashMap<>();
        for (PdCategory c : list) {
            Map<String, Object> n = new LinkedHashMap<>();
            n.put("id", c.getId());
            n.put("parentId", c.getParentId());
            n.put("name", c.getName());
            n.put("nameEn", c.getNameEn());
            n.put("icon", c.getIcon());
            n.put("sort", c.getSort());
            n.put("status", c.getStatus());
            n.put("children", new ArrayList<Map<String, Object>>());
            nodes.put(c.getId(), n);
        }
        List<Map<String, Object>> roots = new ArrayList<>();
        for (PdCategory c : list) {
            Map<String, Object> n = nodes.get(c.getId());
            if (c.getParentId() == null || c.getParentId() == 0 || !nodes.containsKey(c.getParentId())) {
                roots.add(n);
            } else {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> children = (List<Map<String, Object>>) nodes.get(c.getParentId()).get("children");
                children.add(n);
            }
        }
        return roots;
    }

    public PdCategory saveCategory(Map<String, Object> req) {
        Long id = lng(req.get("id"));
        PdCategory c = id == null ? new PdCategory() : categoryMapper.selectById(id);
        if (c == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        c.setParentId(req.get("parentId") == null ? 0L : lng(req.get("parentId")));
        c.setName(str(req.get("name")));
        c.setNameEn(str(req.get("nameEn")));
        c.setIcon(str(req.get("icon")));
        c.setSort(req.get("sort") == null ? 0 : Integer.parseInt(String.valueOf(req.get("sort"))));
        c.setStatus(str(req.get("status")) == null ? "active" : str(req.get("status")));
        if (c.getId() == null) {
            categoryMapper.insert(c);
        } else {
            categoryMapper.updateById(c);
        }
        return c;
    }

    public void deleteCategory(Long id) {
        long children = categoryMapper.selectCount(new LambdaQueryWrapper<PdCategory>().eq(PdCategory::getParentId, id));
        if (children > 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "存在子分类，不能删除");
        }
        long spus = spuMapper.selectCount(new LambdaQueryWrapper<PdSpu>().eq(PdSpu::getCategoryId, id));
        if (spus > 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "分类下仍有商品，不能删除");
        }
        categoryMapper.deleteById(id);
    }

    public List<PdColor> colors() {
        return colorMapper.selectList(new LambdaQueryWrapper<PdColor>().orderByAsc(PdColor::getSort).orderByAsc(PdColor::getId));
    }

    public PdColor saveColor(Map<String, Object> req) {
        Long id = lng(req.get("id"));
        PdColor c = id == null ? new PdColor() : colorMapper.selectById(id);
        if (c == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        c.setColorCode(str(req.get("colorCode")));
        c.setColorName(str(req.get("colorName")));
        c.setColorNameEn(str(req.get("colorNameEn")));
        c.setRgb(str(req.get("rgb")));
        c.setImageUrl(str(req.get("imageUrl")));
        c.setSort(req.get("sort") == null ? 0 : Integer.parseInt(String.valueOf(req.get("sort"))));
        c.setStatus(str(req.get("status")) == null ? "active" : str(req.get("status")));
        if (c.getId() == null) {
            colorMapper.insert(c);
        } else {
            colorMapper.updateById(c);
        }
        return c;
    }

    public void deleteColor(Long id) {
        long used = skuMapper.selectCount(new LambdaQueryWrapper<PdSku>().eq(PdSku::getColorId, id));
        if (used > 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "该颜色已被 " + used + " 个 SKU 使用");
        }
        colorMapper.deleteById(id);
    }

    public List<PdSize> sizes() {
        return sizeMapper.selectList(new LambdaQueryWrapper<PdSize>().orderByAsc(PdSize::getSort).orderByAsc(PdSize::getId));
    }

    public PdSize saveSize(Map<String, Object> req) {
        Long id = lng(req.get("id"));
        PdSize s = id == null ? new PdSize() : sizeMapper.selectById(id);
        if (s == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        s.setSizeCode(str(req.get("sizeCode")));
        s.setSizeName(str(req.get("sizeName")));
        s.setSizeType(str(req.get("sizeType")) == null ? "ADULT" : str(req.get("sizeType")));
        s.setFootMin(dec(req.get("footMin")));
        s.setFootMax(dec(req.get("footMax")));
        s.setShoeMin(intv(req.get("shoeMin")));
        s.setShoeMax(intv(req.get("shoeMax")));
        s.setAgeMinMonth(intv(req.get("ageMinMonth")));
        s.setAgeMaxMonth(intv(req.get("ageMaxMonth")));
        s.setSort(req.get("sort") == null ? 0 : Integer.parseInt(String.valueOf(req.get("sort"))));
        s.setStatus(str(req.get("status")) == null ? "active" : str(req.get("status")));
        if (s.getId() == null) {
            sizeMapper.insert(s);
        } else {
            sizeMapper.updateById(s);
        }
        return s;
    }

    public void deleteSize(Long id) {
        long used = skuMapper.selectCount(new LambdaQueryWrapper<PdSku>().eq(PdSku::getSizeId, id));
        if (used > 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "该尺码已被 " + used + " 个 SKU 使用");
        }
        sizeMapper.deleteById(id);
    }

    /** 尺码助手：按脚长或鞋码推荐 */
    public Map<String, Object> recommendSize(BigDecimal footLength, Integer shoeSize, Integer ageMonths) {
        List<PdSize> sizes = sizes();
        PdSize matched = null;
        for (PdSize s : sizes) {
            if (ageMonths != null && s.getAgeMinMonth() != null && s.getAgeMaxMonth() != null) {
                if (ageMonths >= s.getAgeMinMonth() && ageMonths <= s.getAgeMaxMonth()) {
                    matched = s;
                    break;
                }
            } else if (footLength != null && s.getFootMin() != null && s.getFootMax() != null) {
                if (footLength.compareTo(s.getFootMin()) >= 0 && footLength.compareTo(s.getFootMax()) <= 0) {
                    matched = s;
                    break;
                }
            } else if (shoeSize != null && s.getShoeMin() != null && s.getShoeMax() != null) {
                if (shoeSize >= s.getShoeMin() && shoeSize <= s.getShoeMax()) {
                    matched = s;
                    break;
                }
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("recommended", matched);
        result.put("sizes", sizes);
        result.put("tip", matched == null ? "未匹配到合适尺码，建议选择可退换的相邻尺码" : "建议选择 " + matched.getSizeName());
        return result;
    }

    private Long lng(Object v) {
        return v == null || String.valueOf(v).isBlank() ? null : Long.valueOf(String.valueOf(v));
    }

    private Integer intv(Object v) {
        return v == null || String.valueOf(v).isBlank() ? null : Integer.valueOf(String.valueOf(v));
    }

    private BigDecimal dec(Object v) {
        return v == null || String.valueOf(v).isBlank() ? null : new BigDecimal(String.valueOf(v));
    }

    private String str(Object v) {
        return v == null ? null : String.valueOf(v);
    }
}
