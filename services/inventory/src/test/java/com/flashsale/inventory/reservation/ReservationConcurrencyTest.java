package com.flashsale.inventory.reservation;

import static org.assertj.core.api.Assertions.assertThat;

import com.flashsale.common.error.ErrorCode;
import com.flashsale.common.error.FlashSaleException;
import com.flashsale.inventory.stock.SaleRegistrationService;
import com.flashsale.inventory.stock.SaleStockRepository;
import com.flashsale.inventory.stock.SoldLedger;
import com.flashsale.inventory.support.IntegrationTest;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * The flash sale in miniature: many buyers press "Buy" at the SAME moment.
 * A starting gate (CountDownLatch) holds every thread until all are ready, then releases them together.
 */
class ReservationConcurrencyTest extends IntegrationTest {

    @Autowired
    private ReservationService reservations;

    @Autowired
    private SaleRegistrationService registration;

    @Autowired
    private SaleStockRepository stocks;

    @Autowired
    private SoldLedger ledger;

    @Test
    void thousandBuyersHundredUnitsExactlyHundredWin() throws Exception {
        UUID sale = UUID.randomUUID();
        registration.register(sale, 100, 1);

        Outcome outcome = race(1000, i -> reservations.reserve(sale, "buyer-" + i, 1));

        assertThat(outcome.successes()).isEqualTo(100);
        assertThat(outcome.rejected(ErrorCode.OUT_OF_STOCK)).isEqualTo(900);
        assertThat(reservations.remaining(sale)).isZero(); // not -1, not -37: zero oversell
    }

    @Test
    void oneBuyerSpammingTheButtonGetsOnlyTheLimit() throws Exception {
        UUID sale = UUID.randomUUID();
        registration.register(sale, 100, 2);

        Outcome outcome = race(50, i -> reservations.reserve(sale, "greedy-bot", 1));

        assertThat(outcome.successes()).isEqualTo(2);
        assertThat(outcome.rejected(ErrorCode.PURCHASE_LIMIT_EXCEEDED)).isEqualTo(48);
        assertThat(reservations.remaining(sale)).isEqualTo(98);
    }

    @Test
    void twentySimultaneousPaymentsAllRecordedDespiteVersionConflicts() throws Exception {
        UUID sale = UUID.randomUUID();
        registration.register(sale, 20, 1);
        List<Reservation> held = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            held.add(reservations.reserve(sale, "payer-" + i, 1));
        }
        long attemptsBefore = ledger.attempts();

        // 20 confirmations update the SAME sale_stock row at once -> optimistic locking conflicts.
        Outcome outcome = race(20, i -> reservations.confirm(sale, held.get(i).reservationId()));

        assertThat(outcome.successes()).isEqualTo(20);
        assertThat(stocks.findById(sale).orElseThrow().getSold()).isEqualTo(20); // no lost update
        assertThat(ledger.attempts() - attemptsBefore).isGreaterThan(20); // some had to retry
    }

    private interface Attempt {
        void run(int buyer);
    }

    private record Outcome(int successes, List<ErrorCode> failures) {
        long rejected(ErrorCode code) {
            return failures.stream().filter(code::equals).count();
        }
    }

    private static Outcome race(int buyers, Attempt attempt) throws Exception {
        CountDownLatch gate = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();
        List<ErrorCode> failures = java.util.Collections.synchronizedList(new ArrayList<>());
        // Java 21 virtual threads: 1000 lightweight threads are cheap.
        try (ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < buyers; i++) {
                int buyer = i;
                futures.add(pool.submit(() -> {
                    gate.await();
                    try {
                        attempt.run(buyer);
                        successes.incrementAndGet();
                    } catch (FlashSaleException e) {
                        failures.add(e.errorCode());
                    }
                    return null;
                }));
            }
            gate.countDown(); // everyone go!
            for (Future<?> f : futures) {
                f.get();
            }
        }
        return new Outcome(successes.get(), failures);
    }
}
