package com.flashsale.catalog.web;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;

/** Show amounts with the currency's own decimals: INR 79999.00, JPY 1200. */
public final class Prices {

    private Prices() {}

    public static BigDecimal display(BigDecimal amount, String currency) {
        return amount.setScale(Currency.getInstance(currency).getDefaultFractionDigits(), RoundingMode.HALF_EVEN);
    }
}
