package com.flashsale.catalog.sale;

import java.util.UUID;

/** Published inside the "create sale" transaction. Listeners decide when to react (e.g. after commit). */
public record FlashSaleCreated(UUID saleId) {}
