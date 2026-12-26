package com.flashsale.catalog.sale;

import com.flashsale.catalog.config.CacheConfig;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Drops the cached "live sales" list as soon as a new sale is COMMITTED to the database.
 *
 * <p>Why not {@code @CacheEvict}? Two reasons:
 * <ol>
 *   <li>{@code @CacheEvict(allEntries = true)} may clear the cache a moment later (Spring allows it to be
 *       deferred), so the next request could still get the old list.</li>
 *   <li>Evicting before the commit lets a request that arrives in between re-cache the old list.</li>
 * </ol>
 * After-commit + {@code evictIfPresent} (guaranteed immediate) avoids both.
 */
@Component
class LiveSalesCacheInvalidator {

    private final CacheManager cacheManager;

    LiveSalesCacheInvalidator(CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void on(FlashSaleCreated event) {
        Cache cache = cacheManager.getCache(CacheConfig.LIVE_SALES);
        if (cache != null) {
            cache.evictIfPresent(FlashSaleService.LIVE_SALES_KEY);
        }
    }
}
