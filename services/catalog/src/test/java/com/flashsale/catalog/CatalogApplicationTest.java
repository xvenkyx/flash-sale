package com.flashsale.catalog;

import com.flashsale.catalog.support.IntegrationTest;
import org.junit.jupiter.api.Test;

class CatalogApplicationTest extends IntegrationTest {

    @Test
    void applicationStarts() {
        // Passes if the Spring context starts: Flyway ran, Hibernate validated the schema, Redis connected.
    }
}
