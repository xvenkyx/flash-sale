package com.flashsale.common.money;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class MoneyTest {

    @Test
    void normalisesScaleToCurrencyDecimals() {
        assertThat(Money.of("10", "INR").amount()).hasToString("10.00");
        assertThat(Money.of("10.5", "JPY").amount()).hasToString("10");
    }

    @Test
    void avoidsFloatingPointErrors() {
        Money total = Money.of("0.10", "USD").plus(Money.of("0.20", "USD"));
        assertThat(total).isEqualTo(Money.of("0.30", "USD"));
    }

    @Test
    void multipliesByQuantity() {
        assertThat(Money.of("499.99", "INR").times(3)).isEqualTo(Money.of("1499.97", "INR"));
    }

    @Test
    void appliesFlashSaleDiscount() {
        assertThat(Money.of("2999.00", "INR").percentOff(40)).isEqualTo(Money.of("1799.40", "INR"));
    }

    @Test
    void rejectsNegativeAmounts() {
        assertThatThrownBy(() -> Money.of("-1", "INR")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsMixedCurrencies() {
        assertThatThrownBy(() -> Money.of("1", "INR").plus(Money.of("1", "USD")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Currency mismatch");
    }
}
