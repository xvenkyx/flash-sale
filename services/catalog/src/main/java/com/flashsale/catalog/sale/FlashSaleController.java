package com.flashsale.catalog.sale;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@Tag(name = "Flash sales")
@RestController
@RequestMapping("/api/v1/sales")
public class FlashSaleController {

    private final FlashSaleService service;

    public FlashSaleController(FlashSaleService service) {
        this.service = service;
    }

    @Operation(
            summary = "Create a flash sale",
            description = "Sale price must be below the product price; max 24 hours.")
    @PostMapping
    public ResponseEntity<FlashSaleResponse> create(@Valid @RequestBody CreateFlashSaleRequest request) {
        FlashSaleResponse created = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    /** The page every shopper hits when the sale opens. Served from Redis (5s cache). */
    @Operation(summary = "Sales that are live right now", description = "Cached for up to 5 seconds.")
    @GetMapping("/live")
    public List<FlashSaleResponse> live() {
        return service.live().sales();
    }

    @Operation(summary = "Get one flash sale, with its status (UPCOMING, LIVE, ENDED)")
    @GetMapping("/{id}")
    public FlashSaleResponse get(@PathVariable UUID id) {
        return service.get(id);
    }
}
