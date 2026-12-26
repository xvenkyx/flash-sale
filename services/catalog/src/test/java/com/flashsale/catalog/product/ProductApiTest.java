package com.flashsale.catalog.product;

import static org.assertj.core.api.Assertions.assertThat;

import com.flashsale.catalog.support.IntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Calls the real HTTP endpoints, with a real database underneath. */
class ProductApiTest extends IntegrationTest {

    private static String uniqueSku() {
        return "SKU-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private MvcTestResult createProduct(String sku, String price) {
        return mvc.post()
                .uri("/api/v1/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"sku":"%s","name":"iPhone 17","price":%s,"currency":"INR"}
                        """.formatted(sku, price))
                .exchange();
    }

    @Test
    void createsProductAndReturnsLocation() {
        String sku = uniqueSku();

        MvcTestResult result = createProduct(sku, "79999.00");

        assertThat(result).hasStatus(HttpStatus.CREATED);
        assertThat(result).headers().containsHeader("Location");
        assertThat(result).bodyJson().extractingPath("$.sku").isEqualTo(sku);
        assertThat(result).bodyJson().extractingPath("$.price").isEqualTo(79999.00);
    }

    @Test
    void createdProductCanBeFetchedById() throws Exception {
        String location = createProduct(uniqueSku(), "100.00").getResponse().getHeader("Location");

        assertThat(mvc.get().uri(location))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.name")
                .isEqualTo("iPhone 17");
    }

    @Test
    void duplicateSkuIsRejectedWith409() {
        String sku = uniqueSku();
        createProduct(sku, "100.00");

        MvcTestResult second = createProduct(sku, "100.00");

        assertThat(second).hasStatus(HttpStatus.CONFLICT);
        assertThat(second).bodyJson().extractingPath("$.code").isEqualTo("ALREADY_EXISTS");
    }

    @Test
    void invalidInputListsEveryBadField() {
        MvcTestResult result = mvc.post()
                .uri("/api/v1/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"sku":"a","name":"","price":-5,"currency":"rupees"}
                        """)
                .exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("VALIDATION_FAILED");
        assertThat(result)
                .bodyJson()
                .extractingPath("$.errors[*].field")
                .asArray()
                .containsExactlyInAnyOrder("sku", "name", "price", "currency");
    }

    @Test
    void unknownProductIs404ProblemDetail() {
        MvcTestResult result =
                mvc.get().uri("/api/v1/products/{id}", UUID.randomUUID()).exchange();

        assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(result).bodyJson().extractingPath("$.type").isEqualTo("https://flash-sale.dev/problems/not-found");
    }
}
