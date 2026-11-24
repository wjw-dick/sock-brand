package com.sockbrand.modules.platform.controller;

import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.api.Result;
import com.sockbrand.common.audit.Audit;
import com.sockbrand.common.security.RequiresRole;
import com.sockbrand.modules.platform.service.PlatformOpsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/platform/user")
@RequiredArgsConstructor
@RequiresRole("PLATFORM_OPS")
public class PlatformUserController {

    private final PlatformOpsService opsService;

    @GetMapping("/page")
    public Result<PageResult<Map<String, Object>>> page(@RequestParam Map<String, Object> params) {
        return Result.ok(opsService.platformUserPage(params));
    }

    @PostMapping("/save")
    @Audit(module = "平台账号", action = "保存平台账号")
    public Result<Void> save(@RequestBody Map<String, Object> request) {
        opsService.savePlatformUser(request);
        return Result.ok();
    }

    @PostMapping("/{id}/reset-password")
    @Audit(module = "平台账号", action = "重置密码")
    public Result<Void> reset(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        opsService.resetPlatformUserPassword(id, body == null ? null : String.valueOf(body.get("password")));
        return Result.ok();
    }
}
