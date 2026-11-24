package com.sockbrand.modules.mp.controller;

import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.api.Result;
import com.sockbrand.common.audit.Audit;
import com.sockbrand.common.security.RequiresRole;
import com.sockbrand.modules.mp.entity.*;
import com.sockbrand.modules.mp.service.MpService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/tenant/mp")
@RequiredArgsConstructor
@RequiresRole({"TENANT_ADMIN", "OPS"})
public class MpController {

    private final MpService mpService;

    @GetMapping("/account/list")
    public Result<List<Map<String, Object>>> accounts() {
        return Result.ok(mpService.accounts());
    }

    @PostMapping("/account/save")
    @Audit(module = "公众号", action = "保存账号")
    public Result<Map<String, Object>> saveAccount(@RequestBody Map<String, Object> request) {
        return Result.ok(mpService.saveAccount(request));
    }

    @DeleteMapping("/account/{id}")
    @Audit(module = "公众号", action = "删除账号")
    public Result<Void> deleteAccount(@PathVariable Long id) {
        mpService.deleteAccount(id);
        return Result.ok();
    }

    @PostMapping("/account/{id}/clear-quota")
    @Audit(module = "公众号", action = "清空接口配额")
    public Result<Void> clearQuota(@PathVariable Long id) {
        mpService.clearQuota(id);
        return Result.ok();
    }

    @PostMapping("/account/{id}/check")
    @Audit(module = "公众号", action = "接号检查")
    public Result<Map<String, Object>> check(@PathVariable Long id) {
        return Result.ok(mpService.checkAccount(id));
    }

    @GetMapping("/statistics")
    public Result<Map<String, Object>> statistics(@RequestParam(required = false) String appId,
                                                  @RequestParam(defaultValue = "7") int days) {
        return Result.ok(mpService.statistics(appId, days));
    }

    @GetMapping("/tag/list")
    public Result<List<MpTag>> tags(@RequestParam(required = false) String appId) {
        return Result.ok(mpService.tags(appId));
    }

    @PostMapping("/tag/save")
    @Audit(module = "公众号", action = "保存标签")
    public Result<MpTag> saveTag(@RequestBody Map<String, Object> request) {
        return Result.ok(mpService.saveTag(request));
    }

    @DeleteMapping("/tag/{id}")
    @Audit(module = "公众号", action = "删除标签")
    public Result<Void> deleteTag(@PathVariable Long id) {
        mpService.deleteTag(id);
        return Result.ok();
    }

    @PostMapping("/tag/sync")
    @Audit(module = "公众号", action = "同步标签")
    public Result<Map<String, Object>> syncTags(@RequestParam String appId) {
        return Result.ok(mpService.syncTags(appId));
    }

    @GetMapping("/user/page")
    public Result<PageResult<MpFan>> fans(@RequestParam Map<String, Object> params) {
        return Result.ok(mpService.fanPage(params));
    }

    @GetMapping("/user/{id}")
    public Result<MpFan> fan(@PathVariable Long id) {
        return Result.ok(mpService.fan(id));
    }

    @PostMapping("/user/sync")
    @Audit(module = "公众号", action = "同步粉丝")
    public Result<Map<String, Object>> syncFans(@RequestParam String appId) {
        return Result.ok(mpService.syncFans(appId));
    }

    @PostMapping("/user/{id}/tag")
    @Audit(module = "公众号", action = "粉丝打标签")
    public Result<Void> tagFan(@PathVariable Long id, @RequestParam Long tagId) {
        mpService.tagFan(id, tagId);
        return Result.ok();
    }

    @GetMapping("/message/page")
    public Result<PageResult<MpMessageLog>> messages(@RequestParam Map<String, Object> params) {
        return Result.ok(mpService.messagePage(params));
    }

    @GetMapping("/message/{id}")
    public Result<MpMessageLog> message(@PathVariable Long id) {
        return Result.ok(mpService.message(id));
    }

    @GetMapping("/template/list")
    public Result<List<MpTemplate>> templates(@RequestParam(required = false) String appId) {
        return Result.ok(mpService.templates(appId));
    }

