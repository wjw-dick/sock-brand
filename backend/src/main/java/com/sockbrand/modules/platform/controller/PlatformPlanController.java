package com.sockbrand.modules.platform.controller;

import com.sockbrand.common.api.Result;
import com.sockbrand.common.audit.Audit;
import com.sockbrand.common.security.RequiresRole;
import com.sockbrand.modules.platform.entity.PlatformPlan;
import com.sockbrand.modules.platform.service.PlatformAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/platform/plan")
@RequiredArgsConstructor
@RequiresRole("PLATFORM_OPS")
public class PlatformPlanController {

    private final PlatformAdminService adminService;

    @GetMapping("/list")
    public Result<List<PlatformPlan>> list() {
        return Result.ok(adminService.plans());
    }

    @PostMapping("/save")
    @Audit(module = "套餐与配额", action = "保存套餐")
    public Result<PlatformPlan> save(@RequestBody Map<String, Object> request) {
        return Result.ok(adminService.savePlan(request));
    }

    @DeleteMapping("/{id}")
    @Audit(module = "套餐与配额", action = "删除套餐")
    public Result<Void> delete(@PathVariable Long id) {
        adminService.deletePlan(id);
        return Result.ok();
    }
}
