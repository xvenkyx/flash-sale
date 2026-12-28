package com.flashsale.inventory.stock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.flashsale.inventory.support.PostgresContainerConfig;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

@DataJpaTest
@Import({PostgresContainerConfig.class, JpaConfig.class})
class SaleStockRepositoryTest {

    @Autowired
    private SaleStockRepository repository;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void savesStockWithAuditFields() {
        UUID saleId = UUID.randomUUID();
        repository.saveAndFlush(new SaleStock(saleId, 100, 2));

        SaleStock loaded = repository.findById(saleId).orElseThrow();
        assertThat(loaded.getSaleId()).isEqualTo(saleId);
        assertThat(loaded.getTotalStock()).isEqualTo(100);
        assertThat(loaded.getPerCustomerLimit()).isEqualTo(2);
        assertThat(loaded.getSold()).isZero();
        assertThat(loaded.remaining()).isEqualTo(100);
        assertThat(loaded.getVersion()).isZero();
    }

    @Test
    void databaseRefusesToRecordMoreSoldThanTotal() {
        UUID saleId = UUID.randomUUID();
        repository.saveAndFlush(new SaleStock(saleId, 5, 1));

        // Bypass all Java code on purpose: the CHECK constraint alone must stop an oversell.
        assertThatThrownBy(() -> jdbc.update("update sale_stock set sold = 6 where sale_id = ?", saleId))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("sale_stock_sold_within_total");
    }

    @Test
    void rejectsNonPositiveStock() {
        assertThatThrownBy(() -> new SaleStock(UUID.randomUUID(), 0, 1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void recordSoldNeverExceedsTotal() {
        SaleStock stock = new SaleStock(UUID.randomUUID(), 2, 1);
        stock.recordSold(2);

        assertThat(stock.remaining()).isZero();
        assertThatThrownBy(() -> stock.recordSold(1)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> stock.recordSold(0)).isInstanceOf(IllegalArgumentException.class);
    }
}
