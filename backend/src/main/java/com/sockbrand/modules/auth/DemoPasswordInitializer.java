package com.sockbrand.modules.auth;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 演示账号密码初始化：数据脚本使用 INIT 占位，启动后统一 BCrypt 加密。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DemoPasswordInitializer implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;
    private final BCryptPasswordEncoder encoder;

    @Override
    public void run(ApplicationArguments args) {
        String adminHash = encoder.encode("admin123");
        int p1 = jdbcTemplate.update("update platform_user set password=? where username='admin' and password='INIT'", adminHash);
        int p2 = jdbcTemplate.update("update sys_user set password=? where username='admin' and password='INIT'", adminHash);
        String staffHash = encoder.encode("123456");
        int p3 = jdbcTemplate.update("update sys_user set password=? where username<>'admin' and password='INIT'", staffHash);
        if (p1 + p2 + p3 > 0) {
            log.info("演示账号密码初始化完成：平台/租户 admin=admin123，员工账号=123456");
        }
    }
}
