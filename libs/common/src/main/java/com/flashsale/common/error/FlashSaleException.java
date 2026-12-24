package com.flashsale.common.error;

import java.util.Objects;

/** A business error that maps to a known {@link ErrorCode} and therefore to a known HTTP response. */
public class FlashSaleException extends RuntimeException {

    private final ErrorCode errorCode;

    public FlashSaleException(ErrorCode errorCode, String detail) {
        super(detail);
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode");
    }

    public ErrorCode errorCode() {
        return errorCode;
    }
}
