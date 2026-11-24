package com.sockbrand.modules.member.controller;

import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.api.Result;
import com.sockbrand.common.audit.Audit;
import com.sockbrand.common.security.RequiresRole;
import com.sockbrand.modules.member.entity.MemCouponTemplate;
import com.sockbrand.modules.member.entity.MktActivity;
import com.sockbrand.modules.member.service.MemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/tenant/member")
@RequiredArgsConstructor
@RequiresRole({"TENANT_ADMIN", "OPS", "SERVICE"})
public class MemberAdminController {

    private final MemberService memberService;

    @GetMapping("/page")
    public Result<PageResult<Map<String, Object>>> page(@RequestParam Map<String, Object> params) {
        return Result.ok(memberService.memberPage(params));
    }

    @PostMapping("/{id}/points")
    @Audit(module = "会员营销", action = "调整积分")
    public Result<Void> points(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        memberService.adjustPoints(id, Integer.parseInt(String.valueOf(request.getOrDefault("points", 0))),
                String.valueOf(request.getOrDefault("remark", "运营调整")));
        return Result.ok();
    }

    @PostMapping("/{id}/status")
    @Audit(module = "会员营销", action = "启停会员")
    public Result<Void> status(@PathVariable Long id, @RequestParam String status) {
        memberService.toggleStatus(id, status);
        return Result.ok();
    }

    @GetMapping("/coupon/template/list")
    public Result<List<MemCouponTemplate>> couponTemplates() {
        return Result.ok(memberService.couponTemplates());
    }

    @PostMapping("/coupon/template/save")
    @Audit(module = "会员营销", action = "保存优惠券")
    public Result<MemCouponTemplate> saveCouponTemplate(@RequestBody Map<String, Object> request) {
        return Result.ok(memberService.saveCouponTemplate(request));
    }

    @PostMapping("/coupon/issue")
    @Audit(module = "会员营销", action = "发放优惠券")
    public Result<Integer> issue(@RequestBody Map<String, Object> request) {
        Long templateId = Long.valueOf(String.valueOf(request.get("templateId")));
        @SuppressWarnings("unchecked")
        List<Object> ids = (List<Object>) request.getOrDefault("memberIds", List.of());
        List<Long> memberIds = ids.stream().map(o -> Long.valueOf(String.valueOf(o))).toList();
        return Result.ok(memberService.issueCoupons(templateId, memberIds));
    }

    @GetMapping("/activity/list")
    public Result<List<MktActivity>> activities() {
        return Result.ok(memberService.activities(false));
    }

    @PostMapping("/activity/save")
    @Audit(module = "会员营销", action = "保存活动")
    public Result<MktActivity> saveActivity(@RequestBody Map<String, Object> request) {
        return Result.ok(memberService.saveActivity(request));
    }

    @DeleteMapping("/activity/{id}")
    @Audit(module = "会员营销", action = "删除活动")
    public Result<Void> deleteActivity(@PathVariable Long id) {
        memberService.deleteActivity(id);
        return Result.ok();
    }

    @GetMapping("/review/page")
    public Result<PageResult<Map<String, Object>>> reviews(@RequestParam Map<String, Object> params) {
        return Result.ok(memberService.reviewPage(params));
    }

    @PostMapping("/review/{id}/audit")
    @Audit(module = "会员营销", action = "审核评价")
    public Result<Void> audit(@PathVariable Long id, @RequestParam String status) {
        memberService.auditReview(id, status);
        return Result.ok();
    }

    @PostMapping("/review/{id}/reply")
    @Audit(module = "会员营销", action = "回复评价")
    public Result<Void> reply(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        memberService.replyReview(id, String.valueOf(request.getOrDefault("reply", "")));
        return Result.ok();
    }
}
