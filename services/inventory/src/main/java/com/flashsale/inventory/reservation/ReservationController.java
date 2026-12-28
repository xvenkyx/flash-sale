package com.flashsale.inventory.reservation;

import com.flashsale.common.web.Headers;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@Tag(name = "Reservations")
@RestController
@RequestMapping("/api/v1/inventory/sales/{saleId}/reservations")
public class ReservationController {

    private final ReservationService reservations;

    public ReservationController(ReservationService reservations) {
        this.reservations = reservations;
    }

    @Operation(summary = "Hold units for 10 minutes (the \"Buy\" click)")
    @PostMapping
    public ResponseEntity<Reservation> reserve(
            @PathVariable UUID saleId,
            @RequestHeader(Headers.USER_ID) String userId,
            @Valid @RequestBody ReserveRequest request) {
        Reservation reservation = reservations.reserve(saleId, userId, request.quantity());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(reservation.reservationId())
                .toUri();
        return ResponseEntity.created(location).body(reservation);
    }

    @Operation(summary = "Payment succeeded: the held units become sold")
    @PostMapping("/{reservationId}/confirm")
    public Map<String, Object> confirm(@PathVariable UUID saleId, @PathVariable UUID reservationId) {
        int quantity = reservations.confirm(saleId, reservationId);
        return Map.of("reservationId", reservationId, "confirmedQuantity", quantity);
    }

    @Operation(summary = "Give the held units back (only the customer who holds them)")
    @DeleteMapping("/{reservationId}")
    public ResponseEntity<Void> cancel(
            @PathVariable UUID saleId,
            @PathVariable UUID reservationId,
            @RequestHeader(Headers.USER_ID) String userId) {
        reservations.cancel(saleId, reservationId, userId);
        return ResponseEntity.noContent().build();
    }
}
