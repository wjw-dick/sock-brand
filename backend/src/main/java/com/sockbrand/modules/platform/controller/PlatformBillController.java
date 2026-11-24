package com.sockbrand.modules.platform.controller;

import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.api.Result;
import com.sockbrand.common.audit.Audit;
import com.sockbrand.common.security.RequiresRole;
import com.sockbrand.modules.platform.service.PlatformOpsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/platform/bill")
@RequiredArgsConstructor
@RequiresRole({"PLATFORM_OPS", "PLATFORM_FINANCE"})
public class PlatformBillController {

    private final PlatformOpsService opsService;

    @GetMapping("/page")
    public Result<PageResult<Map<String, Object>>> page(@RequestParam Map<String, Object> params) {
        return Result.ok(opsService.billPage(params));
    }

    @PostMapping("/generate")
    @Audit(module = "账单与计费", action = "生成账单")
    public Result<Integer> generate(@RequestParam(required = false) String period) {
        return Result.ok(opsService.generateBills(period));
    }

    @PostMapping("/{id}/paid")
    @Audit(module = "账单与计费", action = "标记已付")
    public Result<Void> paid(@PathVariable Long id) {
        opsService.markPaid(id);
        return Result.ok();
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam Map<String, Object> params) {
        byte[] data = opsService.exportBills(params);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=platform-bills.xlsx")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(data);
    }
}
