package com.flashsale.catalog.product;

import com.flashsale.catalog.config.CacheConfig;
import com.flashsale.common.error.ErrorCode;
import com.flashsale.common.error.FlashSaleException;
import com.flashsale.common.money.Money;
import java.util.Currency;
import java.util.UUID;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository products;

    public ProductService(ProductRepository products) {
        this.products = products;
    }

    @Transactional
    public ProductResponse create(CreateProductRequest req) {
        if (products.existsBySku(req.sku())) {
            throw new FlashSaleException(
                    ErrorCode.ALREADY_EXISTS, "A product with SKU " + req.sku() + " already exists");
        }
        // Money (from libs/common) rejects unknown currencies and wrong decimal places, e.g. 10.999 INR.
        Money price = toMoney(req.price(), req.currency());
        Product saved = products.save(new Product(
                req.sku(),
                req.name(),
                req.description(),
                price.amount(),
                price.currency().getCurrencyCode()));
        return ProductResponse.from(saved);
    }

    @Cacheable(cacheNames = CacheConfig.PRODUCTS, key = "#id")
    public ProductResponse get(UUID id) {
        return ProductResponse.from(find(id));
    }

    public Page<ProductResponse> list(Pageable pageable) {
        return products.findAll(pageable).map(ProductResponse::from);
    }

    /** Used by the sale service too. */
    public Product find(UUID id) {
        return products.findById(id)
                .orElseThrow(() -> new FlashSaleException(ErrorCode.NOT_FOUND, "Product " + id + " not found"));
    }

    static Money toMoney(java.math.BigDecimal amount, String currencyCode) {
        try {
            return new Money(amount, Currency.getInstance(currencyCode));
        } catch (IllegalArgumentException e) {
            throw new FlashSaleException(ErrorCode.VALIDATION_FAILED, e.getMessage());
        }
    }
}
