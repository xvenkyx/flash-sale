package com.flashsale.catalog.sale;

import static org.assertj.core.api.Assertions.assertThat;

import com.flashsale.catalog.config.JpaConfig;
import com.flashsale.catalog.product.Product;
import com.flashsale.catalog.product.ProductRepository;
import com.flashsale.catalog.support.PostgresContainerConfig;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

/**
 * A "slice" test: only the database layer starts (entities, repositories, Flyway), not the web layer.
 * Each test runs in a transaction that is rolled back afterwards, so tests don't see each other's data.
 */
@DataJpaTest
@Import({PostgresContainerConfig.class, JpaConfig.class})
class FlashSaleRepositoryTest {

    private static final Instant START = Instant.parse("2027-03-01T20:00:00Z");
    private static final Instant END = Instant.parse("2027-03-01T21:00:00Z");

    @Autowired
    private ProductRepository products;

    @Autowired
    private FlashSaleRepository sales;

    @Test
    void findLiveAtTreatsStartAsInclusiveAndEndAsExclusive() {
        Product phone = products.save(new Product("REPO-1", "Phone", null, new BigDecimal("100.00"), "INR"));
        sales.save(new FlashSale(phone, new BigDecimal("50.00"), "INR", START, END, 10, 1));

        assertThat(sales.findLiveAt(START.minusSeconds(1))).isEmpty();
        assertThat(sales.findLiveAt(START)).hasSize(1);
        assertThat(sales.findLiveAt(END.minusSeconds(1))).hasSize(1);
        assertThat(sales.findLiveAt(END)).isEmpty();
    }

    @Test
    void auditingFillsTimestampsAndVersion() {
        Product saved = products.saveAndFlush(new Product("REPO-2", "Tablet", null, new BigDecimal("10.00"), "INR"));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
        assertThat(saved.getVersion()).isZero();
    }
}
