package com.sockbrand.modules.system.controller;

import com.sockbrand.common.api.Result;
import com.sockbrand.common.audit.Audit;
import com.sockbrand.common.security.RequiresRole;
import com.sockbrand.modules.system.entity.SysLanguage;
import com.sockbrand.modules.system.service.SystemAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/tenant/system/language")
@RequiredArgsConstructor
public class SysLanguageController {

    private final SystemAdminService adminService;

    @GetMapping("/list")
    public Result<List<SysLanguage>> list() {
        return Result.ok(adminService.languages());
    }

    @PostMapping("/save")
    @Audit(module = "多语言", action = "保存语言")
    @RequiresRole("TENANT_ADMIN")
    public Result<SysLanguage> save(@RequestBody Map<String, Object> request) {
        return Result.ok(adminService.saveLanguage(request));
    }

    @DeleteMapping("/{id}")
    @Audit(module = "多语言", action = "删除语言")
    @RequiresRole("TENANT_ADMIN")
    public Result<Void> delete(@PathVariable Long id) {
        adminService.deleteLanguage(id);
        return Result.ok();
    }
}
