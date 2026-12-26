package com.flashsale.catalog.sale;

import static org.assertj.core.api.Assertions.assertThat;

import com.flashsale.catalog.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class FlashSaleApiTest extends IntegrationTest {

    private String productId;
    private Instant startsAt;
    private Instant endsAt;

    @BeforeEach
    void createProduct() throws Exception {
        String sku = "SALE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        MvcTestResult product = mvc.post()
                .uri("/api/v1/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"sku":"%s","name":"PS6","price":50000.00,"currency":"INR"}
                        """.formatted(sku))
                .exchange();
        productId = JsonPath.read(product.getResponse().getContentAsString(), "$.id");
        // Far enough in the future that no other test's sale overlaps this window.
        startsAt = Instant.now()
                .plus(Duration.ofDays(30 + (long) (Math.random() * 1000)))
                .truncatedTo(ChronoUnit.SECONDS);
        endsAt = startsAt.plus(Duration.ofHours(1));
    }

    private MvcTestResult createSale(String salePrice, Instant start, Instant end) {
        return mvc.post()
                .uri("/api/v1/sales")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"productId":"%s","salePrice":%s,"startsAt":"%s","endsAt":"%s",
                         "totalStock":100,"perCustomerLimit":1}
                        """.formatted(productId, salePrice, start, end))
                .exchange();
    }

    @Test
    void saleIsUpcomingThenLiveThenEnded() throws Exception {
        String saleId = JsonPath.read(
                createSale("29999.00", startsAt, endsAt).getResponse().getContentAsString(), "$.id");

        assertThat(mvc.get().uri("/api/v1/sales/{id}", saleId))
                .bodyJson()
                .extractingPath("$.status")
                .isEqualTo("UPCOMING");

        clock.set(startsAt.plusSeconds(1));
        assertThat(mvc.get().uri("/api/v1/sales/{id}", saleId))
                .bodyJson()
                .extractingPath("$.status")
                .isEqualTo("LIVE");

        clock.set(endsAt); // the end time itself is NOT live (end is exclusive)
        assertThat(mvc.get().uri("/api/v1/sales/{id}", saleId))
                .bodyJson()
                .extractingPath("$.status")
                .isEqualTo("ENDED");
    }

    @Test
    void liveEndpointShowsOnlySalesInsideTheirWindow() {
        createSale("29999.00", startsAt, endsAt);

        clock.set(startsAt.minusSeconds(1));
        assertThat(mvc.get().uri("/api/v1/sales/live"))
                .bodyJson()
                .extractingPath("$[*].productId")
                .asArray()
                .doesNotContain(productId);

        // Different clock, so drop the cached answer (in production the 5s TTL does this).
        clearCaches();
        clock.set(startsAt.plusSeconds(1));
        assertThat(mvc.get().uri("/api/v1/sales/live"))
                .bodyJson()
                .extractingPath("$[*].productId")
                .asArray()
                .contains(productId);
    }

    @Test
    void creatingASaleEvictsTheLiveCache() {
        clock.set(startsAt.plusSeconds(1));
        // Warm the cache with a list that does NOT contain our sale yet.
        assertThat(mvc.get().uri("/api/v1/sales/live"))
                .bodyJson()
                .extractingPath("$[*].productId")
                .asArray()
                .doesNotContain(productId);

        MvcTestResult created = createSale("29999.00", startsAt, endsAt);
        assertThat(created).hasStatus(HttpStatus.CREATED);

        // No waiting for the TTL: the after-commit listener threw the stale list away.
        assertThat(mvc.get().uri("/api/v1/sales/live"))
                .bodyJson()
                .extractingPath("$[*].productId")
                .asArray()
                .contains(productId);
    }

    @Test
    void salePriceMustBeBelowProductPrice() {
        MvcTestResult result = createSale("60000.00", startsAt, endsAt);

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.detail").asString().contains("lower than the product price");
    }

    @Test
    void saleMustEndAfterItStarts() {
        assertThat(createSale("29999.00", endsAt, startsAt)).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void saleInThePastIsRejected() {
        Instant past = Instant.now().minus(Duration.ofHours(2));
        MvcTestResult result = createSale("29999.00", past, past.plus(Duration.ofHours(1)));

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result)
                .bodyJson()
                .extractingPath("$.errors[*].field")
                .asArray()
                .contains("startsAt", "endsAt");
    }
}
