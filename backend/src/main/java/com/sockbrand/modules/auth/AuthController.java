package com.sockbrand.modules.auth;

import com.sockbrand.common.api.Result;
import com.sockbrand.common.context.TenantContext;
import com.sockbrand.modules.auth.dto.LoginRequest;
import com.sockbrand.modules.auth.dto.LoginResponse;
import com.sockbrand.modules.auth.dto.MemberLoginRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return Result.ok(authService.login(request));
    }

    @PostMapping("/member/login")
    public Result<LoginResponse> memberLogin(@RequestBody MemberLoginRequest request) {
        return Result.ok(authService.memberLogin(request));
    }

    @GetMapping("/me")
    public Result<LoginResponse> me() {
        return Result.ok(authService.current());
    }

    @GetMapping("/tenant/resolve")
    public Result<String> resolve() {
        return Result.ok(TenantContext.getTenantCode());
    }

    @PostMapping("/logout")
    public Result<Void> logout() {
        return Result.ok();
    }
}
