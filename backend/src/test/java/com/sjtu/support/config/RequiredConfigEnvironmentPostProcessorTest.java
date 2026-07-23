package com.sjtu.support.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class RequiredConfigEnvironmentPostProcessorTest {

    private final RequiredConfigEnvironmentPostProcessor processor = new RequiredConfigEnvironmentPostProcessor();

    @Test
    void usesImplicitSslForPort465() {
        MockEnvironment environment = validEnvironment().withProperty("MAIL_PORT", "465");

        processor.postProcessEnvironment(environment, null);

        assertThat(environment.getProperty("MAIL_SMTP_SSL_ENABLE", Boolean.class)).isTrue();
        assertThat(environment.getProperty("MAIL_SMTP_STARTTLS_ENABLE", Boolean.class)).isFalse();
        assertThat(environment.getProperty("MAIL_SMTP_STARTTLS_REQUIRED", Boolean.class)).isFalse();
    }

    @Test
    void usesStartTlsForSubmissionPort() {
        MockEnvironment environment = validEnvironment().withProperty("MAIL_PORT", "587");

        processor.postProcessEnvironment(environment, null);

        assertThat(environment.getProperty("MAIL_SMTP_SSL_ENABLE", Boolean.class)).isFalse();
        assertThat(environment.getProperty("MAIL_SMTP_STARTTLS_ENABLE", Boolean.class)).isTrue();
        assertThat(environment.getProperty("MAIL_SMTP_STARTTLS_REQUIRED", Boolean.class)).isTrue();
    }

    @Test
    void preservesExplicitTransportOverrides() {
        MockEnvironment environment = validEnvironment()
            .withProperty("MAIL_PORT", "465")
            .withProperty("MAIL_SMTP_SSL_ENABLE", "false")
            .withProperty("MAIL_SMTP_STARTTLS_ENABLE", "true");

        processor.postProcessEnvironment(environment, null);

        assertThat(environment.getProperty("MAIL_SMTP_SSL_ENABLE", Boolean.class)).isFalse();
        assertThat(environment.getProperty("MAIL_SMTP_STARTTLS_ENABLE", Boolean.class)).isTrue();
    }

    @Test
    void doesNotRequireBootstrapPasswordWhenBootstrapIsDisabled() {
        MockEnvironment environment = new MockEnvironment()
            .withProperty("spring.datasource.username", "test")
            .withProperty("spring.datasource.password", "test")
            .withProperty("app.bootstrap.enabled", "false");

        processor.postProcessEnvironment(environment, null);
    }

    @Test
    void rejectsWeakBootstrapPasswordInProduction() {
        MockEnvironment environment = validEnvironment()
            .withProperty("app.bootstrap.enabled", "true")
            .withProperty("app.bootstrap.password", "123456");
        environment.setActiveProfiles("prod");

        org.assertj.core.api.Assertions.assertThatThrownBy(
            () -> processor.postProcessEnvironment(environment, null)
        )
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("APP_BOOTSTRAP_PASSWORD")
            .hasMessageContaining("生产环境");
    }

    @Test
    void acceptsStrongBootstrapPasswordInProduction() {
        MockEnvironment environment = validEnvironment()
            .withProperty("app.bootstrap.enabled", "true")
            .withProperty("app.bootstrap.password", "Bootstrap123");
        prodSecurityDefaults(environment);
        environment.setActiveProfiles("prod");

        processor.postProcessEnvironment(environment, null);
    }

    @Test
    void rejectsInsecureCookieInProduction() {
        MockEnvironment environment = validEnvironment();
        prodSecurityDefaults(environment).withProperty("app.auth.cookie-secure", "false");
        environment.setActiveProfiles("prod");

        org.assertj.core.api.Assertions.assertThatThrownBy(
            () -> processor.postProcessEnvironment(environment, null)
        )
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("AUTH_COOKIE_SECURE");
    }

    @Test
    void rejectsDevCodeResponseInProduction() {
        MockEnvironment environment = validEnvironment();
        prodSecurityDefaults(environment).withProperty("app.email.verification.dev-code-response", "true");
        environment.setActiveProfiles("prod");

        org.assertj.core.api.Assertions.assertThatThrownBy(
            () -> processor.postProcessEnvironment(environment, null)
        )
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("APP_EMAIL_DEV_CODE_RESPONSE");
    }

    @Test
    void rejectsLocalhostOriginsInProduction() {
        MockEnvironment environment = validEnvironment();
        prodSecurityDefaults(environment)
            .withProperty("app.security.origin-check.allowed-origins", "https://real.site,http://localhost:5173");
        environment.setActiveProfiles("prod");

        org.assertj.core.api.Assertions.assertThatThrownBy(
            () -> processor.postProcessEnvironment(environment, null)
        )
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("APP_SECURITY_ORIGIN_ALLOWED_ORIGINS");
    }

    @Test
    void doesNotValidateSecurityOutsideProduction() {
        MockEnvironment environment = validEnvironment();
        // 非 prod 环境即使 cookie 不安全、来源含 localhost 也不拦。

        processor.postProcessEnvironment(environment, null);
    }

    private MockEnvironment validEnvironment() {
        return new MockEnvironment()
            .withProperty("spring.datasource.username", "test")
            .withProperty("spring.datasource.password", "test")
            .withProperty("app.bootstrap.password", "test");
    }

    private MockEnvironment prodSecurityDefaults(MockEnvironment environment) {
        return environment
            .withProperty("app.auth.cookie-secure", "true")
            .withProperty("app.email.verification.dev-code-response", "false")
            .withProperty("app.security.origin-check.enabled", "true")
            .withProperty("app.security.origin-check.allowed-origins", "https://practice.sjtu.edu.cn");
    }
}
