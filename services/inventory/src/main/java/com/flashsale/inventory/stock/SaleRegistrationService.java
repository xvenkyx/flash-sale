package com.flashsale.inventory.stock;

import com.flashsale.common.error.ErrorCode;
import com.flashsale.common.error.FlashSaleException;
import com.flashsale.inventory.reservation.RedisKeys;
import java.util.UUID;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Loads a sale's stock: the durable row in Postgres, and the live counters in Redis.
 * (From Day 4 the catalog will trigger this with a Kafka event; for now it is called directly.)
 */
@Service
public class SaleRegistrationService {

    private final SaleStockRepository stocks;
    private final StringRedisTemplate redis;

    public SaleRegistrationService(SaleStockRepository stocks, StringRedisTemplate redis) {
        this.stocks = stocks;
        this.redis = redis;
    }

    @Transactional(readOnly = true)
    public StockResponse view(UUID saleId) {
        SaleStock stock = stocks.findById(saleId)
                .orElseThrow(() -> new FlashSaleException(ErrorCode.NOT_FOUND, "Sale " + saleId + " not found"));
        String live = redis.opsForValue().get(RedisKeys.stock(saleId));
        int available = live == null ? 0 : Integer.parseInt(live);
        return new StockResponse(
                saleId, stock.getTotalStock(), stock.getPerCustomerLimit(), available, stock.getSold());
    }

    @Transactional
    public SaleStock register(UUID saleId, int totalStock, int perCustomerLimit) {
        if (stocks.existsById(saleId)) {
            throw new FlashSaleException(ErrorCode.ALREADY_EXISTS, "Stock for sale " + saleId + " already loaded");
        }
        SaleStock saved = stocks.save(new SaleStock(saleId, totalStock, perCustomerLimit));
        // setIfAbsent (SET NX): never overwrite a live counter, e.g. if this is retried mid-sale.
        redis.opsForValue().setIfAbsent(RedisKeys.stock(saleId), String.valueOf(totalStock));
        redis.opsForValue().setIfAbsent(RedisKeys.limit(saleId), String.valueOf(perCustomerLimit));
        redis.opsForSet().add(RedisKeys.ACTIVE_SALES, saleId.toString());
        return saved;
    }
}
