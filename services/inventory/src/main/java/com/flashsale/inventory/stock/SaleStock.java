package com.flashsale.inventory.stock;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/** How many units a flash sale has, and how many have been sold (confirmed). */
@Entity
@Table(name = "sale_stock")
@EntityListeners(AuditingEntityListener.class)
public class SaleStock {

    /** Not generated: it is the catalog's flash sale id, so both services talk about the same sale. */
    @Id
    private UUID saleId;

    @Column(nullable = false)
    private int totalStock;

    @Column(nullable = false)
    private int perCustomerLimit;

    @Column(nullable = false)
    private int sold;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private Instant updatedAt;

    @Version
    private long version;

    protected SaleStock() {
        // for JPA
    }

    public SaleStock(UUID saleId, int totalStock, int perCustomerLimit) {
        if (totalStock <= 0 || perCustomerLimit <= 0) {
            throw new IllegalArgumentException("totalStock and perCustomerLimit must be positive");
        }
        this.saleId = saleId;
        this.totalStock = totalStock;
        this.perCustomerLimit = perCustomerLimit;
    }

    /**
     * Records units as sold. Called on confirm (after payment). JPA's @Version makes the UPDATE
     * say "WHERE version = n": if someone else changed the row first, the save fails and is retried.
     */
    public void recordSold(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
        if (sold + quantity > totalStock) {
            throw new IllegalStateException("Would oversell sale " + saleId);
        }
        sold += quantity;
    }

    public int remaining() {
        return totalStock - sold;
    }

    public UUID getSaleId() {
        return saleId;
    }

    public int getTotalStock() {
        return totalStock;
    }

    public int getPerCustomerLimit() {
        return perCustomerLimit;
    }

    public int getSold() {
        return sold;
    }

    public long getVersion() {
        return version;
    }
}
