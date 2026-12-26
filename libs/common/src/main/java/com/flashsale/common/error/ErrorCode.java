package com.flashsale.common.error;

/**
 * Platform-wide error catalogue.
 *
 * <p>Every service returns errors as RFC 9457 Problem Details. The {@code type} URI and HTTP
 * status come from here, so a client sees {@code OUT_OF_STOCK} the same way from any service.
 * The status is a plain int so this module stays free of Spring.
 */
public enum ErrorCode {
    VALIDATION_FAILED(400, "Request validation failed"),
    UNAUTHENTICATED(401, "Authentication required"),
    FORBIDDEN(403, "Not allowed"),
    NOT_FOUND(404, "Resource not found"),
    ALREADY_EXISTS(409, "Resource already exists"),
    CONFLICT(409, "Request conflicts with the current state"),
    DUPLICATE_REQUEST(409, "Request with this idempotency key is already being processed"),
    OUT_OF_STOCK(409, "Item is sold out"),
    SALE_NOT_ACTIVE(409, "Sale is not active"),
    PURCHASE_LIMIT_EXCEEDED(422, "Purchase limit per customer exceeded"),
    PAYMENT_DECLINED(422, "Payment was declined"),
    RATE_LIMITED(429, "Too many requests"),
    DEPENDENCY_UNAVAILABLE(503, "A downstream service is unavailable");

    private static final String TYPE_BASE = "https://flash-sale.dev/problems/";

    private final int httpStatus;
    private final String title;

    ErrorCode(int httpStatus, String title) {
        this.httpStatus = httpStatus;
        this.title = title;
    }

    public int httpStatus() {
        return httpStatus;
    }

    public String title() {
        return title;
    }

    /** The Problem Details {@code type} URI, e.g. {@code https://flash-sale.dev/problems/out-of-stock}. */
    public String typeUri() {
        return TYPE_BASE + name().toLowerCase().replace('_', '-');
    }
}
