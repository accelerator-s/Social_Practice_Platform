package com.sjtu.support.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.Profiles;

/**
 * 启动前校验必配项，缺失就拒绝启动，避免带着空数据库密码或半配的邮件功能跑起来。
 * 放在最低优先级，确保 .env 与 application.yml 都已加载完再读。
 */
public class RequiredConfigEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        configureSmtpTransportDefaults(environment);

        List<String> missing = new ArrayList<>();
        require(environment, "spring.datasource.username", "DB_USERNAME（数据库用户名）", missing);
        require(environment, "spring.datasource.password", "DB_PASSWORD（数据库密码）", missing);
        boolean bootstrapEnabled = environment.getProperty("app.bootstrap.enabled", Boolean.class, false);
        if (bootstrapEnabled) {
            String bootstrapPassword = environment.getProperty("app.bootstrap.password");
            if (bootstrapPassword == null || bootstrapPassword.isBlank()) {
                missing.add("APP_BOOTSTRAP_PASSWORD（超级管理员初始密码）");
            } else if (environment.acceptsProfiles(Profiles.of("prod"))) {
                validateProductionBootstrapPassword(bootstrapPassword, missing);
            }
        }

        if (environment.getProperty("app.email.smtp.enabled", Boolean.class, false)) {
            require(environment, "spring.mail.host", "MAIL_HOST（SMTP 主机）", missing);
            require(environment, "spring.mail.username", "MAIL_USERNAME（SMTP 账号）", missing);
            require(environment, "spring.mail.password", "MAIL_PASSWORD（SMTP 密码）", missing);
        }

        if (environment.acceptsProfiles(Profiles.of("prod"))) {
            validateProductionSecurity(environment, missing);
        }

        if (!missing.isEmpty()) {
            throw new IllegalStateException(
                "后端启动缺少必要配置，请在 backend/.env 中补全后重试：\n  - " + String.join("\n  - ", missing));
        }
    }

    // 生产环境安全配置兜底：配错直接拒绝启动，避免带着不安全设置上线。
    private void validateProductionSecurity(ConfigurableEnvironment environment, List<String> missing) {
        if (!environment.getProperty("app.auth.cookie-secure", Boolean.class, false)) {
            missing.add("AUTH_COOKIE_SECURE（生产环境必须为 true，会话 cookie 才走 HTTPS）");
        }
        if (environment.getProperty("app.email.verification.dev-code-response", Boolean.class, false)) {
            missing.add("APP_EMAIL_DEV_CODE_RESPONSE（生产环境必须为 false，不能把验证码回显到响应）");
        }
        if (!environment.getProperty("app.security.origin-check.enabled", Boolean.class, false)) {
            missing.add("APP_SECURITY_ORIGIN_CHECK_ENABLED（生产环境必须为 true）");
        }
        String origins = environment.getProperty("app.security.origin-check.allowed-origins");
        if (origins == null || origins.isBlank()) {
            missing.add("APP_SECURITY_ORIGIN_ALLOWED_ORIGINS（生产环境必须配置正式站点 Origin）");
        } else if (containsLocalOrigin(origins)) {
            missing.add("APP_SECURITY_ORIGIN_ALLOWED_ORIGINS（生产环境不能包含 localhost/127.0.0.1）");
        }
    }

    private boolean containsLocalOrigin(String origins) {
        String value = origins.toLowerCase(java.util.Locale.ROOT);
        return value.contains("localhost") || value.contains("127.0.0.1");
    }

    /**
     * SMTP 465 端口在建立连接时直接使用 SSL；其他常用端口默认使用 STARTTLS。
     * 仅在用户未显式配置时推导，仍允许特殊 SMTP 服务覆盖这些值。
     */
    private void configureSmtpTransportDefaults(ConfigurableEnvironment environment) {
        int port = environment.getProperty("MAIL_PORT", Integer.class, 587);
        boolean implicitSsl = port == 465;
        Map<String, Object> defaults = new LinkedHashMap<>();
        putIfMissing(environment, defaults, "MAIL_SMTP_SSL_ENABLE", implicitSsl);
        putIfMissing(environment, defaults, "MAIL_SMTP_STARTTLS_ENABLE", !implicitSsl);
        putIfMissing(environment, defaults, "MAIL_SMTP_STARTTLS_REQUIRED", !implicitSsl);
        if (!defaults.isEmpty()) {
            environment.getPropertySources().addLast(new MapPropertySource("smtpTransportDefaults", defaults));
        }
    }

    private void putIfMissing(ConfigurableEnvironment environment, Map<String, Object> defaults, String key, boolean value) {
        if (environment.getProperty(key) == null) {
            defaults.put(key, value);
        }
    }

    private void require(ConfigurableEnvironment environment, String key, String label, List<String> missing) {
        String value = environment.getProperty(key);
        if (value == null || value.isBlank()) {
            missing.add(label);
        }
    }

    private void validateProductionBootstrapPassword(String password, List<String> errors) {
        if (password == null || password.isBlank()
            || password.length() < 8
            || password.length() > 72
            || !containsLetter(password)
            || !containsDigit(password)
            || "123456".equals(password)
            || "change-me".equalsIgnoreCase(password)) {
            errors.add("APP_BOOTSTRAP_PASSWORD（生产环境必须使用至少 8 位且同时包含字母和数字的非默认密码）");
        }
    }

    private boolean containsLetter(String value) {
        return value.chars().anyMatch(Character::isLetter);
    }

    private boolean containsDigit(String value) {
        return value.chars().anyMatch(Character::isDigit);
    }

    @Override
    public int getOrder() {
        return Ordered.LOWEST_PRECEDENCE;
    }
}
