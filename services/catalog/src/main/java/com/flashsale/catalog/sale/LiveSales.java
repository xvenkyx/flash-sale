package com.flashsale.catalog.sale;

import java.util.List;

/** Wrapper so the cache stores one concrete type (a bare List loses its element type in JSON). */
public record LiveSales(List<FlashSaleResponse> sales) {}
