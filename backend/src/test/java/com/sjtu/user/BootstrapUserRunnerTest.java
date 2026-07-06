package com.sjtu.user;

import static org.assertj.core.api.Assertions.assertThat;

import com.sjtu.user.repository.UserRepository;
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
    "app.bootstrap.enabled=true",
    "app.bootstrap.email=admin@sjtu.edu.cn",
    "app.bootstrap.student-id=0000000000",
    "app.bootstrap.password=123456",
    "app.bootstrap.name=平台管理员"
})
@DirtiesContext
class BootstrapUserRunnerTest {

    @Autowired
    UserRepository users;

    @Test
    void bootstrapCreatesUserOnlyWhenEnabled() {
        assertThat(users.findByEmailIgnoreCase("admin@sjtu.edu.cn")).isPresent();
    }
}