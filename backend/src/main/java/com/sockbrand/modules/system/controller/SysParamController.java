package com.sockbrand.modules.system.controller;

import com.sockbrand.common.api.Result;
import com.sockbrand.common.audit.Audit;
import com.sockbrand.common.security.RequiresRole;
import com.sockbrand.modules.system.entity.SysParam;
import com.sockbrand.modules.system.service.SystemAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/tenant/system/param")
@RequiredArgsConstructor
public class SysParamController {

    private final SystemAdminService adminService;

    @GetMapping("/list")
    public Result<List<SysParam>> list() {
        return Result.ok(adminService.params());
    }

    @PostMapping("/save")
    @Audit(module = "系统参数", action = "保存参数")
    @RequiresRole({"TENANT_ADMIN", "OPS"})
    public Result<Void> save(@RequestBody Map<String, String> values) {
        adminService.saveParams(values);
        return Result.ok();
    }
}
