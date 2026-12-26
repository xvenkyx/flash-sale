package com.flashsale.catalog.sale;

import com.flashsale.catalog.config.CacheConfig;
import com.flashsale.catalog.product.Product;
import com.flashsale.catalog.product.ProductService;
import com.flashsale.common.error.ErrorCode;
import com.flashsale.common.error.FlashSaleException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class FlashSaleService {

    static final String LIVE_SALES_KEY = "all";
    private static final Duration MAX_SALE_LENGTH = Duration.ofHours(24);

    private final FlashSaleRepository sales;
    private final ProductService products;
    private final Clock clock;
    private final ApplicationEventPublisher events;

    public FlashSaleService(
            FlashSaleRepository sales, ProductService products, Clock clock, ApplicationEventPublisher events) {
        this.sales = sales;
        this.products = products;
        this.clock = clock;
        this.events = events;
    }

    /** A new sale might already be live: the event makes LiveSalesCacheInvalidator drop the cached list after commit. */
    @Transactional
    public FlashSaleResponse create(CreateFlashSaleRequest req) {
        // Rules that need more than one field, or the database, live here (not in annotations).
        if (!req.endsAt().isAfter(req.startsAt())) {
            throw new FlashSaleException(ErrorCode.VALIDATION_FAILED, "endsAt must be after startsAt");
        }
        if (Duration.between(req.startsAt(), req.endsAt()).compareTo(MAX_SALE_LENGTH) > 0) {
            throw new FlashSaleException(ErrorCode.VALIDATION_FAILED, "A flash sale can last at most 24 hours");
        }
        Product product = products.find(req.productId());
        if (req.salePrice().compareTo(product.getPriceAmount()) >= 0) {
            throw new FlashSaleException(
                    ErrorCode.VALIDATION_FAILED,
                    "salePrice must be lower than the product price " + product.getPriceAmount());
        }
        FlashSale saved = sales.save(new FlashSale(
                product,
                req.salePrice(),
                product.getCurrency(),
                req.startsAt(),
                req.endsAt(),
                req.totalStock(),
                req.perCustomerLimit()));
        events.publishEvent(new FlashSaleCreated(saved.getId()));
        return FlashSaleResponse.from(saved, clock.instant());
    }

    public FlashSaleResponse get(UUID id) {
        FlashSale sale = sales.findById(id)
                .orElseThrow(() -> new FlashSaleException(ErrorCode.NOT_FOUND, "Flash sale " + id + " not found"));
        return FlashSaleResponse.from(sale, clock.instant());
    }

    /** Cached in Redis for 5 seconds (see CacheConfig). */
    @Cacheable(cacheNames = CacheConfig.LIVE_SALES, key = "'" + LIVE_SALES_KEY + "'")
    public LiveSales live() {
        Instant now = clock.instant();
        return new LiveSales(sales.findLiveAt(now).stream()
                .map(s -> FlashSaleResponse.from(s, now))
                .toList());
    }
}
