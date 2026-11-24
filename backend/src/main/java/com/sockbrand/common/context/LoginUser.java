package com.sockbrand.common.context;

import lombok.Data;

import java.util.HashSet;
import java.util.Set;

@Data
public class LoginUser {
    private Long userId;
    private String username;
    private String nickname;
    private String userType;
    private Long tenantId;
    private Long memberId;
    private Set<String> roles = new HashSet<>();
}
