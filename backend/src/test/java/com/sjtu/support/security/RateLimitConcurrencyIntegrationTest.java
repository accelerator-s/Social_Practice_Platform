package com.sjtu.support.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class RateLimitConcurrencyIntegrationTest {

    @Autowired
    RateLimitService rateLimits;

    @Autowired
    SecurityRateLimitRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    @Test
    void concurrentFirstRequestsShareOneRateLimitRow() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<?> first = executor.submit(() -> hitRateLimitTogether(ready, start));
            Future<?> second = executor.submit(() -> hitRateLimitTogether(ready, start));

            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            first.get(Duration.ofSeconds(10).toMillis(), TimeUnit.MILLISECONDS);
            second.get(Duration.ofSeconds(10).toMillis(), TimeUnit.MILLISECONDS);

            SecurityRateLimit ipLimit = repository.findByRateKey("register:ip:10.0.0.1").orElseThrow();
            SecurityRateLimit emailLimit = repository.findByRateKey("register:email:student@sjtu.edu.cn").orElseThrow();
            assertThat(ipLimit.getRequestCount()).isEqualTo(2);
            assertThat(emailLimit.getRequestCount()).isEqualTo(2);
            assertThat(repository.count()).isEqualTo(2);
        } finally {
            executor.shutdownNow();
        }
    }

    private void hitRateLimitTogether(CountDownLatch ready, CountDownLatch start) {
        ready.countDown();
        try {
            if (!start.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Concurrent rate-limit test did not start");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Concurrent rate-limit test was interrupted", exception);
        }
        rateLimits.checkRegisterAllowed("10.0.0.1", "student@sjtu.edu.cn");
    }
}
