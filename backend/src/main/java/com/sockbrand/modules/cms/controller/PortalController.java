package com.sockbrand.modules.cms.controller;

import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.api.Result;
import com.sockbrand.modules.cms.entity.CmsArticle;
import com.sockbrand.modules.cms.entity.CmsFactory;
import com.sockbrand.modules.cms.service.CmsService;
import com.sockbrand.modules.cms.service.PortalService;
import com.sockbrand.modules.product.entity.PdInquiry;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/portal")
@RequiredArgsConstructor
public class PortalController {

    private final PortalService portalService;
    private final CmsService cmsService;

    @GetMapping("/nav")
    public Result<List<Map<String, Object>>> nav() {
        return Result.ok(portalService.nav());
    }

    @GetMapping("/site")
    public Result<Map<String, Object>> site() {
        return Result.ok(portalService.site());
    }

    @GetMapping("/home")
    public Result<Map<String, Object>> home() {
        return Result.ok(portalService.home());
    }

    @GetMapping("/products")
    public Result<PageResult<Map<String, Object>>> products(@RequestParam Map<String, Object> params) {
        return Result.ok(portalService.products(params));
    }

    @GetMapping("/product/{id}")
    public Result<Map<String, Object>> product(@PathVariable Long id) {
        return Result.ok(portalService.product(id));
    }

    @GetMapping("/factory")
    public Result<CmsFactory> factory() {
        return Result.ok(cmsService.factory());
    }

    @GetMapping("/articles")
    public Result<PageResult<CmsArticle>> articles(@RequestParam Map<String, Object> params) {
        return Result.ok(portalService.articlePage(params));
    }

    @GetMapping("/article/{id}")
    public Result<CmsArticle> article(@PathVariable Long id) {
        return Result.ok(portalService.article(id));
    }

    @GetMapping("/size-guide")
    public Result<Map<String, Object>> sizeGuide() {
        return Result.ok(portalService.sizeGuide());
    }

    @PostMapping("/inquiry")
    public Result<PdInquiry> inquiry(@RequestBody Map<String, Object> request) {
        return Result.ok(cmsService.submitInquiry(request));
    }
}
