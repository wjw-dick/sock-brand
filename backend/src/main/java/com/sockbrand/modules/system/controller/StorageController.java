package com.sockbrand.modules.system.controller;

import com.sockbrand.common.api.Result;
import com.sockbrand.common.audit.Audit;
import com.sockbrand.common.storage.StorageManager;
import com.sockbrand.common.security.RequiresRole;
import com.sockbrand.modules.system.entity.SysStorageFile;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/tenant/system/storage")
@RequiredArgsConstructor
public class StorageController {

    private final StorageManager storageManager;

    @GetMapping("/config")
    public Result<Map<String, Object>> config() {
        return Result.ok(storageManager.maskedConfig());
    }

    @PostMapping("/test")
    public Result<Map<String, Object>> test(@RequestBody Map<String, Object> request) {
        String driver = String.valueOf(request.get("driver"));
        @SuppressWarnings("unchecked")
        Map<String, Object> cfg = (Map<String, Object>) request.getOrDefault("config", Map.of());
        return Result.ok(storageManager.test(driver, cfg));
    }

    @PostMapping("/save")
    @Audit(module = "对象存储", action = "保存配置")
    @RequiresRole("TENANT_ADMIN")
    public Result<Void> save(@RequestBody Map<String, Object> request) {
        String driver = String.valueOf(request.get("driver"));
        @SuppressWarnings("unchecked")
        Map<String, Object> cfg = (Map<String, Object>) request.getOrDefault("config", Map.of());
        storageManager.saveConfig(driver, cfg);
        return Result.ok();
    }

    @PostMapping("/upload")
    public Result<Map<String, Object>> upload(@RequestParam("file") MultipartFile file,
                                              @RequestParam(required = false, defaultValue = "common") String bizType) {
        return Result.ok(storageManager.upload(file, bizType));
    }

    @GetMapping("/files")
    public Result<List<SysStorageFile>> files(@RequestParam(defaultValue = "50") int limit) {
        return Result.ok(storageManager.files(limit));
    }

    @DeleteMapping("/file")
    @Audit(module = "对象存储", action = "删除文件")
    public Result<Void> delete(@RequestParam String path) {
        storageManager.delete(path);
        return Result.ok();
    }
}
