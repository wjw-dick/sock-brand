package com.sockbrand.modules.supply.controller;

import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.api.Result;
import com.sockbrand.common.audit.Audit;
import com.sockbrand.common.security.RequiresRole;
import com.sockbrand.modules.supply.entity.SupReconciliation;
import com.sockbrand.modules.supply.entity.SupSettlement;
import com.sockbrand.modules.supply.service.SupplyService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/tenant/supply")
@RequiredArgsConstructor
@RequiresRole({"TENANT_ADMIN", "FINANCE", "WAREHOUSE"})
public class SupplyController {

    private final SupplyService supplyService;

    @GetMapping("/page")
    public Result<PageResult<Map<String, Object>>> page(@RequestParam Map<String, Object> params) {
        return Result.ok(supplyService.supplierPage(params));
    }

    @PostMapping("/save")
    @Audit(module = "供应商", action = "保存供应商")
    public Result<Map<String, Object>> save(@RequestBody Map<String, Object> request) {
        return Result.ok(supplyService.saveSupplier(request));
    }

    @GetMapping("/po/page")
    public Result<PageResult<Map<String, Object>>> poPage(@RequestParam Map<String, Object> params) {
        return Result.ok(supplyService.poPage(null, params));
    }

    @PostMapping("/po/save")
    @Audit(module = "供应商", action = "创建供货单")
    public Result<Map<String, Object>> savePo(@RequestBody Map<String, Object> request) {
        return Result.ok(supplyService.savePo(request));
    }

    @PostMapping("/po/{id}/accept")
    @Audit(module = "供应商", action = "接收供货单")
    public Result<Void> accept(@PathVariable Long id) {
        supplyService.acceptPo(id);
        return Result.ok();
    }

    @PostMapping("/po/{id}/reject")
    @Audit(module = "供应商", action = "拒绝供货单")
    public Result<Void> reject(@PathVariable Long id, @RequestParam String reason) {
        supplyService.rejectPo(id, reason);
        return Result.ok();
    }

    @PostMapping("/po/{id}/ship")
    @Audit(module = "供应商", action = "供货发货")
    public Result<Void> ship(@PathVariable Long id) {
        supplyService.shipPo(id);
        return Result.ok();
    }

    @PostMapping("/po/{id}/receive")
    @Audit(module = "供应商", action = "到货验收")
    public Result<Void> receive(@PathVariable Long id) {
        supplyService.receivePo(id);
        return Result.ok();
    }

    @GetMapping("/reconciliation/page")
    public Result<PageResult<Map<String, Object>>> reconciliationPage(@RequestParam Map<String, Object> params) {
        return Result.ok(supplyService.reconciliationPage(null, params));
    }

    @PostMapping("/reconciliation/create")
    @Audit(module = "供应商", action = "生成对账单")
    public Result<SupReconciliation> createReconciliation(@RequestBody Map<String, Object> request) {
        return Result.ok(supplyService.createReconciliation(request));
    }

    @PostMapping("/reconciliation/{id}/dispute")
    @Audit(module = "供应商", action = "对账差异申诉")
    public Result<Void> dispute(@PathVariable Long id, @RequestParam String reason) {
        supplyService.disputeReconciliation(id, reason);
        return Result.ok();
    }

    @PostMapping("/reconciliation/{id}/confirm")
    @Audit(module = "供应商", action = "确认对账")
    public Result<Void> confirm(@PathVariable Long id) {
        supplyService.confirmReconciliation(id);
        return Result.ok();
    }

    @GetMapping("/settlement/page")
    public Result<PageResult<Map<String, Object>>> settlementPage(@RequestParam Map<String, Object> params) {
        return Result.ok(supplyService.settlementPage(null, params));
    }

    @PostMapping("/settlement/create")
    @Audit(module = "供应商", action = "生成结算单")
    public Result<SupSettlement> createSettlement(@RequestBody Map<String, Object> request) {
        return Result.ok(supplyService.createSettlement(request));
    }

    @PostMapping("/settlement/{id}/invoice-request")
    @Audit(module = "供应商", action = "申请开票")
    public Result<Void> requestInvoice(@PathVariable Long id) {
        supplyService.requestInvoice(id);
        return Result.ok();
    }

    @PostMapping("/settlement/{id}/invoice-issue")
    @Audit(module = "供应商", action = "开票")
    public Result<Void> issueInvoice(@PathVariable Long id) {
        supplyService.issueInvoice(id);
        return Result.ok();
    }

    @PostMapping("/settlement/{id}/paid")
    @Audit(module = "供应商", action = "结算打款")
    public Result<Void> paid(@PathVariable Long id) {
        supplyService.paySettlement(id);
        return Result.ok();
    }
}
