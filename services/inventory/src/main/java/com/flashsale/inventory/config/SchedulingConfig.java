package com.flashsale.inventory.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Turns on @Scheduled jobs. Tests switch it off and run the jobs by hand, with a controlled clock. */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "inventory.expiry-sweep.enabled", havingValue = "true", matchIfMissing = true)
public class SchedulingConfig {}
