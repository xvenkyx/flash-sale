package com.flashsale.inventory.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Typed settings from application.yml ("inventory.*"), instead of @Value strings scattered around.
 *
 * @param reservationTtl how long a customer may hold units before paying (then they go back on sale)
 */
@ConfigurationProperties("inventory")
public record InventoryProperties(@DefaultValue("10m") Duration reservationTtl) {}
