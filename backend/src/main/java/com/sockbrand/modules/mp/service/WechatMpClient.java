package com.sockbrand.modules.mp.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sockbrand.common.cache.CacheService;
import com.sockbrand.modules.mp.entity.MpAccount;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class WechatMpClient {

    private final CacheService cacheService;
    private final ObjectMapper objectMapper;

    @Value("${app.mp.mock:true}")
    private boolean mock;

    private final RestClient restClient = RestClient.builder().baseUrl("https://api.weixin.qq.com").build();

    public boolean mockMode() {
        return mock;
    }

    public boolean configured(MpAccount account) {
        return !mock && account != null && account.getAppId() != null && account.getAppSecret() != null
                && !account.getAppSecret().isBlank() && !"未配置".equals(account.getAppSecret());
    }

    public String accessToken(MpAccount account) {
        if (!configured(account)) {
            return null;
        }
        String cacheKey = "mp:token:" + account.getAppId();
        String cached = cacheService.get(cacheKey);
        if (cached != null) {
            return cached;
        }
        try {
            Map<?, ?> response = restClient.get()
                    .uri("/cgi-bin/token?grant_type=client_credential&appid={appid}&secret={secret}",
                            account.getAppId(), account.getAppSecret())
                    .retrieve().body(Map.class);
            if (response == null || response.get("access_token") == null) {
                log.warn("获取微信 access_token 失败 appId={} resp={}", account.getAppId(), response);
                return null;
            }
            String token = String.valueOf(response.get("access_token"));
            Number expires = (Number) response.get("expires_in");
            cacheService.set(cacheKey, token, expires == null ? 7000 : expires.longValue() - 120);
            return token;
        } catch (Exception e) {
            log.warn("微信 access_token 请求异常: {}", e.getMessage());
            return null;
        }
    }

    public Map<String, Object> createMenu(MpAccount account, String menuJson) {
        String token = accessToken(account);
        if (token == null) {
            return Map.of("mock", true, "errcode", 0);
        }
        try {
            Map<?, ?> body = objectMapper.readValue(menuJson, Map.class);
            Map<?, ?> response = restClient.post()
                    .uri("/cgi-bin/menu/create?access_token={token}", token)
                    .body(body).retrieve().body(Map.class);
            return response == null ? Map.of("errcode", -1) : toMap(response);
        } catch (Exception e) {
            return Map.of("errcode", -1, "errmsg", e.getMessage());
        }
    }

    public Map<String, Object> deleteMenu(MpAccount account) {
        String token = accessToken(account);
        if (token == null) {
            return Map.of("mock", true, "errcode", 0);
        }
        try {
            Map<?, ?> response = restClient.get()
                    .uri("/cgi-bin/menu/delete?access_token={token}", token)
                    .retrieve().body(Map.class);
            return response == null ? Map.of("errcode", -1) : toMap(response);
        } catch (Exception e) {
            return Map.of("errcode", -1, "errmsg", e.getMessage());
        }
    }

    public Map<String, Object> tags(MpAccount account) {
        String token = accessToken(account);
        if (token == null) {
            return null;
        }
        try {
            Map<?, ?> response = restClient.get()
                    .uri("/cgi-bin/tags/get?access_token={token}", token)
                    .retrieve().body(Map.class);
            return response == null ? null : toMap(response);
        } catch (Exception e) {
            return null;
        }
    }

    public Map<String, Object> createTag(MpAccount account, String name) {
        String token = accessToken(account);
        if (token == null) {
            return Map.of("mock", true, "id", Math.abs(name.hashCode()));
        }
        try {
            Map<String, Object> body = Map.of("tag", Map.of("name", name));
            Map<?, ?> response = restClient.post()
                    .uri("/cgi-bin/tags/create?access_token={token}", token)
                    .body(body).retrieve().body(Map.class);
            return response == null ? Map.of("errcode", -1) : toMap(response);
        } catch (Exception e) {
            return Map.of("errcode", -1, "errmsg", e.getMessage());
        }
    }

    private Map<String, Object> toMap(Map<?, ?> map) {
        Map<String, Object> result = new LinkedHashMap<>();
        map.forEach((k, v) -> result.put(String.valueOf(k), v));
        return result;
    }
}
