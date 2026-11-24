package com.sockbrand.modules.order.controller;

import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.api.Result;
import com.sockbrand.common.audit.Audit;
import com.sockbrand.common.security.RequiresRole;
import com.sockbrand.modules.order.entity.OrdRefund;
import com.sockbrand.modules.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/tenant/order")
@RequiredArgsConstructor
public class TenantOrderController {

    private final OrderService orderService;

    @GetMapping("/page")
    @RequiresRole({"TENANT_ADMIN", "OPS", "SERVICE", "FINANCE", "DIST_MGR", "WAREHOUSE"})
    public Result<PageResult<Map<String, Object>>> page(@RequestParam Map<String, Object> params) {
        return Result.ok(orderService.page(params));
    }

    @GetMapping("/{id}")
    @RequiresRole({"TENANT_ADMIN", "OPS", "SERVICE", "FINANCE", "DIST_MGR", "WAREHOUSE"})
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(orderService.detail(id));
    }

    @PostMapping("/create")
    @Audit(module = "订单中心", action = "创建订单")
    @RequiresRole({"TENANT_ADMIN", "OPS", "SERVICE", "DIST_MGR"})
    public Result<Map<String, Object>> create(@RequestBody Map<String, Object> request) {
        return Result.ok(orderService.create(request));
    }

    @PostMapping("/{id}/pay")
    @Audit(module = "订单中心", action = "模拟支付")
    @RequiresRole({"TENANT_ADMIN", "OPS", "FINANCE"})
    public Result<Map<String, Object>> pay(@PathVariable Long id,
                                           @RequestParam(required = false) String payType) {
        return Result.ok(orderService.mockPay(id, payType));
    }

    @PostMapping("/{id}/cancel")
    @Audit(module = "订单中心", action = "取消订单")
    @RequiresRole({"TENANT_ADMIN", "OPS", "SERVICE", "FINANCE"})
    public Result<Void> cancel(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        orderService.cancel(id, body == null ? null : String.valueOf(body.get("reason")));
        return Result.ok();
    }

    @PostMapping("/{id}/confirm")
    @Audit(module = "订单中心", action = "确认收货")
    @RequiresRole({"TENANT_ADMIN", "OPS"})
    public Result<Void> confirm(@PathVariable Long id) {
        orderService.confirm(id);
        return Result.ok();
    }

    @PostMapping("/{id}/refund")
    @Audit(module = "售后", action = "发起售后")
    @RequiresRole({"TENANT_ADMIN", "OPS", "SERVICE"})
    public Result<OrdRefund> refund(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        return Result.ok(orderService.applyRefund(id, request));
    }

    @PostMapping("/refund/{refundId}/approve")
    @Audit(module = "售后", action = "审批售后")
    @RequiresRole({"TENANT_ADMIN", "SERVICE", "FINANCE"})
    public Result<Void> approveRefund(@PathVariable Long refundId, @RequestParam boolean approve,
                                      @RequestParam(required = false) String remark) {
        orderService.approveRefund(refundId, approve, remark);
        return Result.ok();
    }

    @GetMapping("/refund/page")
    @RequiresRole({"TENANT_ADMIN", "OPS", "SERVICE", "FINANCE"})
    public Result<PageResult<Map<String, Object>>> refundPage(@RequestParam Map<String, Object> params) {
        return Result.ok(orderService.refundPage(params));
    }

    @GetMapping("/dashboard")
    @RequiresRole({"TENANT_ADMIN", "OPS", "SERVICE", "FINANCE", "DIST_MGR", "WAREHOUSE"})
    public Result<Map<String, Object>> dashboard() {
        return Result.ok(orderService.dashboard());
    }
}
