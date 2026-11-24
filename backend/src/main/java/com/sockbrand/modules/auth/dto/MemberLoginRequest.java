package com.sockbrand.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class MemberLoginRequest {
    private String tenantCode;
    private String phone;
    private String code;
    private String unionId;
    private String openId;
    private String nickname;
    private String avatar;
}
