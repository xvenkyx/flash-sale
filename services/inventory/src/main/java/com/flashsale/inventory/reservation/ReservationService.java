package com.flashsale.inventory.reservation;

import com.flashsale.common.error.ErrorCode;
import com.flashsale.common.error.FlashSaleException;
import com.flashsale.inventory.config.InventoryProperties;
import com.flashsale.inventory.stock.SoldLedger;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;

/**
 * The hot path of the whole platform: every "Buy" click during a sale lands here.
 * No database, no locks in Java: atomic Lua scripts in Redis decide.
 *
 * <pre>
 *   reserve ──► (pay within 10 min) ──► confirm   units sold for good (+ Postgres ledger)
 *      │
 *      ├──► cancel                                 units back on sale
 *      └──► (10 min pass) expiry job               units back on sale
 * </pre>
 */
@Service
public class ReservationService {

    private static final int SWEEP_BATCH = 500;

    private final StringRedisTemplate redis;
    private final RedisScript<Long> reserveScript;
    private final RedisScript<Long> releaseScript;
    private final RedisScript<Long> confirmScript;
    private final SoldLedger ledger;
    private final InventoryProperties properties;
    private final Clock clock;

    public ReservationService(
            StringRedisTemplate redis,
            @Qualifier("reserveScript") RedisScript<Long> reserveScript,
            @Qualifier("releaseScript") RedisScript<Long> releaseScript,
            @Qualifier("confirmScript") RedisScript<Long> confirmScript,
            SoldLedger ledger,
            InventoryProperties properties,
            Clock clock) {
        this.redis = redis;
        this.reserveScript = reserveScript;
        this.releaseScript = releaseScript;
        this.confirmScript = confirmScript;
        this.ledger = ledger;
        this.properties = properties;
        this.clock = clock;
    }

    public Reservation reserve(UUID saleId, String userId, int quantity) {
        if (quantity <= 0) {
            throw new FlashSaleException(ErrorCode.VALIDATION_FAILED, "quantity must be positive");
        }
        UUID reservationId = UUID.randomUUID();
        Instant expiresAt = clock.instant().plus(properties.reservationTtl());

        Long result = redis.execute(
                reserveScript,
                List.of(
                        RedisKeys.stock(saleId),
                        RedisKeys.limit(saleId),
                        RedisKeys.user(saleId, userId),
                        RedisKeys.reservation(saleId, reservationId),
                        RedisKeys.expiries(saleId)),
                String.valueOf(quantity),
                userId,
                reservationId.toString(),
                String.valueOf(expiresAt.toEpochMilli()));

        long code = requireAnswer(result);
        if (code == -1) {
            throw new FlashSaleException(ErrorCode.SALE_NOT_ACTIVE, "Sale " + saleId + " is not open");
        }
        if (code == -2) {
            throw new FlashSaleException(ErrorCode.OUT_OF_STOCK, "Not enough units left in sale " + saleId);
        }
        if (code == -3) {
            throw new FlashSaleException(
                    ErrorCode.PURCHASE_LIMIT_EXCEEDED, "Per-customer limit reached for sale " + saleId);
        }
        return new Reservation(reservationId, saleId, userId, quantity, (int) code, expiresAt);
    }

    /** The customer changed their mind: units go straight back on sale. Only the owner may cancel. */
    public int cancel(UUID saleId, UUID reservationId, String userId) {
        long released = release(saleId, reservationId, userId);
        if (released < 0) {
            throw new FlashSaleException(ErrorCode.NOT_FOUND, "Reservation " + reservationId + " not found");
        }
        return (int) released;
    }

    /**
     * Payment succeeded. Order matters: first remove the hold in Redis (atomic: fails if it already expired),
     * THEN record the sale in Postgres. The other order could record a sale for units that the expiry job
     * has just put back on sale, which is an oversell.
     */
    public int confirm(UUID saleId, UUID reservationId) {
        Long result = redis.execute(
                confirmScript,
                List.of(RedisKeys.reservation(saleId, reservationId), RedisKeys.expiries(saleId)),
                reservationId.toString());
        long quantity = requireAnswer(result);
        if (quantity < 0) {
            throw new FlashSaleException(
                    ErrorCode.CONFLICT, "Reservation " + reservationId + " expired or was already confirmed");
        }
        ledger.recordSold(saleId, (int) quantity);
        return (int) quantity;
    }

    /** Puts every reservation of this sale that expired before {@code now} back on sale. Returns units released. */
    public int releaseExpired(UUID saleId, Instant now) {
        Set<String> expired =
                redis.opsForZSet().rangeByScore(RedisKeys.expiries(saleId), 0, now.toEpochMilli(), 0, SWEEP_BATCH);
        int units = 0;
        if (expired == null) {
            return 0;
        }
        for (String id : expired) {
            long released = release(saleId, UUID.fromString(id), null);
            if (released > 0) {
                units += (int) released;
            } else {
                // Confirmed or cancelled in the meantime: just drop the stale index entry.
                redis.opsForZSet().remove(RedisKeys.expiries(saleId), id);
            }
        }
        return units;
    }

    /** Units still available right now (Redis), or -1 if the sale is not loaded. */
    public int remaining(UUID saleId) {
        String value = redis.opsForValue().get(RedisKeys.stock(saleId));
        return value == null ? -1 : Integer.parseInt(value);
    }

    private long release(UUID saleId, UUID reservationId, String expectedUser) {
        String reservationKey = RedisKeys.reservation(saleId, reservationId);
        Object owner = redis.opsForHash().get(reservationKey, "userId");
        if (owner == null) {
            return -1;
        }
        Long result = redis.execute(
                releaseScript,
                List.of(
                        RedisKeys.stock(saleId),
                        RedisKeys.user(saleId, owner.toString()),
                        reservationKey,
                        RedisKeys.expiries(saleId)),
                reservationId.toString(),
                expectedUser == null ? "" : expectedUser);
        return requireAnswer(result);
    }

    private static long requireAnswer(Long result) {
        if (result == null) {
            throw new FlashSaleException(ErrorCode.DEPENDENCY_UNAVAILABLE, "No answer from Redis");
        }
        return result;
    }
}
