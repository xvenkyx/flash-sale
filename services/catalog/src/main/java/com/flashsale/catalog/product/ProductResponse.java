package com.flashsale.catalog.product;

import com.flashsale.catalog.web.Prices;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** What the API returns. Separate from the entity, so the database shape can change without breaking clients. */
public record ProductResponse(
        UUID id, String sku, String name, String description, BigDecimal price, String currency, Instant createdAt) {

    static ProductResponse from(Product p) {
        return new ProductResponse(
                p.getId(),
                p.getSku(),
                p.getName(),
                p.getDescription(),
                Prices.display(p.getPriceAmount(), p.getCurrency()),
                p.getCurrency(),
                p.getCreatedAt());
    }
}
