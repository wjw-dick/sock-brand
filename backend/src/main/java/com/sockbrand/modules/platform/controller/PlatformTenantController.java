package com.sockbrand.modules.platform.controller;

import com.sockbrand.common.api.Result;
import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.audit.Audit;
import com.sockbrand.common.security.RequiresRole;
import com.sockbrand.modules.platform.entity.PlatformPlan;
import com.sockbrand.modules.platform.service.PlatformAdminService;
import com.sockbrand.modules.platform.service.QuotaService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/platform/tenant")
@RequiredArgsConstructor
@RequiresRole("PLATFORM_OPS")
public class PlatformTenantController {

    private final PlatformAdminService adminService;
    private final QuotaService quotaService;

    @GetMapping("/page")
    public Result<PageResult<Map<String, Object>>> page(@RequestParam Map<String, Object> params) {
        return Result.ok(adminService.tenantPage(params));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(adminService.tenantDetail(id));
    }

    @PostMapping("/open")
    @Audit(module = "租户管理", action = "开通租户")
    public Result<Map<String, Object>> open(@RequestBody Map<String, Object> request) {
        return Result.ok(adminService.openTenant(request));
    }

    @PutMapping("/{id}")
    @Audit(module = "租户管理", action = "编辑租户")
    public Result<Map<String, Object>> update(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        return Result.ok(adminService.updateTenant(id, request));
    }

    @PostMapping("/{id}/{action}")
    @Audit(module = "租户管理", action = "租户生命周期")
    public Result<Void> action(@PathVariable Long id, @PathVariable String action,
                               @RequestParam(required = false) Integer months) {
        adminService.changeStatus(id, action, months);
        return Result.ok();
    }

    @GetMapping("/{id}/quota")
    public Result<Map<String, Object>> quota(@PathVariable Long id) {
        return Result.ok(quotaService.usage(id));
    }

    @GetMapping("/plan/list")
    public Result<List<PlatformPlan>> plans() {
        return Result.ok(adminService.plans());
    }
}
