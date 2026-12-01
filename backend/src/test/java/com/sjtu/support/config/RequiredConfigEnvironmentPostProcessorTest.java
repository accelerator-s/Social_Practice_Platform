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
    void rejectsStartupWhenBootstrapPasswordMissing() {
        MockEnvironment environment = validEnvironment();
        environment.setProperty("app.bootstrap.password", "");

        org.assertj.core.api.Assertions.assertThatThrownBy(
            () -> processor.postProcessEnvironment(environment, null)
        )
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("APP_BOOTSTRAP_PASSWORD");
    }

    @Test
    void rejectsStartupWhenMailConfigMissing() {
        MockEnvironment environment = new MockEnvironment()
            .withProperty("spring.datasource.username", "test")
            .withProperty("spring.datasource.password", "test");

        org.assertj.core.api.Assertions.assertThatThrownBy(
            () -> processor.postProcessEnvironment(environment, null)
        )
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("MAIL_HOST")
            .hasMessageContaining("MAIL_USERNAME")
            .hasMessageContaining("MAIL_PASSWORD");
    }

    @Test
    void rejectsWeakBootstrapPassword() {
        MockEnvironment environment = validEnvironment();
        environment.setProperty("app.bootstrap.password", "123456");

        org.assertj.core.api.Assertions.assertThatThrownBy(
            () -> processor.postProcessEnvironment(environment, null)
        )
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("APP_BOOTSTRAP_PASSWORD")
            .hasMessageContaining("字母和数字");
    }

    @Test
    void acceptsStrongBootstrapPassword() {
        processor.postProcessEnvironment(validEnvironment(), null);
    }

    private MockEnvironment validEnvironment() {
        return new MockEnvironment()
            .withProperty("spring.datasource.username", "test")
            .withProperty("spring.datasource.password", "test")
            .withProperty("spring.mail.host", "smtp.test.invalid")
            .withProperty("spring.mail.username", "noreply@test.invalid")
            .withProperty("spring.mail.password", "test")
            .withProperty("app.bootstrap.password", "Bootstrap123");
    }
}
