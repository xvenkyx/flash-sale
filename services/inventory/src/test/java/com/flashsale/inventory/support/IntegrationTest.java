package com.flashsale.inventory.support;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/**
 * Base class for full-application tests: the whole app + real Postgres + real Redis (Testcontainers).
 * Every subclass shares ONE Spring context, so the containers start once.
 * RANDOM_PORT starts a real Tomcat too, so tests can also send real HTTP requests.
 * The scheduled expiry job is switched off: tests run it by hand after moving the clock.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "inventory.expiry-sweep.enabled=false")
@AutoConfigureMockMvc
@Import({PostgresContainerConfig.class, RedisContainerConfig.class, IntegrationTest.TestClockConfig.class})
public abstract class IntegrationTest {

    @Autowired
    protected MockMvcTester mvc;

    @Autowired
    protected MutableClock clock;

    @BeforeEach
    void resetClock() {
        clock.reset();
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class TestClockConfig {

        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock();
        }
    }
}
