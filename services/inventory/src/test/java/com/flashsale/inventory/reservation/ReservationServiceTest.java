package com.flashsale.inventory.reservation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.flashsale.common.error.ErrorCode;
import com.flashsale.common.error.FlashSaleException;
import com.flashsale.inventory.stock.SaleRegistrationService;
import com.flashsale.inventory.support.IntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Real Redis (Testcontainers), real Lua script. Every test uses a brand-new sale id, so tests never collide. */
class ReservationServiceTest extends IntegrationTest {

    @Autowired
    private ReservationService reservations;

    @Autowired
    private SaleRegistrationService registration;

    private UUID newSale(int stock, int limit) {
        UUID saleId = UUID.randomUUID();
        registration.register(saleId, stock, limit);
        return saleId;
    }

    @Test
    void reservingTakesUnitsFromStock() {
        UUID sale = newSale(10, 2);

        Reservation r = reservations.reserve(sale, "alice", 2);

        assertThat(r.remainingStock()).isEqualTo(8);
        assertThat(reservations.remaining(sale)).isEqualTo(8);
        assertThat(r.expiresAt()).isAfter(java.time.Instant.now());
    }

    @Test
    void lastUnitCanBeTakenThenOutOfStock() {
        UUID sale = newSale(1, 1);

        assertThat(reservations.reserve(sale, "alice", 1).remainingStock()).isZero();

        assertRejected(() -> reservations.reserve(sale, "bob", 1), ErrorCode.OUT_OF_STOCK);
        assertThat(reservations.remaining(sale)).isZero(); // never negative
    }

    @Test
    void perCustomerLimitIsEnforced() {
        UUID sale = newSale(10, 2);
        reservations.reserve(sale, "alice", 1);
        reservations.reserve(sale, "alice", 1);

        assertRejected(() -> reservations.reserve(sale, "alice", 1), ErrorCode.PURCHASE_LIMIT_EXCEEDED);
        assertThat(reservations.reserve(sale, "bob", 2).remainingStock()).isEqualTo(6); // others unaffected
    }

    @Test
    void unknownSaleIsNotActive() {
        assertRejected(() -> reservations.reserve(UUID.randomUUID(), "alice", 1), ErrorCode.SALE_NOT_ACTIVE);
    }

    @Test
    void quantityMustBePositive() {
        UUID sale = newSale(10, 2);
        assertRejected(() -> reservations.reserve(sale, "alice", 0), ErrorCode.VALIDATION_FAILED);
    }

    @Test
    void sameSaleCannotBeLoadedTwice() {
        UUID sale = newSale(10, 2);
        assertRejected(() -> registration.register(sale, 99, 1), ErrorCode.ALREADY_EXISTS);
        assertThat(reservations.remaining(sale)).isEqualTo(10); // live counter untouched
    }

    private static void assertRejected(Runnable call, ErrorCode expected) {
        assertThatThrownBy(call::run)
                .isInstanceOf(FlashSaleException.class)
                .extracting(e -> ((FlashSaleException) e).errorCode())
                .isEqualTo(expected);
    }
}
