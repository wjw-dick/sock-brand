package com.sockbrand.modules.platform.controller;

import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.api.Result;
import com.sockbrand.common.audit.Audit;
import com.sockbrand.common.security.RequiresRole;
import com.sockbrand.modules.platform.entity.PlatformAnnouncement;
import com.sockbrand.modules.platform.service.PlatformOpsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/platform/announcement")
@RequiredArgsConstructor
@RequiresRole("PLATFORM_OPS")
public class PlatformAnnouncementController {

    private final PlatformOpsService opsService;

    @GetMapping("/page")
    public Result<PageResult<PlatformAnnouncement>> page(@RequestParam Map<String, Object> params) {
        return Result.ok(opsService.announcementPage(params));
    }

    @PostMapping("/save")
    @Audit(module = "平台公告", action = "保存公告")
    public Result<PlatformAnnouncement> save(@RequestBody Map<String, Object> request) {
        return Result.ok(opsService.saveAnnouncement(request));
    }

    @DeleteMapping("/{id}")
    @Audit(module = "平台公告", action = "删除公告")
    public Result<Void> delete(@PathVariable Long id) {
        opsService.deleteAnnouncement(id);
        return Result.ok();
    }

    @GetMapping("/{id}/read-stats")
    public Result<Map<String, Object>> readStats(@PathVariable Long id) {
        return Result.ok(opsService.announcementReadStats(id));
    }
}
