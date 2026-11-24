package com.sockbrand.modules.member.controller;

import com.sockbrand.common.api.Result;
import com.sockbrand.common.context.UserContext;
import com.sockbrand.modules.member.entity.MemAddress;
import com.sockbrand.modules.member.entity.MemPointsLog;
import com.sockbrand.modules.member.entity.MemReview;
import com.sockbrand.modules.member.entity.MktActivity;
import com.sockbrand.modules.member.service.MemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/member")
@RequiredArgsConstructor
public class MemberController {

    private final MemberService memberService;

    @GetMapping("/profile")
    public Result<Map<String, Object>> profile() {
        return Result.ok(memberService.profile(UserContext.getMemberId()));
    }

    @PostMapping("/profile")
    public Result<Void> updateProfile(@RequestBody Map<String, Object> request) {
        memberService.updateProfile(request);
        return Result.ok();
    }

    @GetMapping("/points/logs")
    public Result<List<MemPointsLog>> pointsLogs() {
        return Result.ok(memberService.pointsLogs(UserContext.getMemberId()));
    }

    @GetMapping("/coupons")
    public Result<List<Map<String, Object>>> coupons() {
        return Result.ok(memberService.memberCoupons(UserContext.getMemberId()));
    }

    @GetMapping("/activities")
    public Result<List<MktActivity>> activities() {
        return Result.ok(memberService.activities(true));
    }

    @GetMapping("/addresses")
    public Result<List<MemAddress>> addresses() {
        return Result.ok(memberService.addresses(UserContext.getMemberId()));
    }

    @PostMapping("/address/save")
    public Result<MemAddress> saveAddress(@RequestBody Map<String, Object> request) {
        return Result.ok(memberService.saveAddress(request));
    }

    @DeleteMapping("/address/{id}")
    public Result<Void> deleteAddress(@PathVariable Long id) {
        memberService.deleteAddress(id);
        return Result.ok();
    }

    @GetMapping("/favorites")
    public Result<List<Map<String, Object>>> favorites() {
        return Result.ok(memberService.favorites(UserContext.getMemberId()));
    }

    @PostMapping("/favorite/{spuId}")
    public Result<Void> addFavorite(@PathVariable Long spuId) {
        memberService.addFavorite(spuId);
        return Result.ok();
    }

    @DeleteMapping("/favorite/{spuId}")
    public Result<Void> removeFavorite(@PathVariable Long spuId) {
        memberService.removeFavorite(spuId);
        return Result.ok();
    }

    @GetMapping("/cart")
    public Result<List<Map<String, Object>>> cart() {
        return Result.ok(memberService.cart(UserContext.getMemberId()));
    }

    @PostMapping("/cart/add")
    public Result<Void> addCart(@RequestBody Map<String, Object> request) {
        memberService.addCart(Long.valueOf(String.valueOf(request.get("skuId"))),
                Integer.parseInt(String.valueOf(request.getOrDefault("qty", 1))));
        return Result.ok();
    }

    @PostMapping("/cart/{id}")
    public Result<Void> updateCart(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        memberService.updateCart(id, Integer.parseInt(String.valueOf(request.getOrDefault("qty", 1))));
        return Result.ok();
    }

    @DeleteMapping("/cart/{id}")
    public Result<Void> removeCart(@PathVariable Long id) {
        memberService.removeCart(id);
        return Result.ok();
    }

    @PostMapping("/review")
    public Result<MemReview> review(@RequestBody Map<String, Object> request) {
        return Result.ok(memberService.submitReview(request));
    }
}
