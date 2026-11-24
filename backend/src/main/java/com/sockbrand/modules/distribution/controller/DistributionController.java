package com.sockbrand.modules.distribution.controller;

import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.api.Result;
import com.sockbrand.common.audit.Audit;
import com.sockbrand.common.security.RequiresRole;
import com.sockbrand.modules.distribution.entity.DistCommissionRule;
import com.sockbrand.modules.distribution.entity.DistLevel;
import com.sockbrand.modules.distribution.entity.DistMaterial;
import com.sockbrand.modules.distribution.entity.DistWithdraw;
import com.sockbrand.modules.distribution.service.DistributionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/tenant/distribution")
@RequiredArgsConstructor
@RequiresRole({"TENANT_ADMIN", "DIST_MGR"})
public class DistributionController {

    private final DistributionService distributionService;

    @GetMapping("/level/list")
    public Result<List<DistLevel>> levels() {
        return Result.ok(distributionService.levels());
    }

    @PostMapping("/level/save")
    @Audit(module = "分销渠道", action = "保存等级")
    public Result<DistLevel> saveLevel(@RequestBody Map<String, Object> request) {
        return Result.ok(distributionService.saveLevel(request));
    }

    @GetMapping("/distributor/page")
    public Result<PageResult<Map<String, Object>>> distributorPage(@RequestParam Map<String, Object> params) {
        return Result.ok(distributionService.distributorPage(params));
    }

    @PostMapping("/distributor/save")
    @Audit(module = "分销渠道", action = "保存分销商")
    public Result<Map<String, Object>> saveDistributor(@RequestBody Map<String, Object> request) {
        return Result.ok(distributionService.saveDistributor(request));
    }

    @GetMapping("/rule/list")
    public Result<List<DistCommissionRule>> rules() {
        return Result.ok(distributionService.rules());
    }

    @PostMapping("/rule/save")
    @Audit(module = "分销渠道", action = "保存佣金规则")
    public Result<DistCommissionRule> saveRule(@RequestBody Map<String, Object> request) {
        return Result.ok(distributionService.saveRule(request));
    }

    @DeleteMapping("/rule/{id}")
    @Audit(module = "分销渠道", action = "删除佣金规则")
    public Result<Void> deleteRule(@PathVariable Long id) {
        distributionService.deleteRule(id);
        return Result.ok();
    }

    @GetMapping("/commission/page")
    public Result<PageResult<Map<String, Object>>> commissionPage(@RequestParam Map<String, Object> params) {
        return Result.ok(distributionService.commissionPage(null, params));
    }

    @GetMapping("/commission/summary")
    public Result<Map<String, Object>> commissionSummary(@RequestParam(required = false) Long distributorId) {
        return Result.ok(distributionService.commissionSummary(distributorId));
    }

    @PostMapping("/settlement/generate")
    @Audit(module = "分销渠道", action = "生成结算单")
    public Result<Integer> generateSettlement(@RequestParam(required = false) String period) {
        return Result.ok(distributionService.generateSettlements(period));
    }

    @GetMapping("/settlement/page")
    public Result<PageResult<Map<String, Object>>> settlementPage(@RequestParam Map<String, Object> params) {
        return Result.ok(distributionService.settlementPage(null, params));
    }

    @PostMapping("/settlement/{id}/confirm")
    @Audit(module = "分销渠道", action = "确认对账单")
    public Result<Void> confirmSettlement(@PathVariable Long id) {
        distributionService.confirmSettlement(id);
        return Result.ok();
    }

    @PostMapping("/settlement/{id}/paid")
    @Audit(module = "分销渠道", action = "结算打款")
    public Result<Void> paySettlement(@PathVariable Long id) {
        distributionService.paySettlement(id);
        return Result.ok();
    }

    @GetMapping("/withdraw/list")
    public Result<List<DistWithdraw>> withdraws() {
        return Result.ok(distributionService.withdraws(null));
    }

    @GetMapping("/material/list")
    public Result<List<DistMaterial>> materials() {
        return Result.ok(distributionService.materials());
    }

    @PostMapping("/material/save")
    @Audit(module = "分销渠道", action = "保存素材")
    public Result<DistMaterial> saveMaterial(@RequestBody Map<String, Object> request) {
        return Result.ok(distributionService.saveMaterial(request));
    }

    @DeleteMapping("/material/{id}")
    @Audit(module = "分销渠道", action = "删除素材")
    public Result<Void> deleteMaterial(@PathVariable Long id) {
        distributionService.deleteMaterial(id);
        return Result.ok();
    }
}
