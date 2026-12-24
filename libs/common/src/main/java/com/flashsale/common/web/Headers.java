package com.flashsale.common.web;

/** HTTP header names shared by the gateway and all services. */
public final class Headers {

    /** Client-generated key that makes a POST safe to retry (no double orders). */
    public static final String IDEMPOTENCY_KEY = "Idempotency-Key";

    /** Follows one user action across every service, log line and Kafka event. */
    public static final String CORRELATION_ID = "X-Correlation-Id";

    private Headers() {
    }
}
