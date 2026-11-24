package com.sockbrand.modules.auth.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Data
public class LoginResponse {
    private String token;
    private Long userId;
    private String username;
    private String nickname;
    private String userType;
    private Long tenantId;
    private String tenantCode;
    private String tenantName;
    private Long memberId;
    private Set<String> roles;
    private List<Map<String, Object>> menus;
}
