package com.flashsale.inventory.stock;

import com.flashsale.common.error.ErrorCode;
import com.flashsale.common.error.FlashSaleException;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Writes confirmed sales to Postgres: the durable record ("ledger") of what was sold.
 *
 * <p>Optimistic locking: many confirmations for the same sale update the same row at the same time.
 * Instead of locking the row, each update says "UPDATE ... WHERE version = n". If another update won,
 * ours changes 0 rows, JPA throws OptimisticLockingFailureException, and @Retryable simply tries again
 * with the fresh row. Cheap when conflicts are rare; no thread ever waits on a database lock.
 *
 * <p>@Retryable sits OUTSIDE the transaction (TransactionTemplate inside), so every retry gets a fresh
 * transaction and re-reads the latest version.
 */
@Component
public class SoldLedger {

    private static final Logger log = LoggerFactory.getLogger(SoldLedger.class);

    private final SaleStockRepository stocks;
    private final TransactionTemplate tx;
    private final AtomicLong attempts = new AtomicLong();

    public SoldLedger(SaleStockRepository stocks, TransactionTemplate tx) {
        this.stocks = stocks;
        this.tx = tx;
    }

    @Retryable(
            includes = OptimisticLockingFailureException.class,
            maxRetries = 10,
            delay = 20,
            jitter = 20,
            multiplier = 1.5,
            maxDelay = 500)
    public void recordSold(UUID saleId, int quantity) {
        long attempt = attempts.incrementAndGet();
        log.debug("recordSold attempt {} for sale {}", attempt, saleId);
        tx.executeWithoutResult(status -> {
            SaleStock stock = stocks.findById(saleId)
                    .orElseThrow(() -> new FlashSaleException(ErrorCode.NOT_FOUND, "Sale " + saleId + " not found"));
            stock.recordSold(quantity);
        });
    }

    /** Total attempts so far, including retries (tests use it to show that retries happened). */
    public long attempts() {
        return attempts.get();
    }
}
