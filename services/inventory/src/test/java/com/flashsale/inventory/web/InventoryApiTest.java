package com.flashsale.inventory.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.flashsale.common.web.Headers;
import com.flashsale.inventory.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** The HTTP contract: status codes, headers and Problem Details bodies. */
class InventoryApiTest extends IntegrationTest {

    private UUID registerSale(int stock, int limit) {
        UUID saleId = UUID.randomUUID();
        MvcTestResult result = mvc.post()
                .uri("/api/v1/inventory/sales")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"saleId":"%s","totalStock":%d,"perCustomerLimit":%d}
                        """.formatted(saleId, stock, limit))
                .exchange();
        assertThat(result).hasStatus(HttpStatus.CREATED);
        return saleId;
    }

    private MvcTestResult reserve(UUID saleId, String user, int qty) {
        return mvc.post()
                .uri("/api/v1/inventory/sales/{id}/reservations", saleId)
                .header(Headers.USER_ID, user)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantity\":" + qty + "}")
                .exchange();
    }

    private static String reservationId(MvcTestResult result) throws Exception {
        return JsonPath.read(result.getResponse().getContentAsString(), "$.reservationId");
    }

    @Test
    void registerThenReadStock() {
        UUID sale = registerSale(100, 2);

        assertThat(mvc.get().uri("/api/v1/inventory/sales/{id}", sale))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.available")
                .isEqualTo(100);
    }

    @Test
    void registeringTwiceIs409() {
        UUID sale = registerSale(10, 1);
        MvcTestResult again = mvc.post()
                .uri("/api/v1/inventory/sales")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"saleId":"%s","totalStock":5,"perCustomerLimit":1}
                        """.formatted(sale))
                .exchange();

        assertThat(again).hasStatus(HttpStatus.CONFLICT);
        assertThat(again).bodyJson().extractingPath("$.code").isEqualTo("ALREADY_EXISTS");
    }

    @Test
    void invalidRegistrationListsFields() {
        MvcTestResult result = mvc.post()
                .uri("/api/v1/inventory/sales")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"totalStock\":0,\"perCustomerLimit\":99}")
                .exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result)
                .bodyJson()
                .extractingPath("$.errors[*].field")
                .asArray()
                .containsExactlyInAnyOrder("saleId", "totalStock", "perCustomerLimit");
    }

    @Test
    void unknownSaleIs404() {
        assertThat(mvc.get().uri("/api/v1/inventory/sales/{id}", UUID.randomUUID()))
                .hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void reserveReturns201WithLocationAndExpiry() {
        UUID sale = registerSale(10, 2);

        MvcTestResult result = reserve(sale, "alice", 2);

        assertThat(result).hasStatus(HttpStatus.CREATED);
        assertThat(result).headers().containsHeader("Location");
        assertThat(result).bodyJson().extractingPath("$.remainingStock").isEqualTo(8);
        assertThat(result).bodyJson().extractingPath("$.expiresAt").isNotNull();
    }

    @Test
    void reserveWithoutUserIs400() {
        UUID sale = registerSale(10, 2);
        assertThat(mvc.post()
                        .uri("/api/v1/inventory/sales/{id}/reservations", sale)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":1}"))
                .hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void businessRejectionsMapToTheRightStatus() {
        UUID sale = registerSale(1, 1);
        reserve(sale, "alice", 1);

        MvcTestResult soldOut = reserve(sale, "bob", 1);
        assertThat(soldOut).hasStatus(HttpStatus.CONFLICT);
        assertThat(soldOut).bodyJson().extractingPath("$.code").isEqualTo("OUT_OF_STOCK");

        UUID bigSale = registerSale(10, 1);
        reserve(bigSale, "alice", 1);
        MvcTestResult overLimit = reserve(bigSale, "alice", 1);
        assertThat(overLimit).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(overLimit).bodyJson().extractingPath("$.code").isEqualTo("PURCHASE_LIMIT_EXCEEDED");

        MvcTestResult notOpen = reserve(UUID.randomUUID(), "alice", 1);
        assertThat(notOpen).hasStatus(HttpStatus.CONFLICT);
        assertThat(notOpen).bodyJson().extractingPath("$.code").isEqualTo("SALE_NOT_ACTIVE");
    }

    @Test
    void cancelIs204AndOnlyForTheOwner() throws Exception {
        UUID sale = registerSale(10, 1);
        String id = reservationId(reserve(sale, "alice", 1));

        assertThat(mvc.delete()
                        .uri("/api/v1/inventory/sales/{s}/reservations/{r}", sale, id)
                        .header(Headers.USER_ID, "mallory"))
                .hasStatus(HttpStatus.NOT_FOUND);
        assertThat(mvc.delete()
                        .uri("/api/v1/inventory/sales/{s}/reservations/{r}", sale, id)
                        .header(Headers.USER_ID, "alice"))
                .hasStatus(HttpStatus.NO_CONTENT);
        assertThat(mvc.get().uri("/api/v1/inventory/sales/{id}", sale))
                .bodyJson()
                .extractingPath("$.available")
                .isEqualTo(10);
    }

    @Test
    void confirmMovesUnitsToSold() throws Exception {
        UUID sale = registerSale(10, 1);
        String id = reservationId(reserve(sale, "alice", 1));

        assertThat(mvc.post().uri("/api/v1/inventory/sales/{s}/reservations/{r}/confirm", sale, id))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.confirmedQuantity")
                .isEqualTo(1);
        assertThat(mvc.get().uri("/api/v1/inventory/sales/{id}", sale))
                .bodyJson()
                .extractingPath("$.sold")
                .isEqualTo(1);
        assertThat(mvc.post().uri("/api/v1/inventory/sales/{s}/reservations/{r}/confirm", sale, id))
                .hasStatus(HttpStatus.CONFLICT);
    }
}
