package com.sockbrand.modules.report.controller;

import com.sockbrand.common.api.Result;
import com.sockbrand.common.security.RequiresRole;
import com.sockbrand.modules.report.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/tenant/report")
@RequiredArgsConstructor
@RequiresRole({"TENANT_ADMIN", "OPS", "FINANCE", "DIST_MGR"})
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/dashboard")
    public Result<Map<String, Object>> dashboard() {
        return Result.ok(reportService.dashboard());
    }

    @GetMapping("/sales")
    public Result<Map<String, Object>> sales(@RequestParam Map<String, Object> params) {
        return Result.ok(reportService.sales(params));
    }

    @GetMapping("/inventory")
    public Result<Map<String, Object>> inventory(@RequestParam Map<String, Object> params) {
        return Result.ok(reportService.inventory(params));
    }

    @GetMapping("/channel")
    public Result<Map<String, Object>> channel() {
        return Result.ok(reportService.channel());
    }

    @GetMapping("/supply")
    public Result<Map<String, Object>> supply() {
        return Result.ok(reportService.supply());
    }

    @GetMapping("/{type}/export")
    public ResponseEntity<byte[]> export(@PathVariable String type,
                                         @RequestParam Map<String, Object> params) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + type + "-report.xlsx")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(reportService.export(type, params));
    }
}
