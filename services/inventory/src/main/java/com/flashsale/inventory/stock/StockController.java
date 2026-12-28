package com.flashsale.inventory.stock;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@Tag(name = "Stock")
@RestController
@RequestMapping("/api/v1/inventory/sales")
public class StockController {

    private final SaleRegistrationService registration;

    public StockController(SaleRegistrationService registration) {
        this.registration = registration;
    }

    @Operation(summary = "Load a sale's stock (admin; from Day 4 triggered by a Kafka event from catalog)")
    @PostMapping
    public ResponseEntity<StockResponse> register(@Valid @RequestBody RegisterSaleRequest request) {
        registration.register(request.saleId(), request.totalStock(), request.perCustomerLimit());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(request.saleId())
                .toUri();
        return ResponseEntity.created(location).body(registration.view(request.saleId()));
    }

    @Operation(summary = "How many units are left (live) and how many were sold")
    @GetMapping("/{saleId}")
    public StockResponse get(@PathVariable UUID saleId) {
        return registration.view(saleId);
    }
}
