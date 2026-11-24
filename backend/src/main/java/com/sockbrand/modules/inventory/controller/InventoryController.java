package com.sockbrand.modules.inventory.controller;

import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.api.Result;
import com.sockbrand.common.audit.Audit;
import com.sockbrand.common.security.RequiresRole;
import com.sockbrand.modules.inventory.entity.*;
import com.sockbrand.modules.inventory.service.InventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/tenant/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;

    @GetMapping("/warehouse/list")
    public Result<List<InvWarehouse>> warehouses() {
        return Result.ok(inventoryService.warehouses());
    }

    @PostMapping("/warehouse/save")
    @Audit(module = "仓库管理", action = "保存仓库")
    @RequiresRole({"TENANT_ADMIN", "WAREHOUSE"})
    public Result<InvWarehouse> saveWarehouse(@RequestBody Map<String, Object> request) {
        return Result.ok(inventoryService.saveWarehouse(request));
    }

    @DeleteMapping("/warehouse/{id}")
    @Audit(module = "仓库管理", action = "删除仓库")
    @RequiresRole({"TENANT_ADMIN", "WAREHOUSE"})
    public Result<Void> deleteWarehouse(@PathVariable Long id) {
        inventoryService.deleteWarehouse(id);
        return Result.ok();
    }

    @GetMapping("/stock/page")
    public Result<PageResult<Map<String, Object>>> stockPage(@RequestParam Map<String, Object> params) {
        return Result.ok(inventoryService.stockPage(params));
    }

    @GetMapping("/stock/batches")
    public Result<List<Map<String, Object>>> batches(@RequestParam Long skuId) {
        return Result.ok(inventoryService.batches(skuId));
    }

    @GetMapping("/stock/available")
    public Result<Map<String, Object>> available(@RequestParam Long skuId,
                                                 @RequestParam(defaultValue = "RETAIL") String channel) {
        return Result.ok(Map.of("skuId", skuId, "channel", channel,
                "available", inventoryService.availableForSaleSku(skuId, channel)));
    }

    @PostMapping("/stock/inbound")
    @Audit(module = "库存中心", action = "入库")
    @RequiresRole({"TENANT_ADMIN", "WAREHOUSE"})
    public Result<Void> inbound(@RequestBody Map<String, Object> request) {
        inventoryService.inbound(Long.valueOf(String.valueOf(request.get("skuId"))),
                Long.valueOf(String.valueOf(request.get("warehouseId"))),
                String.valueOf(request.getOrDefault("batchNo", "")),
                Integer.parseInt(String.valueOf(request.get("qty"))),
                String.valueOf(request.getOrDefault("bizNo", "")),
                String.valueOf(request.getOrDefault("txnType", "PROD_IN")),
                String.valueOf(request.getOrDefault("remark", "手工入库")));
        return Result.ok();
    }

    @PostMapping("/stock/outbound")
    @Audit(module = "库存中心", action = "出库")
    @RequiresRole({"TENANT_ADMIN", "WAREHOUSE"})
    public Result<Void> outbound(@RequestBody Map<String, Object> request) {
        inventoryService.outbound(Long.valueOf(String.valueOf(request.get("skuId"))),
                Long.valueOf(String.valueOf(request.get("warehouseId"))),
                String.valueOf(request.getOrDefault("batchNo", "")),
                Integer.parseInt(String.valueOf(request.get("qty"))),
                String.valueOf(request.getOrDefault("txnType", "MANUAL_OUT")),
                String.valueOf(request.getOrDefault("remark", "手工出库")));
        return Result.ok();
    }

    @GetMapping("/channel-alloc")
    public Result<List<Map<String, Object>>> channelAlloc(@RequestParam Long skuId) {
        return Result.ok(inventoryService.channelAlloc(skuId));
    }

    @PostMapping("/channel-alloc/save")
    @Audit(module = "库存中心", action = "保存渠道分配")
    @RequiresRole({"TENANT_ADMIN", "WAREHOUSE"})
    public Result<Void> saveChannelAlloc(@RequestBody Map<String, Object> request) {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) request.getOrDefault("items", List.of());
        inventoryService.saveChannelAlloc(Long.valueOf(String.valueOf(request.get("skuId"))), items);
        return Result.ok();
    }

    @GetMapping("/txn/page")
    public Result<PageResult<InvTxn>> txnPage(@RequestParam Map<String, Object> params) {
        return Result.ok(inventoryService.txnPage(params));
    }

    @GetMapping("/check/page")
    public Result<PageResult<InvCheck>> checkPage(@RequestParam Map<String, Object> params) {
        return Result.ok(inventoryService.checkPage(params));
    }

    @PostMapping("/check/create")
    @Audit(module = "盘点", action = "创建盘点单")
    @RequiresRole({"TENANT_ADMIN", "WAREHOUSE"})
    public Result<InvCheck> createCheck(@RequestBody Map<String, Object> request) {
        return Result.ok(inventoryService.createCheck(request));
    }

    @GetMapping("/check/{id}/items")
    public Result<List<InvCheckItem>> checkItems(@PathVariable Long id) {
        return Result.ok(inventoryService.checkItems(id));
    }

    @PostMapping("/check/{id}/submit")
    @Audit(module = "盘点", action = "提交盘点")
    @RequiresRole({"TENANT_ADMIN", "WAREHOUSE"})
    public Result<Void> submitCheck(@PathVariable Long id) {
        inventoryService.submitCheck(id);
        return Result.ok();
    }

    @PostMapping("/check/{id}/approve")
    @Audit(module = "盘点", action = "审批盘点差异")
    @RequiresRole({"TENANT_ADMIN", "WAREHOUSE", "FINANCE"})
    public Result<Void> approveCheck(@PathVariable Long id) {
        inventoryService.approveCheck(id);
        return Result.ok();
    }

    @GetMapping("/loss/page")
    public Result<PageResult<InvLoss>> lossPage(@RequestParam Map<String, Object> params) {
        return Result.ok(inventoryService.lossPage(params));
    }

    @PostMapping("/loss/create")
    @Audit(module = "报损", action = "创建报损")
    @RequiresRole({"TENANT_ADMIN", "WAREHOUSE"})
    public Result<InvLoss> createLoss(@RequestBody Map<String, Object> request) {
        return Result.ok(inventoryService.createLoss(request));
    }

    @PostMapping("/loss/{id}/approve")
    @Audit(module = "报损", action = "审批报损")
    @RequiresRole({"TENANT_ADMIN", "WAREHOUSE", "FINANCE"})
    public Result<Void> approveLoss(@PathVariable Long id) {
        inventoryService.approveLoss(id);
        return Result.ok();
    }

    @GetMapping("/transfer/page")
    public Result<PageResult<InvTransfer>> transferPage(@RequestParam Map<String, Object> params) {
        return Result.ok(inventoryService.transferPage(params));
    }

    @PostMapping("/transfer/create")
    @Audit(module = "调拨", action = "创建调拨")
    @RequiresRole({"TENANT_ADMIN", "WAREHOUSE"})
    public Result<InvTransfer> createTransfer(@RequestBody Map<String, Object> request) {
        return Result.ok(inventoryService.createTransfer(request));
    }

    @PostMapping("/transfer/{id}/approve")
    @Audit(module = "调拨", action = "审批调拨")
    @RequiresRole({"TENANT_ADMIN", "WAREHOUSE"})
    public Result<Void> approveTransfer(@PathVariable Long id) {
        inventoryService.approveTransfer(id);
        return Result.ok();
    }

    @GetMapping("/alerts")
    public Result<Map<String, Object>> alerts() {
        return Result.ok(inventoryService.alerts());
    }

    @GetMapping("/reconcile")
    public Result<Map<String, Object>> reconcile() {
        return Result.ok(inventoryService.reconcile());
    }
}
