package com.sockbrand.modules.system.controller;

import com.sockbrand.common.api.Result;
import com.sockbrand.modules.system.service.SystemAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/tenant/system/announcement")
@RequiredArgsConstructor
public class TenantAnnouncementController {

    private final SystemAdminService adminService;

    @GetMapping("/list")
    public Result<List<Map<String, Object>>> list() {
        return Result.ok(adminService.tenantAnnouncements());
    }

    @PostMapping("/{id}/read")
    public Result<Void> read(@PathVariable Long id) {
        adminService.readAnnouncement(id);
        return Result.ok();
    }
}
