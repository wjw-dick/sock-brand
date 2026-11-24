package com.sockbrand.modules.system.controller;

import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.api.Result;
import com.sockbrand.common.audit.Audit;
import com.sockbrand.common.security.RequiresRole;
import com.sockbrand.modules.system.entity.SysRole;
import com.sockbrand.modules.system.service.SystemAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/tenant/system/user")
@RequiredArgsConstructor
@RequiresRole({"TENANT_ADMIN", "OPS"})
public class SysUserController {

    private final SystemAdminService adminService;

    @GetMapping("/page")
    public Result<PageResult<Map<String, Object>>> page(@RequestParam Map<String, Object> params) {
        return Result.ok(adminService.userPage(params));
    }

    @PostMapping("/save")
    @Audit(module = "用户与角色", action = "保存用户")
    public Result<Map<String, Object>> save(@RequestBody Map<String, Object> request) {
        return Result.ok(adminService.saveUser(request));
    }

    @PostMapping("/{id}/reset-password")
    @Audit(module = "用户与角色", action = "重置密码")
    public Result<Void> reset(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        adminService.resetPassword(id, body == null ? null : String.valueOf(body.get("password")));
        return Result.ok();
    }

    @PostMapping("/{id}/status")
    @Audit(module = "用户与角色", action = "启停用户")
    public Result<Void> status(@PathVariable Long id, @RequestParam String status) {
        adminService.toggleUserStatus(id, status);
        return Result.ok();
    }

    @GetMapping("/role/list")
    public Result<List<Map<String, Object>>> roles() {
        return Result.ok(adminService.roles());
    }

    @PostMapping("/role/save")
    @Audit(module = "用户与角色", action = "保存角色")
    public Result<SysRole> saveRole(@RequestBody Map<String, Object> request) {
        return Result.ok(adminService.saveRole(request));
    }

    @DeleteMapping("/role/{id}")
    @Audit(module = "用户与角色", action = "删除角色")
    public Result<Void> deleteRole(@PathVariable Long id) {
        adminService.deleteRole(id);
        return Result.ok();
    }
}
