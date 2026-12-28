package com.flashsale.inventory.stock;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.UUID;

public record RegisterSaleRequest(
        @NotNull UUID saleId,
        @NotNull @Positive @Max(1_000_000) Integer totalStock,
        @NotNull @Positive @Max(10) Integer perCustomerLimit) {}
