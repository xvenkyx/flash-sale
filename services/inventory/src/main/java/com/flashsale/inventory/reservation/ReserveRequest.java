package com.flashsale.inventory.reservation;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ReserveRequest(@NotNull @Positive @Max(10) Integer quantity) {}
