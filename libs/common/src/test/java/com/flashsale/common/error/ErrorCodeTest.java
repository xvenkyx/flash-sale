package com.flashsale.common.error;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ErrorCodeTest {

    @Test
    void buildsProblemTypeUri() {
        assertThat(ErrorCode.OUT_OF_STOCK.typeUri()).isEqualTo("https://flash-sale.dev/problems/out-of-stock");
        assertThat(ErrorCode.OUT_OF_STOCK.httpStatus()).isEqualTo(409);
    }
}