    @PostMapping("/template/sync")
    @Audit(module = "公众号", action = "同步模版")
    public Result<Map<String, Object>> syncTemplates(@RequestParam(required = false) String appId) {
        return Result.ok(mpService.syncTemplates(appId));
    }

    @GetMapping("/menu/{appId}")
    public Result<Map<String, Object>> menu(@PathVariable String appId) {
        return Result.ok(mpService.menu(appId));
    }

    @PostMapping("/menu/save")
    @Audit(module = "公众号", action = "保存菜单")
    public Result<Void> saveMenu(@RequestBody Map<String, Object> request) {
        mpService.saveMenu(request);
        return Result.ok();
    }

    @PostMapping("/menu/{appId}/publish")
    @Audit(module = "公众号", action = "发布菜单")
    public Result<Map<String, Object>> publishMenu(@PathVariable String appId) {
        return Result.ok(mpService.publishMenu(appId));
    }

    @PostMapping("/menu/{appId}/clear")
    @Audit(module = "公众号", action = "清空菜单")
    public Result<Void> clearMenu(@PathVariable String appId) {
        mpService.clearMenu(appId);
        return Result.ok();
    }

    @GetMapping("/auto-reply/list")
    public Result<List<MpAutoReply>> autoReplies(@RequestParam(required = false) String appId) {
        return Result.ok(mpService.autoReplies(appId));
    }

    @PostMapping("/auto-reply/save")
    @Audit(module = "公众号", action = "保存自动回复")
    public Result<MpAutoReply> saveAutoReply(@RequestBody Map<String, Object> request) {
        return Result.ok(mpService.saveAutoReply(request));
    }

    @DeleteMapping("/auto-reply/{id}")
    @Audit(module = "公众号", action = "删除自动回复")
    public Result<Void> deleteAutoReply(@PathVariable Long id) {
        mpService.deleteAutoReply(id);
        return Result.ok();
    }

    @GetMapping("/material/list")
    public Result<List<MpMaterial>> materials(@RequestParam(required = false) String appId,
                                              @RequestParam(required = false) String materialType) {
        return Result.ok(mpService.materials(appId, materialType));
    }

    @PostMapping("/material/upload")
    @Audit(module = "公众号", action = "上传素材")
    public Result<MpMaterial> upload(@RequestParam("file") MultipartFile file,
                                     @RequestParam String appId,
                                     @RequestParam(defaultValue = "IMAGE") String materialType,
                                     @RequestParam(defaultValue = "false") boolean permanent,
                                     @RequestParam(required = false) String thumbUrl) {
        return Result.ok(mpService.uploadMaterial(appId, materialType, permanent, file, thumbUrl));
    }

    @DeleteMapping("/material/{id}")
    @Audit(module = "公众号", action = "删除素材")
    public Result<Void> deleteMaterial(@PathVariable Long id) {
        mpService.deleteMaterial(id);
        return Result.ok();
    }

    @GetMapping("/draft/list")
    public Result<List<MpDraft>> drafts(@RequestParam(required = false) String appId) {
        return Result.ok(mpService.drafts(appId));
    }

    @PostMapping("/draft/save")
    @Audit(module = "公众号", action = "保存草稿")
    public Result<MpDraft> saveDraft(@RequestBody Map<String, Object> request) {
        return Result.ok(mpService.saveDraft(request));
    }

    @PostMapping("/draft/{id}/publish")
    @Audit(module = "公众号", action = "发表图文")
    public Result<MpPublishRecord> publishDraft(@PathVariable Long id) {
        return Result.ok(mpService.publishDraft(id));
    }

    @GetMapping("/free-publish/page")
    public Result<PageResult<MpPublishRecord>> publishPage(@RequestParam Map<String, Object> params) {
        return Result.ok(mpService.publishPage(params));
    }

    @PostMapping("/free-publish/{id}/retry")
    @Audit(module = "公众号", action = "重试发表")
    public Result<Void> retry(@PathVariable Long id) {
        mpService.retryPublish(id);
        return Result.ok();
    }
}
