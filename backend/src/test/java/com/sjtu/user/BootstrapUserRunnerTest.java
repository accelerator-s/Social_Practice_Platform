package com.sjtu.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import com.sjtu.support.config.BootstrapProperties;
import com.sjtu.user.repository.UserRepository;
import com.sjtu.user.service.BootstrapUserRunner;
import org.springframework.boot.DefaultApplicationArguments;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:bootstrap_test;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
    "app.bootstrap.email=admin",
    "app.bootstrap.password=Bootstrap123",
    "app.bootstrap.name=平台管理员"
})
@DirtiesContext
class BootstrapUserRunnerTest {

    @Autowired
    UserRepository users;

    @Test
    void bootstrapCreatesSuperadminOnEmptyDatabase() {
        assertThat(users.findByEmailIgnoreCase("admin")).isPresent();
    }

    @Test
    void nonEmptyDatabaseSkipsBootstrap() {
        UserRepository users = mock(UserRepository.class);
        org.mockito.Mockito.when(users.count()).thenReturn(1L);
        org.springframework.security.crypto.password.PasswordEncoder passwordEncoder = mock(
            org.springframework.security.crypto.password.PasswordEncoder.class
        );
        BootstrapUserRunner runner = new BootstrapUserRunner(
            new BootstrapProperties("admin", "Bootstrap123", "平台管理员", ""),
            users,
            passwordEncoder
        );

        runner.run(new DefaultApplicationArguments());

        org.mockito.Mockito.verify(users).count();
        org.mockito.Mockito.verifyNoMoreInteractions(users);
        verifyNoInteractions(passwordEncoder);
    }
}
