package com.sockbrand.modules.system.controller;

import com.sockbrand.common.api.Result;
import com.sockbrand.common.audit.Audit;
import com.sockbrand.common.security.RequiresRole;
import com.sockbrand.modules.system.entity.SysMsgTemplate;
import com.sockbrand.modules.system.service.SystemConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/tenant/system/message")
@RequiredArgsConstructor
@RequiresRole({"TENANT_ADMIN", "OPS"})
public class SysMsgController {

    private final SystemConfigService configService;

    @GetMapping("/configs")
    public Result<List<Map<String, Object>>> configs() {
        return Result.ok(configService.msgConfigs());
    }

    @PostMapping("/config")
    @Audit(module = "消息配置", action = "保存通道")
    public Result<Void> save(@RequestBody Map<String, Object> request) {
        String channel = String.valueOf(request.get("channel"));
        boolean enabled = Boolean.parseBoolean(String.valueOf(request.getOrDefault("enabled", false)));
        @SuppressWarnings("unchecked")
        Map<String, Object> config = (Map<String, Object>) request.getOrDefault("config", Map.of());
        configService.saveMsgConfig(channel, enabled, config);
        return Result.ok();
    }

    @PostMapping("/test")
    public Result<Map<String, Object>> test(@RequestBody Map<String, Object> request) {
        return Result.ok(configService.testMsgChannel(String.valueOf(request.get("channel")),
                String.valueOf(request.getOrDefault("target", "demo-user"))));
    }

    @GetMapping("/templates")
    public Result<List<SysMsgTemplate>> templates() {
        return Result.ok(configService.templates());
    }

    @PostMapping("/template/save")
    @Audit(module = "消息配置", action = "保存模板")
    public Result<SysMsgTemplate> saveTemplate(@RequestBody Map<String, Object> request) {
        return Result.ok(configService.saveTemplate(request));
    }

    @DeleteMapping("/template/{id}")
    @Audit(module = "消息配置", action = "删除模板")
    public Result<Void> deleteTemplate(@PathVariable Long id) {
        configService.deleteTemplate(id);
        return Result.ok();
    }
}
