package com.flashsale.inventory.stock;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SaleStockRepository extends JpaRepository<SaleStock, UUID> {}
