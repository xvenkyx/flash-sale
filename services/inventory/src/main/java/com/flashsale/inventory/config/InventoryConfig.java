package com.flashsale.inventory.config;

import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.resilience.annotation.EnableResilientMethods;

/** @EnableResilientMethods turns on Spring Framework 7's built-in @Retryable. */
@Configuration
@EnableResilientMethods
@EnableConfigurationProperties(InventoryProperties.class)
public class InventoryConfig {

    /** One injectable clock, so tests can control time. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    /**
     * The Lua script, loaded once. Spring Data Redis sends it with EVALSHA (by its SHA1 hash),
     * so the script text is not re-sent on every call.
     */
    @Bean
    RedisScript<Long> reserveScript() {
        return RedisScript.of(new ClassPathResource("scripts/reserve.lua"), Long.class);
    }

    @Bean
    RedisScript<Long> releaseScript() {
        return RedisScript.of(new ClassPathResource("scripts/release.lua"), Long.class);
    }

    @Bean
    RedisScript<Long> confirmScript() {
        return RedisScript.of(new ClassPathResource("scripts/confirm.lua"), Long.class);
    }
}
