package com.sockbrand.modules.product.controller;

import com.sockbrand.common.api.Result;
import com.sockbrand.common.audit.Audit;
import com.sockbrand.common.security.RequiresRole;
import com.sockbrand.modules.product.entity.PdColor;
import com.sockbrand.modules.product.entity.PdSize;
import com.sockbrand.modules.product.service.ProductDictService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/tenant/product/dict")
@RequiredArgsConstructor
public class ProductDictController {

    private final ProductDictService dictService;

    @GetMapping("/category/tree")
    public Result<List<Map<String, Object>>> categoryTree() {
        return Result.ok(dictService.categoryTree());
    }

    @PostMapping("/category/save")
    @Audit(module = "商品字典", action = "保存分类")
    @RequiresRole({"TENANT_ADMIN", "PRODUCT"})
    public Result<?> saveCategory(@RequestBody Map<String, Object> request) {
        return Result.ok(dictService.saveCategory(request));
    }

    @DeleteMapping("/category/{id}")
    @Audit(module = "商品字典", action = "删除分类")
    @RequiresRole({"TENANT_ADMIN", "PRODUCT"})
    public Result<Void> deleteCategory(@PathVariable Long id) {
        dictService.deleteCategory(id);
        return Result.ok();
    }

    @GetMapping("/colors")
    public Result<List<PdColor>> colors() {
        return Result.ok(dictService.colors());
    }

    @PostMapping("/color/save")
    @Audit(module = "商品字典", action = "保存颜色")
    @RequiresRole({"TENANT_ADMIN", "PRODUCT"})
    public Result<PdColor> saveColor(@RequestBody Map<String, Object> request) {
        return Result.ok(dictService.saveColor(request));
    }

    @DeleteMapping("/color/{id}")
    @Audit(module = "商品字典", action = "删除颜色")
    @RequiresRole({"TENANT_ADMIN", "PRODUCT"})
    public Result<Void> deleteColor(@PathVariable Long id) {
        dictService.deleteColor(id);
        return Result.ok();
    }

    @GetMapping("/sizes")
    public Result<List<PdSize>> sizes() {
        return Result.ok(dictService.sizes());
    }

    @PostMapping("/size/save")
    @Audit(module = "商品字典", action = "保存尺码")
    @RequiresRole({"TENANT_ADMIN", "PRODUCT"})
    public Result<PdSize> saveSize(@RequestBody Map<String, Object> request) {
        return Result.ok(dictService.saveSize(request));
    }

    @DeleteMapping("/size/{id}")
    @Audit(module = "商品字典", action = "删除尺码")
    @RequiresRole({"TENANT_ADMIN", "PRODUCT"})
    public Result<Void> deleteSize(@PathVariable Long id) {
        dictService.deleteSize(id);
        return Result.ok();
    }

    @GetMapping("/size/recommend")
    public Result<Map<String, Object>> recommend(@RequestParam(required = false) BigDecimal footLength,
                                                 @RequestParam(required = false) Integer shoeSize,
                                                 @RequestParam(required = false) Integer ageMonths) {
        return Result.ok(dictService.recommendSize(footLength, shoeSize, ageMonths));
    }
}
