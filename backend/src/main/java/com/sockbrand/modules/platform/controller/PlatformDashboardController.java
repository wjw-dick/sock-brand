package com.sockbrand.modules.platform.controller;

import com.sockbrand.common.api.Result;
import com.sockbrand.common.security.RequiresRole;
import com.sockbrand.modules.platform.service.PlatformAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/platform/dashboard")
@RequiredArgsConstructor
@RequiresRole({"PLATFORM_OPS", "PLATFORM_FINANCE"})
public class PlatformDashboardController {

    private final PlatformAdminService adminService;

    @GetMapping
    public Result<Map<String, Object>> dashboard() {
        return Result.ok(adminService.dashboard());
    }
}
