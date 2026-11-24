package com.sockbrand.modules.product.controller;

import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.api.Result;
import com.sockbrand.common.audit.Audit;
import com.sockbrand.common.security.RequiresRole;
import com.sockbrand.modules.product.service.PriceService;
import com.sockbrand.modules.product.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/tenant/product")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;
    private final PriceService priceService;

    @GetMapping("/page")
    public Result<PageResult<Map<String, Object>>> page(@RequestParam Map<String, Object> params) {
        return Result.ok(productService.page(params));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(productService.detail(id));
    }

    @PostMapping("/save")
    @Audit(module = "商品中心", action = "保存商品")
    @RequiresRole({"TENANT_ADMIN", "PRODUCT", "OPS"})
    public Result<Map<String, Object>> save(@RequestBody Map<String, Object> request) {
        return Result.ok(productService.saveSpu(request));
    }

    @DeleteMapping("/{id}")
    @Audit(module = "商品中心", action = "删除商品")
    @RequiresRole({"TENANT_ADMIN", "PRODUCT"})
    public Result<Void> delete(@PathVariable Long id) {
        productService.deleteSpu(id);
        return Result.ok();
    }

    @GetMapping("/{id}/compliance")
    public Result<Map<String, Object>> compliance(@PathVariable Long id) {
        return Result.ok(productService.compliance(id));
    }

    @PostMapping("/{id}/publish")
    @Audit(module = "商品中心", action = "上架商品")
    @RequiresRole({"TENANT_ADMIN", "PRODUCT", "OPS"})
    public Result<Void> publish(@PathVariable Long id) {
        productService.publish(id);
        return Result.ok();
    }

    @PostMapping("/{id}/off-shelf")
    @Audit(module = "商品中心", action = "下架商品")
    @RequiresRole({"TENANT_ADMIN", "PRODUCT", "OPS"})
    public Result<Void> offShelf(@PathVariable Long id) {
        productService.offShelf(id);
        return Result.ok();
    }

    @GetMapping("/{id}/hangtag")
    public Result<Map<String, Object>> hangtag(@PathVariable Long id) {
        return Result.ok(productService.hangtag(id));
    }

    @PostMapping("/{id}/matrix")
    @Audit(module = "SKU 矩阵", action = "生成矩阵")
    @RequiresRole({"TENANT_ADMIN", "PRODUCT"})
    public Result<Map<String, Object>> matrix(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        @SuppressWarnings("unchecked")
        List<Object> colors = (List<Object>) request.getOrDefault("colorIds", List.of());
        @SuppressWarnings("unchecked")
        List<Object> sizes = (List<Object>) request.getOrDefault("sizeIds", List.of());
        List<Long> colorIds = colors.stream().map(o -> Long.valueOf(String.valueOf(o))).toList();
        List<Long> sizeIds = sizes.stream().map(o -> Long.valueOf(String.valueOf(o))).toList();
        return Result.ok(productService.generateMatrix(id, colorIds, sizeIds,
                dec(request.get("retailPrice")), dec(request.get("memberPrice")),
                dec(request.get("agentPrice")), dec(request.get("costPrice"))));
    }

    @PostMapping("/{id}/skus")
    @Audit(module = "SKU 矩阵", action = "批量更新 SKU")
    @RequiresRole({"TENANT_ADMIN", "PRODUCT"})
    public Result<Void> updateSkus(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> skus = (List<Map<String, Object>>) request.getOrDefault("skus", List.of());
        productService.updateSkus(id, skus);
        return Result.ok();
    }

    @PostMapping("/{id}/color-image")
    @Audit(module = "SKU 矩阵", action = "按色绑图")
    @RequiresRole({"TENANT_ADMIN", "PRODUCT"})
    public Result<Void> bindColorImage(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        productService.bindColorImage(id, Long.valueOf(String.valueOf(request.get("colorId"))),
                String.valueOf(request.get("url")));
        return Result.ok();
    }

    @PostMapping("/{id}/wholesale")
    @Audit(module = "价格体系", action = "保存批发阶梯价")
    @RequiresRole({"TENANT_ADMIN", "PRODUCT", "FINANCE"})
    public Result<Void> wholesale(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        productService.saveWholesalePrices(id, (List<?>) request.getOrDefault("tiers", List.of()));
        return Result.ok();
    }

    @PostMapping("/bom/{setSkuId}")
    @Audit(module = "商品中心", action = "保存套装 BOM")
    @RequiresRole({"TENANT_ADMIN", "PRODUCT"})
    public Result<Void> bom(@PathVariable Long setSkuId, @RequestBody Map<String, Object> request) {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) request.getOrDefault("items", List.of());
        productService.saveBom(setSkuId, items);
        return Result.ok();
    }

    @GetMapping("/price/quote")
    public Result<Map<String, Object>> quote(@RequestParam Long skuId, @RequestParam(defaultValue = "RETAIL") String channel,
                                             @RequestParam(defaultValue = "1") int qty,
                                             @RequestParam(defaultValue = "false") boolean member) {
        PriceService.MapPrice p = priceService.quote(skuId, channel, qty, member);
        return Result.ok(Map.of("skuId", skuId, "unitPrice", p.unitPrice, "qty", qty, "amount", p.amount));
    }

    private BigDecimal dec(Object v) {
        return v == null || String.valueOf(v).isBlank() ? null : new BigDecimal(String.valueOf(v));
    }
}
