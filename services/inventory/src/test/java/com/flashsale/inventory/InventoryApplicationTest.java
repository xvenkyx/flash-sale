package com.flashsale.inventory;

import com.flashsale.inventory.support.IntegrationTest;
import org.junit.jupiter.api.Test;

class InventoryApplicationTest extends IntegrationTest {

    @Test
    void applicationStarts() {
        // Passes if the context starts: Flyway ran, Hibernate validated the schema, Redis connected.
    }
}
