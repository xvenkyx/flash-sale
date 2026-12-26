package com.flashsale.catalog.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/** Turns on @CreatedDate / @LastModifiedDate. */
@Configuration
@EnableJpaAuditing
public class JpaConfig {}
