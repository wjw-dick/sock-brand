package com.sockbrand.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequest {
    @NotBlank
    private String account;
    @NotBlank
    private String password;
    /** TENANT / PLATFORM，默认 TENANT */
    private String userType = "TENANT";
    private String tenantCode;
}
