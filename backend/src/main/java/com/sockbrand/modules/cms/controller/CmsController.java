package com.sockbrand.modules.cms.controller;

import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.api.Result;
import com.sockbrand.common.audit.Audit;
import com.sockbrand.common.security.RequiresRole;
import com.sockbrand.modules.cms.entity.CmsArticle;
import com.sockbrand.modules.cms.entity.CmsAsset;
import com.sockbrand.modules.cms.entity.CmsBanner;
import com.sockbrand.modules.cms.entity.CmsFactory;
import com.sockbrand.modules.cms.service.CmsService;
import com.sockbrand.modules.product.entity.PdQuote;
import com.sockbrand.modules.product.entity.PdSample;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/tenant/cms")
@RequiredArgsConstructor
@RequiresRole({"TENANT_ADMIN", "OPS"})
public class CmsController {

    private final CmsService cmsService;

    @GetMapping("/factory")
    public Result<CmsFactory> factory() {
        return Result.ok(cmsService.factory());
    }

    @PostMapping("/factory")
    @Audit(module = "工厂实力", action = "保存工厂档案")
    public Result<CmsFactory> saveFactory(@RequestBody Map<String, Object> request) {
        return Result.ok(cmsService.saveFactory(request));
    }

    @GetMapping("/asset/list")
    public Result<List<CmsAsset>> assets(@RequestParam(required = false) String assetType) {
        return Result.ok(cmsService.assets(assetType));
    }

    @PostMapping("/asset/save")
    @Audit(module = "工厂实力", action = "保存素材")
    public Result<CmsAsset> saveAsset(@RequestBody Map<String, Object> request) {
        return Result.ok(cmsService.saveAsset(request));
    }

    @DeleteMapping("/asset/{id}")
    @Audit(module = "工厂实力", action = "删除素材")
    public Result<Void> deleteAsset(@PathVariable Long id) {
        cmsService.deleteAsset(id);
        return Result.ok();
    }

    @GetMapping("/article/page")
    public Result<PageResult<CmsArticle>> articlePage(@RequestParam Map<String, Object> params) {
        return Result.ok(cmsService.articlePage(params));
    }

    @PostMapping("/article/save")
    @Audit(module = "内容运营", action = "保存文章")
    public Result<CmsArticle> saveArticle(@RequestBody Map<String, Object> request) {
        return Result.ok(cmsService.saveArticle(request));
    }

    @PostMapping("/article/{id}/publish")
    @Audit(module = "内容运营", action = "发布文章")
    public Result<Void> publishArticle(@PathVariable Long id) {
        cmsService.publishArticle(id);
        return Result.ok();
    }

    @DeleteMapping("/article/{id}")
    @Audit(module = "内容运营", action = "删除文章")
    public Result<Void> deleteArticle(@PathVariable Long id) {
        cmsService.deleteArticle(id);
        return Result.ok();
    }

    @GetMapping("/banner/list")
    public Result<List<CmsBanner>> banners(@RequestParam(required = false) String endType) {
        return Result.ok(cmsService.banners(endType));
    }

    @PostMapping("/banner/save")
    @Audit(module = "内容运营", action = "保存轮播")
    public Result<CmsBanner> saveBanner(@RequestBody Map<String, Object> request) {
        return Result.ok(cmsService.saveBanner(request));
    }

    @DeleteMapping("/banner/{id}")
    @Audit(module = "内容运营", action = "删除轮播")
    public Result<Void> deleteBanner(@PathVariable Long id) {
        cmsService.deleteBanner(id);
        return Result.ok();
    }

    @GetMapping("/inquiry/page")
    public Result<PageResult<Map<String, Object>>> inquiryPage(@RequestParam Map<String, Object> params) {
        return Result.ok(cmsService.inquiryPage(params));
    }

    @PostMapping("/inquiry/{id}/update")
    @Audit(module = "OEM 询盘", action = "更新询盘")
    public Result<Void> updateInquiry(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        cmsService.updateInquiry(id, request);
        return Result.ok();
    }

    @PostMapping("/inquiry/{id}/quote")
    @Audit(module = "OEM 询盘", action = "创建报价")
    public Result<PdQuote> quote(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        return Result.ok(cmsService.createQuote(id, request));
    }

    @PostMapping("/inquiry/{id}/sample")
    @Audit(module = "OEM 询盘", action = "打样记录")
    public Result<PdSample> sample(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        return Result.ok(cmsService.createSample(id, request));
    }

    @PostMapping("/inquiry/{id}/convert")
    @Audit(module = "OEM 询盘", action = "询盘转订单")
    public Result<Map<String, Object>> convert(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        return Result.ok(cmsService.convertInquiry(id, request));
    }
}
