package com.sockbrand.modules.distribution.controller;

import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.api.Result;
import com.sockbrand.common.security.RequiresRole;
import com.sockbrand.modules.distribution.entity.DistDistributor;
import com.sockbrand.modules.distribution.entity.DistMaterial;
import com.sockbrand.modules.distribution.entity.DistWithdraw;
import com.sockbrand.modules.distribution.service.DistributionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/channel")
@RequiredArgsConstructor
@RequiresRole("CHANNEL")
public class ChannelController {

    private final DistributionService distributionService;

    @GetMapping("/profile")
    public Result<Map<String, Object>> profile() {
        return Result.ok(distributionService.channelProfile());
    }

    @GetMapping("/products")
    public Result<List<Map<String, Object>>> products(@RequestParam(required = false) String keyword) {
        return Result.ok(distributionService.channelProducts(keyword));
    }

    @PostMapping("/order/create")
    public Result<Map<String, Object>> createOrder(@RequestBody Map<String, Object> request) {
        return Result.ok(distributionService.channelCreateOrder(request));
    }

    @GetMapping("/order/page")
    public Result<PageResult<Map<String, Object>>> orders(@RequestParam Map<String, Object> params) {
        return Result.ok(distributionService.channelOrders(params));
    }

    @GetMapping("/order/{id}")
    public Result<Map<String, Object>> orderDetail(@PathVariable Long id) {
        return Result.ok(distributionService.channelOrderDetail(id));
    }

    @GetMapping("/commission/summary")
    public Result<Map<String, Object>> commissionSummary() {
        DistDistributor d = distributionService.currentDistributor();
        return Result.ok(distributionService.commissionSummary(d.getId()));
    }

    @GetMapping("/commission/page")
    public Result<PageResult<Map<String, Object>>> commissions(@RequestParam Map<String, Object> params) {
        DistDistributor d = distributionService.currentDistributor();
        return Result.ok(distributionService.commissionPage(d.getId(), params));
    }

    @GetMapping("/settlement/page")
    public Result<PageResult<Map<String, Object>>> settlements(@RequestParam Map<String, Object> params) {
        DistDistributor d = distributionService.currentDistributor();
        return Result.ok(distributionService.settlementPage(d.getId(), params));
    }

    @PostMapping("/settlement/{id}/confirm")
    public Result<Void> confirmSettlement(@PathVariable Long id) {
        distributionService.confirmSettlement(id);
        return Result.ok();
    }

    @PostMapping("/withdraw")
    public Result<DistWithdraw> withdraw(@RequestBody Map<String, Object> request) {
        DistDistributor d = distributionService.currentDistributor();
        return Result.ok(distributionService.applyWithdraw(d.getId(),
                new BigDecimal(String.valueOf(request.get("amount")))));
    }

    @GetMapping("/withdraw/list")
    public Result<List<DistWithdraw>> withdraws() {
        DistDistributor d = distributionService.currentDistributor();
        return Result.ok(distributionService.withdraws(d.getId()));
    }

    @GetMapping("/material/list")
    public Result<List<DistMaterial>> materials() {
        return Result.ok(distributionService.materials());
    }

    @GetMapping("/sub/list")
    public Result<List<Map<String, Object>>> subDistributors() {
        return Result.ok(distributionService.subDistributors());
    }
}
