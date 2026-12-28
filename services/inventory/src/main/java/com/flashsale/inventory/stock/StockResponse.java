package com.flashsale.inventory.stock;

import java.util.UUID;

/**
 * @param available units anyone can still reserve right now (live, from Redis)
 * @param sold      units confirmed after payment (durable, from Postgres)
 */
public record StockResponse(UUID saleId, int totalStock, int perCustomerLimit, int available, int sold) {}
