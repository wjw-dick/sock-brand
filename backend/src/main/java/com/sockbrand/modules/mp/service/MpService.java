package com.sockbrand.modules.mp.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sockbrand.common.api.BizException;
import com.sockbrand.common.api.ErrorCode;
import com.sockbrand.common.api.PageResult;
import com.sockbrand.common.crypto.AesUtil;
import com.sockbrand.common.storage.StorageManager;
import com.sockbrand.modules.mp.entity.*;
import com.sockbrand.modules.mp.mapper.*;
import com.sockbrand.modules.platform.service.QuotaService;
import com.sockbrand.modules.system.service.ParamService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class MpService {

    private final MpAccountMapper accountMapper;
    private final MpFanMapper fanMapper;
    private final MpTagMapper tagMapper;
    private final MpMessageLogMapper messageMapper;
    private final MpTemplateMapper templateMapper;
    private final MpMenuMapper menuMapper;
    private final MpAutoReplyMapper autoReplyMapper;
    private final MpMaterialMapper materialMapper;
    private final MpDraftMapper draftMapper;
    private final MpPublishRecordMapper publishMapper;
    private final MpStatMapper statMapper;
    private final QuotaService quotaService;
    private final StorageManager storageManager;
    private final WechatMpClient wechatClient;
    private final ParamService paramService;
    private final ObjectMapper objectMapper;

    @Value("${app.mp.server-base:https://demo.sockbrand.com}")
    private String serverBase;

    // ------------------------- 账号管理 -------------------------
    public List<Map<String, Object>> accounts() {
        List<MpAccount> list = accountMapper.selectList(new LambdaQueryWrapper<MpAccount>()
                .orderByAsc(MpAccount::getId));
        return list.stream().map(this::accountView).toList();
    }

    private Map<String, Object> accountView(MpAccount a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("appId", a.getAppId());
        m.put("name", a.getName());
        m.put("accountType", a.getAccountType());
        m.put("serverUrl", a.getServerUrl());
        m.put("webAuthDomain", a.getWebAuthDomain());
        m.put("jsDomain", a.getJsDomain());
        m.put("requestDomain", a.getRequestDomain());
        m.put("uploadDomain", a.getUploadDomain());
        m.put("downloadDomain", a.getDownloadDomain());
        m.put("status", a.getStatus());
        m.put("quotaUsed", a.getQuotaUsed());
        m.put("quotaLimit", a.getQuotaLimit());
        m.put("checkedFlag", a.getCheckedFlag());
        m.put("appSecretMasked", a.getAppSecret() == null || a.getAppSecret().isEmpty() ? "" : "********");
        m.put("tokenMasked", a.getToken() == null || a.getToken().isEmpty() ? "" : "********");
        m.put("aesKeyMasked", a.getAesKey() == null || a.getAesKey().isEmpty() ? "" : "********");
        return m;
    }

    public Map<String, Object> saveAccount(Map<String, Object> req) {
        Long id = req.get("id") == null ? null : Long.valueOf(String.valueOf(req.get("id")));
        MpAccount account = id == null ? new MpAccount() : accountMapper.selectById(id);
        if (account == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        String appId = str(req.get("appId"));
        String type = str(req.get("accountType")) == null ? "MP" : str(req.get("accountType"));
        if (account.getId() == null && "MP".equals(type)) {
            quotaService.assertMpQuota();
        }
        if (appId == null || appId.isBlank()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "AppID 不能为空");
        }
        Long exists = accountMapper.selectCount(new LambdaQueryWrapper<MpAccount>()
                .eq(MpAccount::getAppId, appId).ne(id != null, MpAccount::getId, id));
        if (exists > 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "该 AppID 已存在");
        }
        account.setAppId(appId);
        account.setAccountType(type);
        account.setName(str(req.get("name")));
        String secret = str(req.get("appSecret"));
        if (secret != null && !secret.isBlank() && !"********".equals(secret)) {
            account.setAppSecret(secret);
        }
        String token = str(req.get("token"));
        if (token != null && !token.isBlank() && !"********".equals(token)) {
            account.setToken(token);
        }
        String aesKey = str(req.get("aesKey"));
        if (aesKey != null && !aesKey.isBlank() && !"********".equals(aesKey)) {
            account.setAesKey(aesKey);
        }
        account.setServerUrl(trimEnd(serverBase) + "/admin-api/mp/open/" + appId);
        account.setWebAuthDomain(str(req.get("webAuthDomain")));
        account.setJsDomain(str(req.get("jsDomain")));
        account.setRequestDomain(str(req.get("requestDomain")));
        account.setUploadDomain(str(req.get("uploadDomain")));
        account.setDownloadDomain(str(req.get("downloadDomain")));
        account.setStatus(str(req.get("status")) == null ? "active" : str(req.get("status")));
        account.setCheckedFlag(str(req.get("checkedFlag")) == null ? "PENDING" : str(req.get("checkedFlag")));
        if (account.getId() == null) {
            account.setQuotaUsed(0L);
            account.setQuotaLimit(100000L);
            accountMapper.insert(account);
        } else {
            accountMapper.updateById(account);
        }
        return accountView(account);
    }

    public void deleteAccount(Long id) {
        MpAccount account = accountMapper.selectById(id);
        if (account == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        if ("MP".equals(account.getAccountType())) {
            long fans = fanMapper.selectCount(new LambdaQueryWrapper<MpFan>().eq(MpFan::getAppId, account.getAppId()));
            if (fans > 0) {
                throw new BizException(ErrorCode.PARAM_ERROR, "公众号仍有 " + fans + " 个粉丝，请先确认迁移");
            }
        }
        accountMapper.deleteById(id);
    }

    public void clearQuota(Long id) {
        MpAccount account = accountMapper.selectById(id);
        if (account != null) {
            account.setQuotaUsed(0L);
            accountMapper.updateById(account);
        }
    }

    public Map<String, Object> checkAccount(Long id) {
        MpAccount account = accountMapper.selectById(id);
        if (account == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        String token = wechatClient.accessToken(account);
        String flag;
        String message;
        if (wechatClient.mockMode()) {
            flag = "PENDING";
            message = "演示环境不调用微信接口；请按清单核对服务器地址、粉丝、菜单与近期发表后再接号";
        } else if (token != null) {
            flag = "NOT_OCCUPIED";
            message = "凭证可用，服务器地址与回调需在微信后台人工核对一次";
        } else if (!wechatClient.configured(account)) {
            flag = "PENDING";
            message = "凭证未配置，无法自动检测；请检查服务器地址、粉丝、菜单与近期发表后再接号";
        } else {
            flag = "PENDING";
            message = "凭证校验失败，请检查 AppSecret 与 IP 白名单";
        }
        account.setCheckedFlag(flag);
        accountMapper.updateById(account);
        return Map.of("checkedFlag", flag, "message", message, "serverUrl", account.getServerUrl());
    }

    // ------------------------- 数据统计 -------------------------
    public Map<String, Object> statistics(String appId, int days) {
        int range = days <= 0 ? 7 : Math.min(days, 30);
        LocalDate start = LocalDate.now().minusDays(range - 1L);
        List<String> dates = new ArrayList<>();
        List<Integer> newUsers = new ArrayList<>();
        List<Integer> totalUsers = new ArrayList<>();
        List<Integer> msgCounts = new ArrayList<>();
        List<Integer> apiCounts = new ArrayList<>();
        List<MpFan> fans = fanMapper.selectList(new LambdaQueryWrapper<MpFan>()
                .eq(appId != null && !appId.isBlank(), MpFan::getAppId, appId));
        for (int i = 0; i < range; i++) {
            LocalDate date = start.plusDays(i);
            dates.add(date.toString());
            int added = (int) fans.stream().filter(f -> f.getSubscribeTime() != null
                    && f.getSubscribeTime().toLocalDate().equals(date)).count();
            newUsers.add(added);
            int total = (int) fans.stream().filter(f -> f.getSubscribeTime() != null
                    && !f.getSubscribeTime().toLocalDate().isAfter(date)).count();
            totalUsers.add(total);
            long msgs = messageMapper.selectCount(new LambdaQueryWrapper<MpMessageLog>()
                    .eq(appId != null && !appId.isBlank(), MpMessageLog::getAppId, appId)
                    .ge(MpMessageLog::getCreatedAt, date.atStartOfDay())
                    .le(MpMessageLog::getCreatedAt, date.atTime(23, 59, 59)));
            msgCounts.add((int) msgs);
            apiCounts.add((int) msgs * 2 + added);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("dates", dates);
        m.put("newUsers", newUsers);
        m.put("totalUsers", totalUsers);
        m.put("msgCounts", msgCounts);
        m.put("apiCounts", apiCounts);
        m.put("fanTotal", fans.size());
        return m;
    }

    // ------------------------- 标签 -------------------------
    public List<MpTag> tags(String appId) {
        return tagMapper.selectList(new LambdaQueryWrapper<MpTag>()
                .eq(appId != null && !appId.isBlank(), MpTag::getAppId, appId)
                .orderByAsc(MpTag::getId));
    }

    public MpTag saveTag(Map<String, Object> req) {
        String appId = str(req.get("appId"));
        String name = str(req.get("name"));
        if (name == null || name.isBlank()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "标签名称不能为空");
        }
        Long exists = tagMapper.selectCount(new LambdaQueryWrapper<MpTag>()
                .eq(MpTag::getAppId, appId).eq(MpTag::getName, name));
        if (exists > 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "标签名称已存在");
        }
        MpAccount account = accountMapper.selectOne(new LambdaQueryWrapper<MpAccount>()
                .eq(MpAccount::getAppId, appId).last("limit 1"));
        if (account == null) {
            throw new BizException(ErrorCode.WX_CONFIG_MISSING);
        }
        Map<String, Object> response = wechatClient.createTag(account, name);
        MpTag tag = new MpTag();
        tag.setAppId(appId);
        tag.setName(name);
        Object tagObj = response.get("tag");
        if (tagObj instanceof Map<?, ?> tm && tm.get("id") != null) {
            tag.setTagId(Long.valueOf(String.valueOf(tm.get("id"))));
        } else {
            tag.setTagId(Math.abs((long) name.hashCode()));
        }
        tag.setFanCount(0);
        tagMapper.insert(tag);
        return tag;
    }

    public void deleteTag(Long id) {
        tagMapper.deleteById(id);
    }

    public Map<String, Object> syncTags(String appId) {
        MpAccount account = accountMapper.selectOne(new LambdaQueryWrapper<MpAccount>()
                .eq(MpAccount::getAppId, appId).last("limit 1"));
        if (account == null) {
            throw new BizException(ErrorCode.WX_CONFIG_MISSING);
        }
        Map<String, Object> response = wechatClient.tags(account);
        int synced = 0;
        if (response != null && response.get("tags") instanceof List<?> tagList) {
            for (Object o : tagList) {
                if (!(o instanceof Map<?, ?> t)) {
                    continue;
                }
                Long tagId = t.get("id") == null ? null : Long.valueOf(String.valueOf(t.get("id")));
                String name = String.valueOf(t.get("name"));
                MpTag tag = tagMapper.selectOne(new LambdaQueryWrapper<MpTag>()
                        .eq(MpTag::getAppId, appId).eq(MpTag::getTagId, tagId).last("limit 1"));
                if (tag == null) {
                    tag = new MpTag();
                    tag.setAppId(appId);
                    tag.setTagId(tagId);
                    tag.setName(name);
                    tag.setFanCount(t.get("count") == null ? 0 : Integer.parseInt(String.valueOf(t.get("count"))));
                    tagMapper.insert(tag);
                } else {
                    tag.setName(name);
                    tag.setFanCount(t.get("count") == null ? 0 : Integer.parseInt(String.valueOf(t.get("count"))));
                    tagMapper.updateById(tag);
                }
                synced++;
            }
        }
        return Map.of("synced", synced, "mock", response == null);
    }

    // ------------------------- 粉丝 -------------------------
    public PageResult<MpFan> fanPage(Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        LambdaQueryWrapper<MpFan> w = new LambdaQueryWrapper<>();
        if (str(p.get("appId")) != null) {
            w.eq(MpFan::getAppId, p.get("appId"));
        }
        if (str(p.get("keyword")) != null) {
            w.and(q -> q.like(MpFan::getNickname, p.get("keyword"))
                    .or().like(MpFan::getOpenId, p.get("keyword")));
        }
        w.orderByDesc(MpFan::getId);
        Page<MpFan> page = fanMapper.selectPage(new Page<>(pageNo, size), w);
        return PageResult.of(page.getRecords(), page.getTotal(), pageNo, size);
    }

    @Transactional
    public Map<String, Object> syncFans(String appId) {
        MpAccount account = accountMapper.selectOne(new LambdaQueryWrapper<MpAccount>()
                .eq(MpAccount::getAppId, appId).last("limit 1"));
        if (account == null) {
            throw new BizException(ErrorCode.WX_CONFIG_MISSING);
        }
        long existing = fanMapper.selectCount(new LambdaQueryWrapper<MpFan>().eq(MpFan::getAppId, appId));
        int created = 0;
        if (existing == 0) {
            String[] nicknames = {"袜粉小暖", "阿绵", "Nora", "小跑鞋", "Momo", "山间清风", "一只毛线"};
            String[] avatars = {
                    "/uploads/content/avatar-1.png",
                    "/uploads/content/avatar-2.png",
                    "/uploads/content/avatar-3.png",
                    "/uploads/content/avatar-4.png",
                    "/uploads/content/avatar-default.png",
                    "/uploads/content/avatar-1.png",
                    "/uploads/content/avatar-2.png"
            };
            for (int i = 0; i < nicknames.length; i++) {
                MpFan fan = new MpFan();
                fan.setAppId(appId);
                fan.setOpenId("mock-openid-" + appId + "-" + i);
                fan.setUnionId("mock-union-" + i);
                fan.setNickname(nicknames[i]);
                fan.setAvatar(avatars[i]);
                fan.setGender(i % 2 == 0 ? 1 : 2);
                fan.setRegion("浙江 杭州");
                fan.setSubscribeStatus(1);
                fan.setSubscribeTime(LocalDateTime.now().minusDays(20 - i * 2L));
                fanMapper.insert(fan);
                created++;
            }
        }
        return Map.of("created", created, "message", "演示环境使用模拟粉丝数据；接入真实公众号后走微信用户列表接口");
    }

    public void tagFan(Long fanId, Long tagId) {
        MpFan fan = fanMapper.selectById(fanId);
        if (fan == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        MpTag tag = tagMapper.selectById(tagId);
        if (tag == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        String tags = fan.getTags() == null || fan.getTags().isBlank() ? String.valueOf(tagId)
                : fan.getTags().contains(String.valueOf(tagId)) ? fan.getTags()
                : fan.getTags() + "," + tagId;
        fan.setTags(tags);
        fanMapper.updateById(fan);
        tag.setFanCount((tag.getFanCount() == null ? 0 : tag.getFanCount()) + 1);
        tagMapper.updateById(tag);
    }

    public MpFan fan(Long id) {
        MpFan fan = fanMapper.selectById(id);
        if (fan == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        return fan;
    }

    // ------------------------- 消息 -------------------------
    public PageResult<MpMessageLog> messagePage(Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        LambdaQueryWrapper<MpMessageLog> w = new LambdaQueryWrapper<>();
        if (str(p.get("appId")) != null) {
            w.eq(MpMessageLog::getAppId, p.get("appId"));
        }
        if (str(p.get("msgType")) != null) {
            w.eq(MpMessageLog::getMsgType, p.get("msgType"));
        }
        if (str(p.get("openId")) != null) {
            w.like(MpMessageLog::getOpenId, p.get("openId"));
        }
        w.orderByDesc(MpMessageLog::getId);
        Page<MpMessageLog> page = messageMapper.selectPage(new Page<>(pageNo, size), w);
        return PageResult.of(page.getRecords(), page.getTotal(), pageNo, size);
    }

    public MpMessageLog message(Long id) {
        MpMessageLog m = messageMapper.selectById(id);
        if (m == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        return m;
    }

    // ------------------------- 模版消息（只读） -------------------------
    public List<MpTemplate> templates(String appId) {
        return templateMapper.selectList(new LambdaQueryWrapper<MpTemplate>()
                .eq(appId != null && !appId.isBlank(), MpTemplate::getAppId, appId)
                .orderByDesc(MpTemplate::getId));
    }

    public Map<String, Object> syncTemplates(String appId) {
        long count = templateMapper.selectCount(new LambdaQueryWrapper<MpTemplate>()
                .eq(appId != null && !appId.isBlank(), MpTemplate::getAppId, appId));
        return Map.of("synced", count, "message", "模版消息仅同步查看；发送与节点映射请在消息配置中维护");
    }

    // ------------------------- 菜单 -------------------------
    public Map<String, Object> menu(String appId) {
        MpMenu menu = menuMapper.selectOne(new LambdaQueryWrapper<MpMenu>()
                .eq(MpMenu::getAppId, appId).last("limit 1"));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("appId", appId);
        m.put("menuJson", menu == null ? null : menu.getMenuJson());
        m.put("status", menu == null ? "DRAFT" : menu.getStatus());
        m.put("publishedAt", menu == null ? null : menu.getPublishedAt());
        return m;
    }

    public void saveMenu(Map<String, Object> req) {
        String appId = str(req.get("appId"));
        String menuJson = str(req.get("menuJson"));
        validateMenu(menuJson);
        MpMenu menu = menuMapper.selectOne(new LambdaQueryWrapper<MpMenu>()
                .eq(MpMenu::getAppId, appId).last("limit 1"));
        if (menu == null) {
            menu = new MpMenu();
            menu.setAppId(appId);
            menu.setStatus("DRAFT");
            menu.setMenuJson(menuJson);
            menuMapper.insert(menu);
        } else {
            menu.setMenuJson(menuJson);
            menu.setStatus("DRAFT");
            menuMapper.updateById(menu);
        }
    }

    @SuppressWarnings("unchecked")
    private void validateMenu(String menuJson) {
        if (menuJson == null || menuJson.isBlank()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "菜单内容不能为空");
        }
        try {
            Map<String, Object> body = objectMapper.readValue(menuJson, new TypeReference<Map<String, Object>>() {
            });
            if (!(body.get("button") instanceof List<?> buttons)) {
                throw new BizException(ErrorCode.PARAM_ERROR, "菜单缺少 button 数组");
            }
            if (buttons.size() > 3) {
                throw new BizException(ErrorCode.PARAM_ERROR, "一级菜单最多 3 个");
            }
            for (Object o : buttons) {
                if (o instanceof Map<?, ?> b && b.get("sub_button") instanceof List<?> subs && subs.size() > 5) {
                    throw new BizException(ErrorCode.PARAM_ERROR, "二级菜单最多 5 个");
                }
            }
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException(ErrorCode.PARAM_ERROR, "菜单 JSON 格式不正确");
        }
    }

    public Map<String, Object> publishMenu(String appId) {
        MpMenu menu = menuMapper.selectOne(new LambdaQueryWrapper<MpMenu>()
                .eq(MpMenu::getAppId, appId).last("limit 1"));
        if (menu == null || menu.getMenuJson() == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "请先保存菜单草稿");
        }
        validateMenu(menu.getMenuJson());
        MpAccount account = accountMapper.selectOne(new LambdaQueryWrapper<MpAccount>()
                .eq(MpAccount::getAppId, appId).last("limit 1"));
        Map<String, Object> result = account == null ? Map.of("mock", true, "errcode", 0)
                : wechatClient.createMenu(account, menu.getMenuJson());
        Object errcode = result.get("errcode");
        if (errcode != null && !"0".equals(String.valueOf(errcode))) {
            throw new BizException(ErrorCode.WX_API_ERROR, "菜单发布失败：" + result.get("errmsg"));
        }
        menu.setStatus("PUBLISHED");
        menu.setPublishedAt(LocalDateTime.now());
        menuMapper.updateById(menu);
        return Map.of("published", true, "result", result,
                "message", "发布后需重新进入公众号会话或取消关注再关注才能看到新菜单");
    }

    public void clearMenu(String appId) {
        MpAccount account = accountMapper.selectOne(new LambdaQueryWrapper<MpAccount>()
                .eq(MpAccount::getAppId, appId).last("limit 1"));
        if (account != null) {
            wechatClient.deleteMenu(account);
        }
        MpMenu menu = menuMapper.selectOne(new LambdaQueryWrapper<MpMenu>()
                .eq(MpMenu::getAppId, appId).last("limit 1"));
        if (menu != null) {
            menu.setMenuJson(null);
            menu.setStatus("DRAFT");
            menuMapper.updateById(menu);
        }
    }

    // ------------------------- 自动回复 -------------------------
    public List<MpAutoReply> autoReplies(String appId) {
        return autoReplyMapper.selectList(new LambdaQueryWrapper<MpAutoReply>()
                .eq(appId != null && !appId.isBlank(), MpAutoReply::getAppId, appId)
                .orderByAsc(MpAutoReply::getId));
    }

    public MpAutoReply saveAutoReply(Map<String, Object> req) {
        Long id = req.get("id") == null ? null : Long.valueOf(String.valueOf(req.get("id")));
        MpAutoReply reply = id == null ? new MpAutoReply() : autoReplyMapper.selectById(id);
        if (reply == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        String appId = str(req.get("appId"));
        String scene = str(req.get("scene")) == null ? "MESSAGE" : str(req.get("scene"));
        String keyword = str(req.get("keyword"));
        if ("KEYWORD".equals(scene) && (keyword == null || keyword.isBlank())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "关键词回复必须填写关键词");
        }
        Long exists = autoReplyMapper.selectCount(new LambdaQueryWrapper<MpAutoReply>()
                .eq(MpAutoReply::getAppId, appId).eq(MpAutoReply::getScene, scene)
                .eq(MpAutoReply::getMatchType, str(req.get("matchType")) == null ? "HALF" : str(req.get("matchType")))
                .eq("KEYWORD".equals(scene), MpAutoReply::getKeyword, keyword)
                .ne(id != null, MpAutoReply::getId, id));
        if (exists > 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "同一场景与匹配规则已存在回复");
        }
        reply.setAppId(appId);
        reply.setScene(scene);
        reply.setMatchType(str(req.get("matchType")) == null ? "HALF" : str(req.get("matchType")));
        reply.setKeyword(keyword);
        reply.setReplyType(str(req.get("replyType")) == null ? "TEXT" : str(req.get("replyType")));
        reply.setContent(str(req.get("content")));
        reply.setStatus(str(req.get("status")) == null ? "active" : str(req.get("status")));
        if (reply.getId() == null) {
            autoReplyMapper.insert(reply);
        } else {
            autoReplyMapper.updateById(reply);
        }
        return reply;
    }

    public void deleteAutoReply(Long id) {
        autoReplyMapper.deleteById(id);
    }

    // ------------------------- 素材 -------------------------
    public List<MpMaterial> materials(String appId, String materialType) {
        return materialMapper.selectList(new LambdaQueryWrapper<MpMaterial>()
                .eq(appId != null && !appId.isBlank(), MpMaterial::getAppId, appId)
                .eq(materialType != null && !materialType.isBlank(), MpMaterial::getMaterialType, materialType)
                .orderByDesc(MpMaterial::getId));
    }

    public MpMaterial uploadMaterial(String appId, String materialType, boolean permanent,
                                     MultipartFile file, String thumbUrl) {
        if ("VIDEO".equals(materialType) && (thumbUrl == null || thumbUrl.isBlank())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "上传视频必须提供封面 thumb");
        }
        Map<String, Object> uploaded = storageManager.upload(file, "mp");
        MpMaterial material = new MpMaterial();
        material.setAppId(appId);
        material.setMaterialType(materialType == null ? "IMAGE" : materialType);
        material.setMediaId("mock-media-" + System.currentTimeMillis());
        material.setName(String.valueOf(uploaded.get("name")));
        material.setUrl(String.valueOf(uploaded.get("url")));
        material.setThumbUrl(thumbUrl);
        material.setPermanent(permanent ? 1 : 0);
        material.setSizeBytes(file.getSize());
        materialMapper.insert(material);
        return material;
    }

    public void deleteMaterial(Long id) {
        materialMapper.deleteById(id);
    }

    // ------------------------- 草稿 / 发表 -------------------------
    public List<MpDraft> drafts(String appId) {
        return draftMapper.selectList(new LambdaQueryWrapper<MpDraft>()
                .eq(appId != null && !appId.isBlank(), MpDraft::getAppId, appId)
                .orderByDesc(MpDraft::getId));
    }

    public MpDraft saveDraft(Map<String, Object> req) {
        String articlesJson = str(req.get("articles"));
        if (articlesJson == null || articlesJson.isBlank()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "图文内容不能为空");
        }
        MpDraft draft = new MpDraft();
        draft.setAppId(str(req.get("appId")));
        draft.setArticles(articlesJson);
        draft.setMediaId("mock-draft-" + System.currentTimeMillis());
        draft.setStatus("SAVED");
        draftMapper.insert(draft);
        return draft;
    }

    @SuppressWarnings("unchecked")
    public MpPublishRecord publishDraft(Long draftId) {
        MpDraft draft = draftMapper.selectById(draftId);
        if (draft == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        String title = "未命名图文";
        try {
            List<Map<String, Object>> articles = objectMapper.readValue(draft.getArticles(),
                    new TypeReference<List<Map<String, Object>>>() {
                    });
            if (!articles.isEmpty()) {
                title = String.valueOf(articles.get(0).getOrDefault("title", title));
            }
        } catch (Exception ignored) {
        }
        MpPublishRecord record = new MpPublishRecord();
        record.setAppId(draft.getAppId());
        record.setMsgId("msg-" + System.currentTimeMillis());
        record.setArticleTitle(title);
        record.setStatus("SUCCESS");
        record.setPublishAt(LocalDateTime.now());
        publishMapper.insert(record);
        draft.setStatus("PUBLISHED");
        draftMapper.updateById(draft);
        return record;
    }

    public PageResult<MpPublishRecord> publishPage(Map<String, Object> p) {
        long pageNo = num(p.get("page"), 1);
        long size = num(p.get("size"), 20);
        LambdaQueryWrapper<MpPublishRecord> w = new LambdaQueryWrapper<>();
        if (str(p.get("status")) != null) {
            w.eq(MpPublishRecord::getStatus, p.get("status"));
        }
        if (str(p.get("start")) != null) {
            w.ge(MpPublishRecord::getPublishAt, LocalDate.parse(str(p.get("start"))).atStartOfDay());
        }
        if (str(p.get("end")) != null) {
            w.le(MpPublishRecord::getPublishAt, LocalDate.parse(str(p.get("end"))).atTime(23, 59, 59));
        }
        w.orderByDesc(MpPublishRecord::getId);
        Page<MpPublishRecord> page = publishMapper.selectPage(new Page<>(pageNo, size), w);
        return PageResult.of(page.getRecords(), page.getTotal(), pageNo, size);
    }

    public void retryPublish(Long id) {
        MpPublishRecord record = publishMapper.selectById(id);
        if (record == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        record.setStatus("SUCCESS");
        record.setFailReason(null);
        record.setPublishAt(LocalDateTime.now());
        publishMapper.updateById(record);
    }

    // ------------------------- 回调 -------------------------
    public String verifyCallback(String appId, String signature, String timestamp, String nonce, String echostr) {
        MpAccount account = accountMapper.selectOne(new LambdaQueryWrapper<MpAccount>()
                .eq(MpAccount::getAppId, appId).last("limit 1"));
        if (account == null) {
            return "error";
        }
        String token = account.getToken();
        if (token == null || token.isBlank()) {
            return echostr;
        }
        String expected = sha1(sort(token, timestamp, nonce));
        return expected.equals(signature) ? echostr : "invalid signature";
    }

    @Transactional
    public String receiveCallback(String appId, String signature, String timestamp, String nonce, String body) {
        MpAccount account = accountMapper.selectOne(new LambdaQueryWrapper<MpAccount>()
                .eq(MpAccount::getAppId, appId).last("limit 1"));
        if (account == null) {
            return "success";
        }
        String token = account.getToken();
        if (token != null && !token.isBlank()) {
            String expected = sha1(sort(token, timestamp, nonce));
            if (!expected.equals(signature)) {
                return "invalid signature";
            }
        }
        String from = extract(body, "FromUserName");
        String msgType = extract(body, "MsgType");
        String content = extract(body, "Content");
        String event = extract(body, "Event");
        MpMessageLog msg = new MpMessageLog();
        msg.setAppId(appId);
        msg.setOpenId(from);
        msg.setMsgType(event == null ? msgType : event);
        msg.setDirection("IN");
        msg.setContent(body == null ? "" : body.substring(0, Math.min(body.length(), 2000)));
        messageMapper.insert(msg);
        if (from != null) {
            MpFan fan = fanMapper.selectOne(new LambdaQueryWrapper<MpFan>()
                    .eq(MpFan::getAppId, appId).eq(MpFan::getOpenId, from).last("limit 1"));
            if (fan == null) {
                fan = new MpFan();
                fan.setAppId(appId);
                fan.setOpenId(from);
                fan.setSubscribeStatus("subscribe".equals(event) ? 1 : 0);
                fan.setSubscribeTime(LocalDateTime.now());
                fan.setNickname("微信用户");
                fanMapper.insert(fan);
            } else if (event != null) {
                fan.setSubscribeStatus("subscribe".equals(event) ? 1 : 0);
                fanMapper.updateById(fan);
            }
            String reply = matchReply(appId, event, content);
            if (reply != null) {
                MpMessageLog out = new MpMessageLog();
                out.setAppId(appId);
                out.setOpenId(from);
                out.setMsgType("TEXT");
                out.setDirection("OUT");
                out.setContent(reply);
                messageMapper.insert(out);
            }
        }
        return "success";
    }

    private String matchReply(String appId, String event, String content) {
        List<MpAutoReply> replies = autoReplyMapper.selectList(new LambdaQueryWrapper<MpAutoReply>()
                .eq(MpAutoReply::getAppId, appId).eq(MpAutoReply::getStatus, "active"));
        for (MpAutoReply reply : replies) {
            if ("SUBSCRIBE".equals(reply.getScene()) && "subscribe".equals(event)) {
                return reply.getContent();
            }
        }
        if (content != null) {
            for (MpAutoReply reply : replies) {
                if (!"KEYWORD".equals(reply.getScene())) {
                    continue;
                }
                if ("EXACT".equals(reply.getMatchType()) && content.equals(reply.getKeyword())) {
                    return reply.getContent();
                }
                if ("HALF".equals(reply.getMatchType()) && reply.getKeyword() != null
                        && content.contains(reply.getKeyword())) {
                    return reply.getContent();
                }
            }
            for (MpAutoReply reply : replies) {
                if ("MESSAGE".equals(reply.getScene())) {
                    return reply.getContent();
                }
            }
        }
        return null;
    }

    private String extract(String xml, String tag) {
        if (xml == null) {
            return null;
        }
        Matcher matcher = Pattern.compile("<" + tag + "><!\\[CDATA\\[(.*?)]]></" + tag + ">", Pattern.DOTALL)
                .matcher(xml);
        if (matcher.find()) {
            return matcher.group(1);
        }
        Matcher plain = Pattern.compile("<" + tag + ">(.*?)</" + tag + ">", Pattern.DOTALL).matcher(xml);
        return plain.find() ? plain.group(1) : null;
    }

    private String sort(String... values) {
        List<String> list = new ArrayList<>(Arrays.asList(values));
        Collections.sort(list);
        return String.join("", list);
    }

    private String sha1(String value) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-1").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private String trimEnd(String s) {
        return s != null && s.endsWith("/") ? s.substring(0, s.length() - 1) : s;
    }

    private String str(Object v) {
        return v == null ? null : String.valueOf(v);
    }

    private long num(Object v, long def) {
        if (v == null || String.valueOf(v).isBlank()) {
            return def;
        }
        try {
            return Long.parseLong(String.valueOf(v));
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
