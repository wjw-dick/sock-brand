package com.sockbrand.modules.supply.controller;

import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.api.Result;
import com.sockbrand.common.audit.Audit;
import com.sockbrand.common.security.RequiresRole;
import com.sockbrand.modules.supply.entity.SupReconciliation;
import com.sockbrand.modules.supply.entity.SupSettlement;
import com.sockbrand.modules.supply.entity.SupSupplier;
import com.sockbrand.modules.supply.service.SupplyService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/supplier")
@RequiredArgsConstructor
@RequiresRole("SUPPLIER")
public class SupplierPortalController {

    private final SupplyService supplyService;

    @GetMapping("/profile")
    public Result<Map<String, Object>> profile() {
        return Result.ok(supplyService.supplierProfile());
    }

    @GetMapping("/po/page")
    public Result<PageResult<Map<String, Object>>> poPage(@RequestParam Map<String, Object> params) {
        SupSupplier supplier = supplyService.currentSupplier();
        return Result.ok(supplyService.poPage(supplier.getId(), params));
    }

    @PostMapping("/po/{id}/accept")
    @Audit(module = "供应商端", action = "接单")
    public Result<Void> accept(@PathVariable Long id) {
        supplyService.acceptPo(id);
        return Result.ok();
    }

    @PostMapping("/po/{id}/reject")
    @Audit(module = "供应商端", action = "拒单")
    public Result<Void> reject(@PathVariable Long id, @RequestParam String reason) {
        supplyService.rejectPo(id, reason);
        return Result.ok();
    }

    @PostMapping("/po/{id}/ship")
    @Audit(module = "供应商端", action = "发货")
    public Result<Void> ship(@PathVariable Long id) {
        supplyService.shipPo(id);
        return Result.ok();
    }

    @GetMapping("/reconciliation/page")
    public Result<PageResult<Map<String, Object>>> reconciliationPage(@RequestParam Map<String, Object> params) {
        SupSupplier supplier = supplyService.currentSupplier();
        return Result.ok(supplyService.reconciliationPage(supplier.getId(), params));
    }

    @PostMapping("/reconciliation/{id}/dispute")
    @Audit(module = "供应商端", action = "对账申诉")
    public Result<Void> dispute(@PathVariable Long id, @RequestParam String reason) {
        supplyService.disputeReconciliation(id, reason);
        return Result.ok();
    }

    @GetMapping("/settlement/page")
    public Result<PageResult<Map<String, Object>>> settlementPage(@RequestParam Map<String, Object> params) {
        SupSupplier supplier = supplyService.currentSupplier();
        return Result.ok(supplyService.settlementPage(supplier.getId(), params));
    }

    @PostMapping("/settlement/{id}/invoice-request")
    @Audit(module = "供应商端", action = "开票申请")
    public Result<Void> requestInvoice(@PathVariable Long id) {
        supplyService.requestInvoice(id);
        return Result.ok();
    }

    @PostMapping("/qualification")
    @Audit(module = "供应商端", action = "更新资质")
    public Result<Void> updateQualification(@RequestBody Map<String, Object> request) {
        supplyService.updateQualification(request);
        return Result.ok();
    }
}
