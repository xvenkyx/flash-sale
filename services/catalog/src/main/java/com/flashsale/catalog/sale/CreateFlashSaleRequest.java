package com.flashsale.catalog.sale;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CreateFlashSaleRequest(
        @NotNull UUID productId,

        @NotNull @DecimalMin("0.00") @Digits(integer = 15, fraction = 2) BigDecimal salePrice,

        @NotNull @Future Instant startsAt,
        @NotNull @Future Instant endsAt,
        @NotNull @Positive @Max(1_000_000) Integer totalStock,
        @NotNull @Positive @Max(10) Integer perCustomerLimit) {}
