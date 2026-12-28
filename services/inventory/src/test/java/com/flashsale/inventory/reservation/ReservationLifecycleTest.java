package com.flashsale.inventory.reservation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.flashsale.common.error.ErrorCode;
import com.flashsale.common.error.FlashSaleException;
import com.flashsale.inventory.stock.SaleRegistrationService;
import com.flashsale.inventory.stock.SaleStockRepository;
import com.flashsale.inventory.support.IntegrationTest;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** reserve → confirm / cancel / expire, against real Redis + Postgres. */
class ReservationLifecycleTest extends IntegrationTest {

    @Autowired
    private ReservationService reservations;

    @Autowired
    private SaleRegistrationService registration;

    @Autowired
    private ReservationExpiryJob expiryJob;

    @Autowired
    private SaleStockRepository stocks;

    private UUID newSale(int stock, int limit) {
        UUID saleId = UUID.randomUUID();
        registration.register(saleId, stock, limit);
        return saleId;
    }

    @Test
    void cancelPutsUnitsBackAndFreesTheCustomersLimit() {
        UUID sale = newSale(5, 1);
        Reservation r = reservations.reserve(sale, "alice", 1);

        assertThat(reservations.cancel(sale, r.reservationId(), "alice")).isEqualTo(1);

        assertThat(reservations.remaining(sale)).isEqualTo(5);
        assertThat(reservations.reserve(sale, "alice", 1).remainingStock()).isEqualTo(4); // limit freed
    }

    @Test
    void onlyTheOwnerCanCancel() {
        UUID sale = newSale(5, 1);
        Reservation r = reservations.reserve(sale, "alice", 1);

        assertRejected(() -> reservations.cancel(sale, r.reservationId(), "mallory"), ErrorCode.NOT_FOUND);
        assertThat(reservations.remaining(sale)).isEqualTo(4); // still held by alice
    }

    @Test
    void cancellingTwiceDoesNotReturnUnitsTwice() {
        UUID sale = newSale(5, 1);
        Reservation r = reservations.reserve(sale, "alice", 1);
        reservations.cancel(sale, r.reservationId(), "alice");

        assertRejected(() -> reservations.cancel(sale, r.reservationId(), "alice"), ErrorCode.NOT_FOUND);
        assertThat(reservations.remaining(sale)).isEqualTo(5); // not 6
    }

    @Test
    void confirmRecordsTheSaleInPostgresAndKeepsUnitsTaken() {
        UUID sale = newSale(5, 1);
        Reservation r = reservations.reserve(sale, "alice", 1);

        reservations.confirm(sale, r.reservationId());

        assertThat(stocks.findById(sale).orElseThrow().getSold()).isEqualTo(1);
        assertThat(reservations.remaining(sale)).isEqualTo(4);
        // A bought unit still counts towards the limit of 1:
        assertRejected(() -> reservations.reserve(sale, "alice", 1), ErrorCode.PURCHASE_LIMIT_EXCEEDED);
        // And it can no longer expire or be cancelled:
        clock.advance(Duration.ofHours(1));
        expiryJob.sweep();
        assertThat(reservations.remaining(sale)).isEqualTo(4); // the sold unit did NOT come back
        assertRejected(() -> reservations.cancel(sale, r.reservationId(), "alice"), ErrorCode.NOT_FOUND);
    }

    @Test
    void confirmingTwiceIsRejected() {
        UUID sale = newSale(5, 1);
        Reservation r = reservations.reserve(sale, "alice", 1);
        reservations.confirm(sale, r.reservationId());

        assertRejected(() -> reservations.confirm(sale, r.reservationId()), ErrorCode.CONFLICT);
        assertThat(stocks.findById(sale).orElseThrow().getSold()).isEqualTo(1);
    }

    @Test
    void unpaidReservationGoesBackOnSaleAfterTenMinutes() {
        UUID sale = newSale(5, 1);
        Reservation r = reservations.reserve(sale, "alice", 1);

        clock.advance(Duration.ofMinutes(9));
        expiryJob.sweep();
        assertThat(reservations.remaining(sale)).isEqualTo(4); // 9 min: still held

        clock.advance(Duration.ofMinutes(2));
        expiryJob.sweep();
        assertThat(reservations.remaining(sale)).isEqualTo(5); // 11 min: back on sale

        // Paying too late is refused (the unit may already belong to someone else):
        assertRejected(() -> reservations.confirm(sale, r.reservationId()), ErrorCode.CONFLICT);
        assertThat(stocks.findById(sale).orElseThrow().getSold()).isZero();
    }

    private static void assertRejected(Runnable call, ErrorCode expected) {
        assertThatThrownBy(call::run)
                .isInstanceOf(FlashSaleException.class)
                .extracting(e -> ((FlashSaleException) e).errorCode())
                .isEqualTo(expected);
    }
}
