package com.flashsale.catalog.sale;

import com.flashsale.catalog.web.Prices;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record FlashSaleResponse(
        UUID id,
        UUID productId,
        String productName,
        BigDecimal originalPrice,
        BigDecimal salePrice,
        String currency,
        Instant startsAt,
        Instant endsAt,
        int totalStock,
        int perCustomerLimit,
        SaleStatus status) {

    static FlashSaleResponse from(FlashSale s, Instant now) {
        SaleStatus status = now.isBefore(s.getStartsAt())
                ? SaleStatus.UPCOMING
                : s.isLiveAt(now) ? SaleStatus.LIVE : SaleStatus.ENDED;
        return new FlashSaleResponse(
                s.getId(),
                s.getProduct().getId(),
                s.getProduct().getName(),
                Prices.display(s.getProduct().getPriceAmount(), s.getCurrency()),
                Prices.display(s.getSalePriceAmount(), s.getCurrency()),
                s.getCurrency(),
                s.getStartsAt(),
                s.getEndsAt(),
                s.getTotalStock(),
                s.getPerCustomerLimit(),
                status);
    }
}
