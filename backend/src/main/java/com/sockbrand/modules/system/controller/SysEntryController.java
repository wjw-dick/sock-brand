package com.sockbrand.modules.system.controller;

import com.sockbrand.common.api.Result;
import com.sockbrand.common.audit.Audit;
import com.sockbrand.common.security.RequiresRole;
import com.sockbrand.modules.system.entity.SysEntry;
import com.sockbrand.modules.system.service.SystemAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/tenant/system/entry")
@RequiredArgsConstructor
@RequiresRole({"TENANT_ADMIN", "OPS"})
public class SysEntryController {

    private final SystemAdminService adminService;

    @GetMapping("/list")
    public Result<List<SysEntry>> list() {
        return Result.ok(adminService.entries());
    }

    @PostMapping("/save")
    @Audit(module = "多端入口", action = "保存入口")
    public Result<SysEntry> save(@RequestBody Map<String, Object> request) {
        return Result.ok(adminService.saveEntry(request));
    }

    @DeleteMapping("/{id}")
    @Audit(module = "多端入口", action = "删除入口")
    public Result<Void> delete(@PathVariable Long id) {
        adminService.deleteEntry(id);
        return Result.ok();
    }
}
