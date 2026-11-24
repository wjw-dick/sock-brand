package com.sockbrand.modules.fulfill.controller;

import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.api.Result;
import com.sockbrand.common.audit.Audit;
import com.sockbrand.common.security.RequiresRole;
import com.sockbrand.modules.fulfill.entity.FulReturn;
import com.sockbrand.modules.fulfill.service.FulfillService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/tenant/fulfill")
@RequiredArgsConstructor
public class FulfillController {

    private final FulfillService fulfillService;

    @GetMapping("/workbench")
    @RequiresRole({"TENANT_ADMIN", "OPS", "SERVICE", "FINANCE", "DIST_MGR", "WAREHOUSE", "PICKER", "PACKER"})
    public Result<Map<String, Object>> workbench() {
        return Result.ok(fulfillService.workbench());
    }

    @GetMapping("/pick/page")
    @RequiresRole({"TENANT_ADMIN", "OPS", "SERVICE", "FINANCE", "DIST_MGR", "WAREHOUSE", "PICKER", "PACKER"})
    public Result<PageResult<Map<String, Object>>> pickPage(@RequestParam Map<String, Object> params) {
        return Result.ok(fulfillService.pickTaskPage(params));
    }

    @GetMapping("/pick/{id}")
    @RequiresRole({"TENANT_ADMIN", "OPS", "SERVICE", "FINANCE", "DIST_MGR", "WAREHOUSE", "PICKER", "PACKER"})
    public Result<Map<String, Object>> pickTask(@PathVariable Long id) {
        return Result.ok(fulfillService.pickTask(id));
    }

    @PostMapping("/pick/{id}/start")
    @Audit(module = "发货作业", action = "开始拣货")
    @RequiresRole({"TENANT_ADMIN", "WAREHOUSE", "PICKER"})
    public Result<Void> start(@PathVariable Long id) {
        fulfillService.startPick(id);
        return Result.ok();
    }

    @PostMapping("/pick/{id}/scan")
    @Audit(module = "发货作业", action = "扫码核对")
    @RequiresRole({"TENANT_ADMIN", "WAREHOUSE", "PICKER"})
    public Result<Map<String, Object>> scan(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        return Result.ok(fulfillService.scan(id, String.valueOf(request.get("skuCode")),
                Integer.parseInt(String.valueOf(request.getOrDefault("qty", 1)))));
    }

    @PostMapping("/pick/{id}/shortage")
    @Audit(module = "发货作业", action = "缺货登记")
    @RequiresRole({"TENANT_ADMIN", "WAREHOUSE", "PICKER"})
    public Result<Void> shortage(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        fulfillService.shortage(id, Long.valueOf(String.valueOf(request.get("itemId"))),
                Integer.parseInt(String.valueOf(request.getOrDefault("diffQty", 0))),
                String.valueOf(request.getOrDefault("reason", "实物缺码")));
        return Result.ok();
    }

    @PostMapping("/pack/{orderId}")
    @Audit(module = "发货作业", action = "打包")
    @RequiresRole({"TENANT_ADMIN", "WAREHOUSE", "PACKER"})
    public Result<Map<String, Object>> pack(@PathVariable Long orderId, @RequestBody Map<String, Object> request) {
        BigDecimal weight = request.get("weight") == null ? null : new BigDecimal(String.valueOf(request.get("weight")));
        return Result.ok(fulfillService.pack(orderId, weight,
                String.valueOf(request.getOrDefault("expressCompany", "顺丰")),
                String.valueOf(request.getOrDefault("expressNo", ""))));
    }

    @PostMapping("/ship/{orderId}")
    @Audit(module = "发货作业", action = "发货")
    @RequiresRole({"TENANT_ADMIN", "WAREHOUSE", "PACKER"})
    public Result<Void> ship(@PathVariable Long orderId, @RequestBody Map<String, Object> request) {
        fulfillService.ship(orderId,
                String.valueOf(request.getOrDefault("expressCompany", "顺丰")),
                String.valueOf(request.getOrDefault("expressNo", "SF" + System.currentTimeMillis())));
        return Result.ok();
    }

    @GetMapping("/logistics/{orderId}")
    @RequiresRole({"TENANT_ADMIN", "OPS", "SERVICE", "FINANCE", "DIST_MGR", "WAREHOUSE", "PICKER", "PACKER"})
    public Result<Map<String, Object>> logistics(@PathVariable Long orderId) {
        return Result.ok(fulfillService.logistics(orderId));
    }

    @GetMapping("/return/page")
    @RequiresRole({"TENANT_ADMIN", "OPS", "SERVICE", "FINANCE", "DIST_MGR", "WAREHOUSE", "PICKER", "PACKER"})
    public Result<PageResult<Map<String, Object>>> returnPage(@RequestParam Map<String, Object> params) {
        return Result.ok(fulfillService.returnPage(params));
    }

    @PostMapping("/return/sign")
    @Audit(module = "退货入库", action = "签收退货")
    @RequiresRole({"TENANT_ADMIN", "WAREHOUSE", "SERVICE"})
    public Result<FulReturn> signReturn(@RequestBody Map<String, Object> request) {
        Long orderId = Long.valueOf(String.valueOf(request.get("orderId")));
        Long refundId = request.get("refundId") == null ? null : Long.valueOf(String.valueOf(request.get("refundId")));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) request.getOrDefault("items", List.of());
        return Result.ok(fulfillService.signReturn(orderId, refundId, items));
    }

    @PostMapping("/return/{id}/qc")
    @Audit(module = "退货入库", action = "质检分级")
    @RequiresRole({"TENANT_ADMIN", "WAREHOUSE"})
    public Result<Void> qc(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        fulfillService.qcReturn(id, String.valueOf(request.getOrDefault("qcResult", "RESELL")),
                String.valueOf(request.getOrDefault("remark", "")));
        return Result.ok();
    }
}
