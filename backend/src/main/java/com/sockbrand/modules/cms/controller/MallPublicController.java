package com.sockbrand.modules.cms.controller;

import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.api.Result;
import com.sockbrand.modules.cms.service.PortalService;
import com.sockbrand.modules.member.entity.MemReview;
import com.sockbrand.modules.member.service.MemberService;
import com.sockbrand.modules.product.service.ProductDictService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/mall/public")
@RequiredArgsConstructor
public class MallPublicController {

    private final PortalService portalService;
    private final ProductDictService dictService;
    private final MemberService memberService;

    @GetMapping("/home")
    public Result<Map<String, Object>> home() {
        return Result.ok(portalService.mallHome());
    }

    @GetMapping("/products")
    public Result<PageResult<Map<String, Object>>> products(@RequestParam Map<String, Object> params) {
        return Result.ok(portalService.products(params));
    }

    @GetMapping("/product/{id}")
    public Result<Map<String, Object>> product(@PathVariable Long id) {
        return Result.ok(portalService.product(id));
    }

    @GetMapping("/reviews/{spuId}")
    public Result<List<MemReview>> reviews(@PathVariable Long spuId) {
        return Result.ok(memberService.productReviews(spuId));
    }

    @GetMapping("/size-guide")
    public Result<Map<String, Object>> sizeGuide() {
        return Result.ok(portalService.sizeGuide());
    }

    @GetMapping("/size/recommend")
    public Result<Map<String, Object>> recommend(@RequestParam(required = false) BigDecimal footLength,
                                                 @RequestParam(required = false) Integer shoeSize,
                                                 @RequestParam(required = false) Integer ageMonths) {
        return Result.ok(dictService.recommendSize(footLength, shoeSize, ageMonths));
    }
}
