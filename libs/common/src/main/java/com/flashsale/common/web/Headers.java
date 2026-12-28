package com.flashsale.common.web;

/** HTTP header names shared by the gateway and all services. */
public final class Headers {

    /** Client-generated key that makes a POST safe to retry (no double orders). */
    public static final String IDEMPOTENCY_KEY = "Idempotency-Key";

    /** Follows one user action across every service, log line and Kafka event. */
    public static final String CORRELATION_ID = "X-Correlation-Id";

    /**
     * The logged-in customer's id. Until Day 6 the caller sends it; from Day 6 the gateway sets it
     * from the verified Keycloak token and strips any value a client tried to send.
     */
    public static final String USER_ID = "X-User-Id";

    private Headers() {}
}
