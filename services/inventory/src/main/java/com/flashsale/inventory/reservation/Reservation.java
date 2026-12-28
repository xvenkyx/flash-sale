package com.flashsale.inventory.reservation;

import java.time.Instant;
import java.util.UUID;

/** A customer's temporary hold on units, valid until {@code expiresAt}. */
public record Reservation(
        UUID reservationId, UUID saleId, String userId, int quantity, int remainingStock, Instant expiresAt) {}
