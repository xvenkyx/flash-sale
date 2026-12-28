package com.flashsale.inventory.reservation;

import java.time.Clock;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Every few seconds: find reservations whose 10 minutes are up, and put their units back on sale.
 *
 * <p>Why a job and not just a Redis key TTL? When a key expires, Redis simply deletes it; it cannot run
 * our "add the units back to stock" logic. So expiry times live in a sorted set (score = expiry time)
 * and this job asks "who expired before now?".
 *
 * <p>Several app instances may run this at once: the release script is atomic and idempotent, so the
 * same reservation is never released twice. (Day 7 adds ShedLock so only one instance does the work.)
 */
@Component
public class ReservationExpiryJob {

    private static final Logger log = LoggerFactory.getLogger(ReservationExpiryJob.class);

    private final ReservationService reservations;
    private final StringRedisTemplate redis;
    private final Clock clock;

    public ReservationExpiryJob(ReservationService reservations, StringRedisTemplate redis, Clock clock) {
        this.reservations = reservations;
        this.redis = redis;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${inventory.expiry-sweep-interval:5s}")
    public int sweep() {
        Set<String> sales = redis.opsForSet().members(RedisKeys.ACTIVE_SALES);
        if (sales == null) {
            return 0;
        }
        int total = 0;
        for (String sale : sales) {
            int units = reservations.releaseExpired(UUID.fromString(sale), clock.instant());
            if (units > 0) {
                log.info("Released {} expired unit(s) back to sale {}", units, sale);
            }
            total += units;
        }
        return total;
    }
}
