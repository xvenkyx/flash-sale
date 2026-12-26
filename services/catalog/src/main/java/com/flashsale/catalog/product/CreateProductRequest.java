package com.flashsale.catalog.product;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** What a client sends to create a product. The annotations are checked before the controller runs. */
public record CreateProductRequest(
        @NotBlank @Pattern(regexp = "[A-Z0-9-]{3,64}", message = "must be 3-64 characters: A-Z, 0-9 or '-'") String sku,

        @NotBlank @Size(max = 200) String name,

        @Size(max = 2000) String description,

        @NotNull @DecimalMin("0.00") @Digits(integer = 15, fraction = 2) BigDecimal price,

        @NotBlank @Pattern(regexp = "[A-Z]{3}", message = "must be an ISO 4217 code such as INR") String currency) {}
