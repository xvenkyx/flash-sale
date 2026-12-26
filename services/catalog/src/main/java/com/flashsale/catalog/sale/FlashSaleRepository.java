package com.flashsale.catalog.sale;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FlashSaleRepository extends JpaRepository<FlashSale, UUID> {

    /** Sales whose window contains {@code now}. Loads the product in the same query (no N+1). */
    @EntityGraph(attributePaths = "product")
    @Query("select s from FlashSale s where s.startsAt <= :now and s.endsAt > :now order by s.startsAt")
    List<FlashSale> findLiveAt(@Param("now") Instant now);
}
