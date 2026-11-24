package com.sockbrand.modules.order.controller;

import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.api.Result;
import com.sockbrand.common.context.UserContext;
import com.sockbrand.modules.order.entity.OrdRefund;
import com.sockbrand.modules.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/mall/order")
@RequiredArgsConstructor
public class MallOrderController {

    private final OrderService orderService;

    @PostMapping("/create")
    public Result<Map<String, Object>> create(@RequestBody Map<String, Object> request) {
        request.put("orderType", "RETAIL");
        request.put("memberId", UserContext.getMemberId());
        return Result.ok(orderService.create(request));
    }

    @GetMapping("/page")
    public Result<PageResult<Map<String, Object>>> page(@RequestParam Map<String, Object> params) {
        return Result.ok(orderService.memberPage(UserContext.getMemberId(), params));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(orderService.memberDetail(UserContext.getMemberId(), id));
    }

    @PostMapping("/{id}/pay")
    public Result<Map<String, Object>> pay(@PathVariable Long id) {
        return Result.ok(orderService.mockPay(id, "FULL"));
    }

    @PostMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id) {
        orderService.cancel(id, "用户取消");
        return Result.ok();
    }

    @PostMapping("/{id}/confirm")
    public Result<Void> confirm(@PathVariable Long id) {
        orderService.confirm(id);
        return Result.ok();
    }

    @PostMapping("/{id}/refund")
    public Result<OrdRefund> refund(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        return Result.ok(orderService.applyRefund(id, request));
    }
}
