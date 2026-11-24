package com.sockbrand.modules.platform.controller;

import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.api.Result;
import com.sockbrand.common.security.RequiresRole;
import com.sockbrand.modules.platform.entity.PlatformAudit;
import com.sockbrand.modules.platform.service.PlatformOpsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/platform/audit")
@RequiredArgsConstructor
@RequiresRole({"PLATFORM_OPS", "PLATFORM_FINANCE"})
public class PlatformAuditController {

    private final PlatformOpsService opsService;

    @GetMapping("/page")
    public Result<PageResult<PlatformAudit>> page(@RequestParam Map<String, Object> params) {
        return Result.ok(opsService.auditPage(params));
    }
}
