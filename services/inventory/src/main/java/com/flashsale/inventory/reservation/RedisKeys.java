package com.flashsale.inventory.reservation;

import java.util.UUID;

/**
 * Every Redis key of one sale contains "{saleId}". The braces are a Redis Cluster "hash tag":
 * all keys of a sale land on the same node, which a Lua script touching several keys requires.
 */
public final class RedisKeys {

    private RedisKeys() {}

    /** Set of sale ids whose reservations the expiry job must check. */
    public static final String ACTIVE_SALES = "inventory:active-sales";

    private static String prefix(UUID saleId) {
        return "inventory:{" + saleId + "}:";
    }

    public static String stock(UUID saleId) {
        return prefix(saleId) + "stock";
    }

    public static String limit(UUID saleId) {
        return prefix(saleId) + "limit";
    }

    public static String user(UUID saleId, String userId) {
        return prefix(saleId) + "user:" + userId;
    }

    public static String reservation(UUID saleId, UUID reservationId) {
        return prefix(saleId) + "reservation:" + reservationId;
    }

    public static String expiries(UUID saleId) {
        return prefix(saleId) + "expiries";
    }
}
