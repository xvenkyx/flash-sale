package com.flashsale.catalog.sale;

import com.flashsale.catalog.config.BaseEntity;
import com.flashsale.catalog.product.Product;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/** One flash sale: a product, a sale price, a time window and how many units are available. */
@Entity
@Table(name = "flash_sales")
public class FlashSale extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "sale_price_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal salePriceAmount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false)
    private Instant startsAt;

    @Column(nullable = false)
    private Instant endsAt;

    @Column(nullable = false)
    private int totalStock;

    @Column(nullable = false)
    private int perCustomerLimit;

    protected FlashSale() {
        // for JPA
    }

    public FlashSale(
            Product product,
            BigDecimal salePriceAmount,
            String currency,
            Instant startsAt,
            Instant endsAt,
            int totalStock,
            int perCustomerLimit) {
        this.product = product;
        this.salePriceAmount = salePriceAmount;
        this.currency = currency;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.totalStock = totalStock;
        this.perCustomerLimit = perCustomerLimit;
    }

    public boolean isLiveAt(Instant now) {
        return !now.isBefore(startsAt) && now.isBefore(endsAt);
    }

    public Product getProduct() {
        return product;
    }

    public BigDecimal getSalePriceAmount() {
        return salePriceAmount;
    }

    public String getCurrency() {
        return currency;
    }

    public Instant getStartsAt() {
        return startsAt;
    }

    public Instant getEndsAt() {
        return endsAt;
    }

    public int getTotalStock() {
        return totalStock;
    }

    public int getPerCustomerLimit() {
        return perCustomerLimit;
    }
}
