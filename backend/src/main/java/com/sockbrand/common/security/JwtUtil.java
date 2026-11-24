package com.sockbrand.common.security;

import com.sockbrand.common.context.LoginUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class JwtUtil {

    @Value("${app.jwt.secret}")
    private String secret;

    @Value("${app.jwt.expire-hours:24}")
    private int expireHours;

    private SecretKey key;

    @PostConstruct
    public void init() {
        key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String createToken(LoginUser user) {
        return Jwts.builder()
                .subject(String.valueOf(user.getUserId()))
                .claim("name", user.getUsername())
                .claim("nickname", user.getNickname())
                .claim("tid", user.getTenantId())
                .claim("utype", user.getUserType())
                .claim("mid", user.getMemberId())
                .claim("roles", String.join(",", user.getRoles()))
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expireHours * 3600_000L))
                .signWith(key)
                .compact();
    }

    public LoginUser parse(String token) {
        Claims c = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
        LoginUser u = new LoginUser();
        u.setUserId(Long.valueOf(c.getSubject()));
        u.setUsername(c.get("name", String.class));
        u.setNickname(c.get("nickname", String.class));
        Number tid = c.get("tid", Number.class);
        u.setTenantId(tid == null ? 0L : tid.longValue());
        u.setUserType(c.get("utype", String.class));
        Number mid = c.get("mid", Number.class);
        u.setMemberId(mid == null ? null : mid.longValue());
        String roles = c.get("roles", String.class);
        Set<String> set = new HashSet<>();
        if (roles != null && !roles.isBlank()) {
            set.addAll(Arrays.stream(roles.split(",")).map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toSet()));
        }
        u.setRoles(set);
        return u;
    }
}
