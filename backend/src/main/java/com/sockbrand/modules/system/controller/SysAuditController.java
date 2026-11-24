package com.sockbrand.modules.system.controller;

import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.api.Result;
import com.sockbrand.common.security.RequiresRole;
import com.sockbrand.modules.system.entity.SysAuditLog;
import com.sockbrand.modules.system.service.SystemAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/tenant/system/audit")
@RequiredArgsConstructor
@RequiresRole({"TENANT_ADMIN", "OPS", "FINANCE"})
public class SysAuditController {

    private final SystemAdminService adminService;

    @GetMapping("/page")
    public Result<PageResult<SysAuditLog>> page(@RequestParam Map<String, Object> params) {
        return Result.ok(adminService.auditPage(params));
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam Map<String, Object> params) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=audit-logs.xlsx")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(adminService.exportAudit(params));
    }
}
