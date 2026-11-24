package com.sockbrand.modules.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sockbrand.common.api.BizException;
import com.sockbrand.common.api.ErrorCode;
import com.sockbrand.common.context.TenantContext;
import com.sockbrand.modules.mp.entity.MpAccount;
import com.sockbrand.modules.mp.entity.MpMessageLog;
import com.sockbrand.modules.mp.mapper.MpAccountMapper;
import com.sockbrand.modules.mp.mapper.MpMessageLogMapper;
import com.sockbrand.modules.system.entity.SysMsgConfig;
import com.sockbrand.modules.system.entity.SysMsgTemplate;
import com.sockbrand.modules.system.entity.SysSsoConfig;
import com.sockbrand.modules.system.mapper.SysMsgConfigMapper;
import com.sockbrand.modules.system.mapper.SysMsgTemplateMapper;
import com.sockbrand.modules.system.mapper.SysSsoConfigMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class SystemConfigService {

    private final SysMsgConfigMapper msgConfigMapper;
    private final SysMsgTemplateMapper msgTemplateMapper;
    private final SysSsoConfigMapper ssoConfigMapper;
    private final MpAccountMapper mpAccountMapper;
    private final MpMessageLogMapper mpMessageLogMapper;
    private final ObjectMapper objectMapper;

    private static final Set<String> CHANNELS = Set.of(
            "MP_TEMPLATE", "MINI_SUBSCRIBE", "APP_PUSH", "INBOX",
            "SMS_ALIYUN", "SMS_TENCENT", "SMS_HUAWEI", "SMS_JD", "SMS_AWS", "SMS_LOCAL");

    private static final Set<String> SSO_PROTOCOLS = Set.of("CAS", "OAUTH2", "OIDC", "SAML2");

    public List<Map<String, Object>> msgConfigs() {
        List<SysMsgConfig> configs = msgConfigMapper.selectList(new LambdaQueryWrapper<SysMsgConfig>()
                .orderByAsc(SysMsgConfig::getId));
        List<Map<String, Object>> list = new ArrayList<>();
        for (SysMsgConfig c : configs) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("channel", c.getChannel());
            m.put("enabled", c.getEnabled());
            m.put("config", maskConfig(parse(c.getConfigJson())));
            list.add(m);
        }
        return list;
    }

    public void saveMsgConfig(String channel, Boolean enabled, Map<String, Object> config) {
        if (!CHANNELS.contains(channel)) {
            throw new BizException(ErrorCode.PARAM_ERROR, "不支持的通道");
        }
        if (Boolean.TRUE.equals(enabled) && channel.startsWith("SMS_")) {
            for (SysMsgConfig other : msgConfigMapper.selectList(new LambdaQueryWrapper<SysMsgConfig>()
                    .likeRight(SysMsgConfig::getChannel, "SMS_"))) {
                if (!other.getChannel().equals(channel) && other.getEnabled() != null && other.getEnabled() == 1) {
                    other.setEnabled(0);
                    msgConfigMapper.updateById(other);
                }
            }
        }
        SysMsgConfig cfg = msgConfigMapper.selectOne(new LambdaQueryWrapper<SysMsgConfig>()
                .eq(SysMsgConfig::getChannel, channel).last("limit 1"));
        Map<String, Object> old = cfg == null ? Map.of() : parse(cfg.getConfigJson());
        Map<String, Object> merged = new LinkedHashMap<>(config == null ? Map.of() : config);
        for (String key : List.of("accessKeyId", "accessKeySecret", "secretId", "secretKey", "password", "token")) {
            if (isBlank(merged.get(key)) && old.get(key) != null) {
                merged.put(key, old.get(key));
            }
        }
        if (Boolean.TRUE.equals(enabled) && channel.startsWith("SMS_") && !"SMS_LOCAL".equals(channel)) {
            if (isBlank(merged.get("accessKeyId")) && isBlank(merged.get("secretId"))) {
                throw new BizException(ErrorCode.PARAM_ERROR, "启用短信渠道需先填写账号密钥");
            }
        }
        if (cfg == null) {
            cfg = new SysMsgConfig();
            cfg.setChannel(channel);
            msgConfigMapper.insert(cfg);
        }
        cfg.setEnabled(Boolean.TRUE.equals(enabled) ? 1 : 0);
        cfg.setConfigJson(write(merged));
        msgConfigMapper.updateById(cfg);
    }

    public Map<String, Object> testMsgChannel(String channel, String target) {
        SysMsgConfig cfg = msgConfigMapper.selectOne(new LambdaQueryWrapper<SysMsgConfig>()
                .eq(SysMsgConfig::getChannel, channel).last("limit 1"));
        if (cfg == null || cfg.getEnabled() == null || cfg.getEnabled() == 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "渠道未启用，测试消息仅写日志");
        }
        log.info("测试消息发送 channel={} target={} config={}", channel, target, maskConfig(parse(cfg.getConfigJson())));
        MpAccount account = mpAccountMapper.selectOne(new LambdaQueryWrapper<MpAccount>()
                .eq(MpAccount::getAccountType, "MP").last("limit 1"));
        MpMessageLog logRow = new MpMessageLog();
        logRow.setAppId(account == null ? null : account.getAppId());
        logRow.setMsgType(channel);
        logRow.setDirection("OUT");
        logRow.setContent("测试消息 -> " + target);
        mpMessageLogMapper.insert(logRow);
        return Map.of("ok", true, "message", "测试消息已提交（演示环境写日志）");
    }

    public List<SysMsgTemplate> templates() {
        return msgTemplateMapper.selectList(new LambdaQueryWrapper<SysMsgTemplate>().orderByAsc(SysMsgTemplate::getId));
    }

    public SysMsgTemplate saveTemplate(Map<String, Object> req) {
        String mapping = req.get("fieldMapping") == null ? "" : String.valueOf(req.get("fieldMapping")).trim();
        validateMapping(mapping);
        Long id = req.get("id") == null ? null : Long.valueOf(String.valueOf(req.get("id")));
        SysMsgTemplate t = id == null ? new SysMsgTemplate() : msgTemplateMapper.selectById(id);
        if (t == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        t.setNode(str(req.get("node")));
        t.setChannel(str(req.get("channel")));
        t.setTemplateId(str(req.get("templateId")));
        t.setFieldMapping(mapping);
        t.setTitle(str(req.get("title")));
        t.setStatus(str(req.get("status")) == null ? "active" : str(req.get("status")));
        if (t.getId() == null) {
            msgTemplateMapper.insert(t);
        } else {
            msgTemplateMapper.updateById(t);
        }
        return t;
    }

    public void deleteTemplate(Long id) {
        msgTemplateMapper.deleteById(id);
    }

    private void validateMapping(String mapping) {
        if (mapping == null || mapping.isBlank()) {
            return;
        }
        String normalized = mapping.replace("，", ",");
        for (String segment : normalized.split(",")) {
            String s = segment.trim();
            if (s.isEmpty()) {
                continue;
            }
            if (!s.matches("^[A-Za-z_][A-Za-z0-9_]*\\s*=\\s*.+$")) {
                throw new BizException(ErrorCode.PARAM_ERROR,
                        "字段映射格式应为 thing1=xxx,time1=xxx,phrase2=xxx");
            }
        }
    }

    public Map<String, Object> ssoConfig() {
        SysSsoConfig config = ssoConfigMapper.selectOne(new LambdaQueryWrapper<SysSsoConfig>().last("limit 1"));
        if (config == null) {
            config = new SysSsoConfig();
            config.setEnabled(0);
            config.setProtocol("OIDC");
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("enabled", config.getEnabled());
        m.put("protocol", config.getProtocol());
        m.put("rootUrl", config.getRootUrl());
        m.put("serviceUrl", config.getServiceUrl());
        m.put("clientId", config.getClientId());
        m.put("clientSecret", config.getClientSecret() == null || config.getClientSecret().isEmpty() ? "" : "********");
        m.put("accountMapping", config.getAccountMapping());
        return m;
    }

    public Map<String, Object> saveSso(Map<String, Object> req) {
        String protocol = str(req.get("protocol"));
        if (protocol != null && !SSO_PROTOCOLS.contains(protocol)) {
            throw new BizException(ErrorCode.PARAM_ERROR, "SSO 协议仅支持 CAS / OAUTH2 / OIDC / SAML2");
        }
        String serviceUrl = str(req.get("serviceUrl"));
        if (serviceUrl != null && !serviceUrl.isBlank() && !serviceUrl.startsWith("https://")) {
            throw new BizException(ErrorCode.PARAM_ERROR, "Service 回调必须是 https 地址");
        }
        String rootUrl = str(req.get("rootUrl"));
        SysSsoConfig config = ssoConfigMapper.selectOne(new LambdaQueryWrapper<SysSsoConfig>().last("limit 1"));
        if (config == null) {
            config = new SysSsoConfig();
        }
        boolean enabled = Boolean.parseBoolean(String.valueOf(req.getOrDefault("enabled", false)));
        if (enabled) {
            if (isBlank(serviceUrl) || isBlank(rootUrl)) {
                throw new BizException(ErrorCode.PARAM_ERROR, "启用 SSO 需填写根地址与 Service 回调");
            }
            if (serviceUrl != null && rootUrl != null) {
                String host = host(rootUrl);
                String cbHost = host(serviceUrl);
                if (host != null && cbHost != null && !host.equalsIgnoreCase(cbHost)) {
                    throw new BizException(ErrorCode.PARAM_ERROR, "Service 回调域名必须与站点根地址一致");
                }
            }
        }
        config.setEnabled(enabled ? 1 : 0);
        config.setProtocol(protocol == null ? "OIDC" : protocol);
        config.setRootUrl(rootUrl);
        config.setServiceUrl(serviceUrl);
        config.setClientId(str(req.get("clientId")));
        String secret = str(req.get("clientSecret"));
        if (secret != null && !secret.isBlank() && !"********".equals(secret)) {
            config.setClientSecret(secret);
        }
        config.setAccountMapping(str(req.get("accountMapping")));
        if (config.getId() == null) {
            ssoConfigMapper.insert(config);
        } else {
            ssoConfigMapper.updateById(config);
        }
        return ssoConfig();
    }

    public Map<String, Object> testSso() {
        SysSsoConfig config = ssoConfigMapper.selectOne(new LambdaQueryWrapper<SysSsoConfig>().last("limit 1"));
        if (config == null || config.getEnabled() == null || config.getEnabled() == 0) {
            return Map.of("ok", false, "message", "SSO 未启用");
        }
        return Map.of("ok", true, "message", "配置格式校验通过（演示环境不做真实 IdP 跳转）",
                "protocol", config.getProtocol(), "serviceUrl", config.getServiceUrl());
    }

    private Map<String, Object> maskConfig(Map<String, Object> cfg) {
        Map<String, Object> out = new LinkedHashMap<>();
        cfg.forEach((k, v) -> {
            String key = k.toLowerCase();
            if (key.contains("secret") || key.contains("password") || key.contains("token") || key.contains("keyid")) {
                out.put(k, v == null || String.valueOf(v).isEmpty() ? "" : "********");
            } else {
                out.put(k, v);
            }
        });
        return out;
    }

    private Map<String, Object> parse(String json) {
        try {
            if (json == null || json.isBlank()) {
                return new LinkedHashMap<>();
            }
            return objectMapper.readValue(json, new TypeReference<LinkedHashMap<String, Object>>() {
            });
        } catch (Exception e) {
            return new LinkedHashMap<>();
        }
    }

    private String write(Map<String, Object> cfg) {
        try {
            return objectMapper.writeValueAsString(cfg);
        } catch (Exception e) {
            return "{}";
        }
    }

    private String host(String url) {
        try {
            return java.net.URI.create(url).getHost();
        } catch (Exception e) {
            return null;
        }
    }

    private boolean isBlank(Object v) {
        return v == null || String.valueOf(v).isBlank();
    }

    private String str(Object v) {
        return v == null ? null : String.valueOf(v);
    }
}
