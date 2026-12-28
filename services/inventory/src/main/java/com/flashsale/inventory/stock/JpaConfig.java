package com.flashsale.inventory.stock;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/** Turns on @CreatedDate / @LastModifiedDate. */
@Configuration
@EnableJpaAuditing
public class JpaConfig {}
