package com.sockbrand.modules.system.controller;

import com.sockbrand.common.api.Result;
import com.sockbrand.common.audit.Audit;
import com.sockbrand.common.security.RequiresRole;
import com.sockbrand.modules.system.entity.SysMenu;
import com.sockbrand.modules.system.service.SystemAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/tenant/system/menu")
@RequiredArgsConstructor
public class SysMenuController {

    private final SystemAdminService adminService;

    @GetMapping("/tree")
    public Result<List<Map<String, Object>>> tree(@RequestParam(defaultValue = "PC_ADMIN") String endType) {
        return Result.ok(adminService.menuTree(endType));
    }

    @GetMapping("/end-types")
    public Result<List<String>> endTypes() {
        return Result.ok(adminService.endTypes());
    }

    @PostMapping("/save")
    @Audit(module = "菜单可视化", action = "保存菜单")
    @RequiresRole({"TENANT_ADMIN", "OPS"})
    public Result<SysMenu> save(@RequestBody Map<String, Object> request) {
        return Result.ok(adminService.saveMenu(request));
    }

    @PostMapping("/save-tree")
    @Audit(module = "菜单可视化", action = "整树保存")
    @RequiresRole({"TENANT_ADMIN", "OPS"})
    public Result<Void> saveTree(@RequestBody Map<String, Object> request) {
        adminService.saveMenuTree(request);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @Audit(module = "菜单可视化", action = "删除菜单")
    @RequiresRole("TENANT_ADMIN")
    public Result<Void> delete(@PathVariable Long id) {
        adminService.deleteMenu(id);
        return Result.ok();
    }
}
