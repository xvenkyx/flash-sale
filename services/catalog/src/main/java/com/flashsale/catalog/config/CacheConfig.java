package com.flashsale.catalog.config;

import com.flashsale.catalog.product.ProductResponse;
import com.flashsale.catalog.sale.LiveSales;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.cache.autoconfigure.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.Cache;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;

/**
 * Two caches, both in Redis, stored as readable JSON:
 * <ul>
 *   <li>{@code liveSales}: the hottest endpoint. Short TTL (5s) because "live" depends on the clock;
 *       during a sale 10,000 requests/second become ~1 database query every 5 seconds.</li>
 *   <li>{@code products}: product details rarely change. 10 minute TTL.</li>
 * </ul>
 * If Redis is down, requests still work (they just go to the database): see {@link #errorHandler()}.
 */
@Configuration
@EnableCaching
public class CacheConfig implements CachingConfigurer {

    public static final String LIVE_SALES = "liveSales";
    public static final String PRODUCTS = "products";

    private static final Logger log = LoggerFactory.getLogger(CacheConfig.class);

    @Bean
    RedisCacheManagerBuilderCustomizer catalogCaches() {
        return builder -> builder.withCacheConfiguration(LIVE_SALES, jsonCache(LiveSales.class, Duration.ofSeconds(5)))
                .withCacheConfiguration(PRODUCTS, jsonCache(ProductResponse.class, Duration.ofMinutes(10)));
    }

    private static <T> RedisCacheConfiguration jsonCache(Class<T> type, Duration ttl) {
        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(ttl)
                .disableCachingNullValues()
                .prefixCacheNameWith("catalog::") // Redis is shared; keep our keys in our own namespace
                .serializeValuesWith(SerializationPair.fromSerializer(new JacksonJsonRedisSerializer<>(type)));
    }

    /** A cache is an optimisation, never a dependency: log Redis errors and fall through to the database. */
    @Override
    public CacheErrorHandler errorHandler() {
        return new CacheErrorHandler() {
            @Override
            public void handleCacheGetError(RuntimeException e, Cache cache, Object key) {
                log.warn("Cache GET failed on {} (key {}): {}", cache.getName(), key, e.getMessage());
            }

            @Override
            public void handleCachePutError(RuntimeException e, Cache cache, Object key, Object value) {
                log.warn("Cache PUT failed on {} (key {}): {}", cache.getName(), key, e.getMessage());
            }

            @Override
            public void handleCacheEvictError(RuntimeException e, Cache cache, Object key) {
                log.warn("Cache EVICT failed on {} (key {}): {}", cache.getName(), key, e.getMessage());
            }

            @Override
            public void handleCacheClearError(RuntimeException e, Cache cache) {
                log.warn("Cache CLEAR failed on {}: {}", cache.getName(), e.getMessage());
            }
        };
    }
}
