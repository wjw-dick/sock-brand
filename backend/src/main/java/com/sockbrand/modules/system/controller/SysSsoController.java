package com.sockbrand.modules.system.controller;

import com.sockbrand.common.api.Result;
import com.sockbrand.common.audit.Audit;
import com.sockbrand.common.security.RequiresRole;
import com.sockbrand.modules.system.service.SystemConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/tenant/system/sso")
@RequiredArgsConstructor
@RequiresRole("TENANT_ADMIN")
public class SysSsoController {

    private final SystemConfigService configService;

    @GetMapping("/config")
    public Result<Map<String, Object>> config() {
        return Result.ok(configService.ssoConfig());
    }

    @PostMapping("/save")
    @Audit(module = "SSO 配置", action = "保存 SSO")
    public Result<Map<String, Object>> save(@RequestBody Map<String, Object> request) {
        return Result.ok(configService.saveSso(request));
    }

    @PostMapping("/test")
    public Result<Map<String, Object>> test() {
        return Result.ok(configService.testSso());
    }
}
