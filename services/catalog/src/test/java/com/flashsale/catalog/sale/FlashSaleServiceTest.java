package com.flashsale.catalog.sale;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.flashsale.catalog.product.Product;
import com.flashsale.catalog.product.ProductService;
import com.flashsale.common.error.ErrorCode;
import com.flashsale.common.error.FlashSaleException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Plain unit test: no Spring, no Docker, runs in milliseconds.
 * Checks the business rules by faking (mocking) the repository and product lookup.
 */
class FlashSaleServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-26T12:00:00Z");

    private final FlashSaleRepository sales = mock(FlashSaleRepository.class);
    private final ProductService products = mock(ProductService.class);
    private final FlashSaleService service =
            new FlashSaleService(sales, products, Clock.fixed(NOW, ZoneOffset.UTC), event -> {});

    private final UUID productId = UUID.randomUUID();
    private final Instant start = NOW.plus(Duration.ofHours(1));

    private CreateFlashSaleRequest request(String price, Instant startsAt, Instant endsAt) {
        return new CreateFlashSaleRequest(productId, new BigDecimal(price), startsAt, endsAt, 100, 1);
    }

    @Test
    void rejectsEndBeforeStart() {
        assertRejected(request("10.00", start, start.minusSeconds(1)), "endsAt must be after startsAt");
    }

    @Test
    void rejectsSalesLongerThan24Hours() {
        assertRejected(request("10.00", start, start.plus(Duration.ofHours(25))), "at most 24 hours");
    }

    @Test
    void rejectsSalePriceNotBelowProductPrice() {
        when(products.find(productId)).thenReturn(new Product("P-1", "Phone", null, new BigDecimal("100.00"), "INR"));

        assertRejected(request("100.00", start, start.plus(Duration.ofHours(1))), "lower than the product price");
    }

    private void assertRejected(CreateFlashSaleRequest req, String message) {
        assertThatThrownBy(() -> service.create(req))
                .isInstanceOf(FlashSaleException.class)
                .hasMessageContaining(message)
                .extracting(e -> ((FlashSaleException) e).errorCode())
                .isEqualTo(ErrorCode.VALIDATION_FAILED);
        verify(sales, never()).save(any());
    }
}
